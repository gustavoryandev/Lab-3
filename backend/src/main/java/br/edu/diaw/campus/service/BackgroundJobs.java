package br.edu.diaw.campus.service;

import br.edu.diaw.campus.model.Semester;
import br.edu.diaw.campus.repository.SemesterRepository;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class BackgroundJobs {
    private static final Logger log=LoggerFactory.getLogger(BackgroundJobs.class);
    private final SemesterRepository semesters;
    private final ObjectMapper mapper;
    private final String url,token;
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    public BackgroundJobs(SemesterRepository semesters,ObjectMapper mapper,
        @Value("${app.billing.url}") String url,@Value("${app.billing.token}") String token) {
        this.semesters=semesters; this.mapper=mapper; this.url=url; this.token=token;
    }
    @Scheduled(fixedDelay=30000,initialDelay=10000)
    public void closeExpired() {
        for (Semester s : semesters.findAll()) if (s.status==Semester.Status.ABERTO && !Instant.now().isBefore(s.closesAt)) {
            try { EnrollmentRules.close(s); semesters.save(s); }
            catch (OptimisticLockingFailureException e) { log.info("Fechamento concorrente; nova tentativa no próximo ciclo."); }
        }
    }
    @Scheduled(fixedDelay=30000,initialDelay=15000)
    public synchronized void dispatch() {
        if (url.isBlank()) return;
        for (Semester s : semesters.findAll()) {
            Set<String> blocked=new HashSet<>();
            for (Semester.BillingEvent e : s.events) {
                if (!e.status.equals("PENDENTE") || blocked.contains(e.studentId)) continue;
                e.attempts++;
                try {
                    HttpRequest.Builder b=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
                        .header("Content-Type","application/json").header("Idempotency-Key",e.id);
                    if (!token.isBlank()) b.header("Authorization","Bearer "+token);
                    HttpResponse<Void> response=client.send(b.POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(e))).build(),HttpResponse.BodyHandlers.discarding());
                    if (response.statusCode()<200 || response.statusCode()>=300) throw new IllegalStateException("HTTP "+response.statusCode());
                    e.status="ENVIADO"; e.lastError=null;
                } catch (Exception ex) {
                    e.lastError="Falha na entrega ao sistema de cobranças.";
                    blocked.add(e.studentId);
                    if (ex instanceof InterruptedException) { Thread.currentThread().interrupt(); return; }
                    log.warn("Cobrança pendente: evento {}",e.id);
                }
                try { semesters.save(s); }
                catch (OptimisticLockingFailureException ex) {
                    // The remote consumer deduplicates the stable Idempotency-Key on retry.
                    break;
                }
            }
        }
    }
}