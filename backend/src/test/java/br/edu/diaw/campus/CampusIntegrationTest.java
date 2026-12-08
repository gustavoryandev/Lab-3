package br.edu.diaw.campus;

import br.edu.diaw.campus.model.Semester;
import br.edu.diaw.campus.repository.*;
import br.edu.diaw.campus.service.BackgroundJobs;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.net.*;
import java.net.http.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.*;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.*;
import tools.jackson.databind.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={
    "app.bootstrap.username=secretaria","app.bootstrap.password=SecretariaTeste123"
})
class CampusIntegrationTest {
    static final MongoServer mongo=new MongoServer(new MemoryBackend());
    static final String mongoUri=mongo.bindAndGetConnectionString()+"/campus_test";
    static final AtomicBoolean reject=new AtomicBoolean(true);
    static final AtomicInteger deliveries=new AtomicInteger();
    static final AtomicReference<String> idempotency=new AtomicReference<>();
    static final HttpServer billing;
    static {
        try {
            billing=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
            billing.createContext("/", exchange -> {
                exchange.getRequestBody().readAllBytes();
                deliveries.incrementAndGet(); idempotency.set(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
                exchange.sendResponseHeaders(reject.get()?503:204,-1); exchange.close();
            });
            billing.start();
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.mongodb.uri",() -> mongoUri);
        registry.add("app.billing.url",() -> "http://127.0.0.1:"+billing.getAddress().getPort()+"/");
    }
    @LocalServerPort int port;
    @Autowired ObjectMapper mapper;
    @Autowired SemesterRepository semesters;
    @Autowired UserRepository users;
    @Autowired BackgroundJobs jobs;
    HttpClient browser() { return HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build(); }
    HttpResponse<String> send(HttpClient client,String method,String path,Object body,boolean csrf) throws Exception {
        HttpRequest.Builder b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api"+path));
        if (csrf) {
            JsonNode token=mapper.readTree(send(client,"GET","/auth/csrf",null,false).body());
            b.header(token.path("headerName").asText(),token.path("token").asText());
        }
        String content="";
        if (body instanceof String str) { content=str; b.header("Content-Type","application/x-www-form-urlencoded"); }
        else if (body!=null) { content=mapper.writeValueAsString(body); b.header("Content-Type","application/json"); }
        return client.send(b.method(method,HttpRequest.BodyPublishers.ofString(content)).build(),HttpResponse.BodyHandlers.ofString());
    }
    JsonNode ok(HttpClient c,String method,String path,Object body) throws Exception {
        var res=send(c,method,path,body,!method.equals("GET"));
        assertTrue(res.statusCode()>=200 && res.statusCode()<300, res.statusCode()+" "+method+" "+path+": "+res.body());
        return res.body().isBlank()?mapper.createObjectNode():mapper.readTree(res.body());
    }
    HttpClient login(String username,String password) throws Exception {
        HttpClient c=browser(); assertEquals(204,send(c,"POST","/auth/login","username="+username+"&password="+password,true).statusCode()); return c;
    }
    @AfterAll static void shutdown() { billing.stop(0); mongo.shutdownNow(); }

    @Test void completeAuthenticatedFlowPersistsAndNotifies() throws Exception {
        HttpClient anonymous=browser();
        assertEquals(401,send(anonymous,"GET","/semesters",null,false).statusCode());
        assertEquals(403,send(anonymous,"POST","/auth/login","username=secretaria&password=wrong",false).statusCode());
        assertEquals(401,send(anonymous,"POST","/auth/login","username=secretaria&password=wrong",true).statusCode());
        HttpClient admin=login("secretaria","SecretariaTeste123");
        JsonNode me=ok(admin,"GET","/auth/me",null);
        assertFalse(me.has("passwordHash"));
        String course=ok(admin,"POST","/admin/courses",Map.of("name","Engenharia de Software","credits",240)).path("id").asText();
        String professor=ok(admin,"POST","/admin/users",Map.of("name","Ana Professora","username","professora","password","Professora123","role","PROFESSOR")).path("id").asText();
        String otherProfessor=ok(admin,"POST","/admin/users",Map.of("name","Outro Professor","username","outroprof","password","OutroProfessor123","role","PROFESSOR")).path("id").asText();
        for (int i=1;i<=3;i++) ok(admin,"POST","/admin/users",Map.of("name","Aluno "+i,"username","aluno"+i,"password","AlunoTeste123","role","ALUNO","courseId",course));
        assertEquals(409,send(admin,"POST","/admin/users",Map.of("name","Duplicado","username","ALUNO1","password","AlunoTeste123","role","ALUNO","courseId",course),true).statusCode());
        List<Map<String,String>> offers=new ArrayList<>();
        for (int i=0;i<2;i++) {
            String d=ok(admin,"POST","/admin/disciplines",Map.of("name","Disciplina "+i,"credits",4,"courseId",course)).path("id").asText();
            offers.add(Map.of("disciplineId",d,"professorId",professor));
        }
        String sid=ok(admin,"POST","/admin/semesters",Map.of("name","2027/1","courseId",course,
            "opensAt",Instant.now().minusSeconds(60).toString(),"closesAt",Instant.now().plusSeconds(3600).toString(),"offerings",offers)).path("id").asText();
        JsonNode curriculum=ok(admin,"GET","/semesters",null).get(0);
        String o0=curriculum.path("offerings").get(0).path("id").asText(), o1=curriculum.path("offerings").get(1).path("id").asText();
        HttpClient a1=login("aluno1","AlunoTeste123");
        assertEquals(403,send(a1,"GET","/admin/users",null,false).statusCode());
        assertEquals(403,send(a1,"POST","/admin/courses",Map.of("name","Proibido","credits",1),true).statusCode());
        assertEquals(400,send(admin,"DELETE","/admin/courses/"+course,null,true).statusCode());
        ok(a1,"POST","/semesters/"+sid+"/enrollments",Map.of("offeringId",o0,"choice","OBRIGATORIA"));
        assertEquals(400,send(a1,"POST","/semesters/"+sid+"/enrollments",Map.of("offeringId",o0,"choice","OPTATIVA"),true).statusCode());
        HttpClient a2=login("aluno2","AlunoTeste123"), a3=login("aluno3","AlunoTeste123");
        ok(a2,"POST","/semesters/"+sid+"/enrollments",Map.of("offeringId",o0,"choice","OBRIGATORIA"));
        ok(a3,"POST","/semesters/"+sid+"/enrollments",Map.of("offeringId",o0,"choice","OBRIGATORIA"));
        ok(a1,"POST","/semesters/"+sid+"/enrollments",Map.of("offeringId",o1,"choice","OPTATIVA"));
        ok(a1,"DELETE","/semesters/"+sid+"/enrollments/"+o1,null);
        ok(a1,"POST","/semesters/"+sid+"/enrollments",Map.of("offeringId",o1,"choice","OPTATIVA"));
        assertEquals(2,ok(a1,"GET","/semesters",null).get(0).path("selections").size());
        HttpClient p=login("professora","Professora123"), outsider=login("outroprof","OutroProfessor123");
        assertEquals(3,ok(p,"GET","/semesters/"+sid+"/offerings/"+o0+"/students",null).size());
        assertEquals(403,send(outsider,"GET","/semesters/"+sid+"/offerings/"+o0+"/students",null,false).statusCode());
        assertEquals(0,ok(outsider,"GET","/semesters",null).get(0).path("offerings").size());
        assertFalse(ok(a1,"GET","/semesters",null).get(0).has("events"));
        Semester first=semesters.findById(sid).orElseThrow(), stale=semesters.findById(sid).orElseThrow();
        semesters.save(first);
        assertThrows(OptimisticLockingFailureException.class,() -> semesters.save(stale));
        jobs.dispatch();
        assertTrue(semesters.findById(sid).orElseThrow().events.stream().allMatch(e -> e.status.equals("PENDENTE")));
        assertNotNull(idempotency.get());
        reject.set(false); jobs.dispatch();
        assertTrue(semesters.findById(sid).orElseThrow().events.stream().allMatch(e -> e.status.equals("ENVIADO")));
        ok(admin,"POST","/admin/semesters/"+sid+"/close",null);
        Semester closed=semesters.findById(sid).orElseThrow();
        assertEquals(Semester.OfferingStatus.ATIVA,closed.offerings.get(0).status);
        assertEquals(Semester.OfferingStatus.CANCELADA,closed.offerings.get(1).status);
        assertEquals(400,send(a1,"DELETE","/semesters/"+sid+"/enrollments/"+o0,null,true).statusCode());
        jobs.dispatch();
        assertTrue(ok(admin,"GET","/admin/billing",null).size()>=9);
        ok(a1,"PUT","/auth/password",Map.of("currentPassword","AlunoTeste123","newPassword","NovaSenha12345"));
        ok(a1,"POST","/auth/logout",null);
        assertEquals(401,send(a1,"GET","/auth/me",null,false).statusCode());
        login("aluno1","NovaSenha12345");
        assertFalse(users.findByUsername("aluno1").orElseThrow().passwordHash.contains("NovaSenha"));
        // Scheduled closing also applies after the exact deadline.
        Semester expired=new Semester(); expired.name="Encerramento automático"; expired.courseId=course;
        expired.opensAt=Instant.now().minusSeconds(100); expired.closesAt=Instant.now().minusSeconds(1);
        expired=semesters.insert(expired); jobs.closeExpired();
        assertEquals(Semester.Status.ENCERRADO,semesters.findById(expired.id).orElseThrow().status);
    }
}