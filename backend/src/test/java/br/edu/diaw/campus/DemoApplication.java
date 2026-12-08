package br.edu.diaw.campus;

import br.edu.diaw.campus.model.User;
import br.edu.diaw.campus.service.CampusService;
import br.edu.diaw.campus.web.Requests.*;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.time.Instant;
import java.util.*;
import org.springframework.boot.SpringApplication;

/** Temporary demonstration only. Test dependencies are never included in the production JAR. */
public class DemoApplication {
    public static void main(String[] args) {
        MongoServer mongo=new MongoServer(new MemoryBackend());
        System.setProperty("spring.mongodb.uri",mongo.bindAndGetConnectionString()+"/campus_demo");
        System.setProperty("app.bootstrap.username","secretaria");
        System.setProperty("app.bootstrap.password","CampusDemo123");
        System.setProperty("app.billing.url","");
        System.setProperty("server.address","127.0.0.1");
        Runtime.getRuntime().addShutdownHook(new Thread(mongo::shutdownNow));
        var ctx=SpringApplication.run(CampusApplication.class,args);
        CampusService s=ctx.getBean(CampusService.class);
        String course=s.saveCourse(null,new CourseInput("Engenharia de Software",240)).id;
        String professor=s.createUser(new UserInput("professor","Ana Martins","CampusDemo123",User.Role.PROFESSOR,null)).id;
        s.createUser(new UserInput("aluno","Lucas Almeida","CampusDemo123",User.Role.ALUNO,course));
        List<OfferingInput> offerings=new ArrayList<>();
        for (String name : List.of("Desenvolvimento Web","Engenharia de Requisitos","Banco de Dados","Arquitetura de Software","Interação Humano-Computador","Inteligência Artificial")) {
            String discipline=s.saveDiscipline(null,new DisciplineInput(name,4,course)).id;
            offerings.add(new OfferingInput(discipline,professor));
        }
        var semester=s.createSemester(new SemesterInput("Próximo semestre",course,Instant.now().minusSeconds(3600),Instant.now().plusSeconds(14*86400),offerings));
        for (int i=1;i<=3;i++) {
            User student=s.createUser(new UserInput("colega"+i,"Estudante "+i,"CampusDemo123",User.Role.ALUNO,course));
            for (int j=0;j<3;j++) s.enroll(student,semester.id,new EnrollmentInput(semester.offerings.get(j).id,br.edu.diaw.campus.model.Semester.Choice.OBRIGATORIA));
        }
        System.out.println("DEMO PRONTA: secretaria / professor / aluno | senha CampusDemo123 | dados temporários");
    }
}