package br.edu.diaw.campus.model;

import java.time.Instant;
import java.util.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

/** Atomic aggregate: seats, selections and billing events share one versioned document. */
@Document("semesters")
public class Semester {
    public enum Status { ABERTO, ENCERRADO }
    public enum OfferingStatus { PREVISTA, ATIVA, CANCELADA }
    public enum Choice { OBRIGATORIA, OPTATIVA }
    @Id public String id;
    @Version public Long version;
    public String name;
    public String courseId;
    public Instant opensAt;
    public Instant closesAt;
    public Status status = Status.ABERTO;
    public List<Offering> offerings = new ArrayList<>();
    public List<Selection> selections = new ArrayList<>();
    public List<BillingEvent> events = new ArrayList<>();

    public static class Offering {
        public String id = UUID.randomUUID().toString();
        public String disciplineId;
        public String name;
        public int credits;
        public String professorId;
        public String professorName;
        public OfferingStatus status = OfferingStatus.PREVISTA;
    }
    public record Selection(String studentId, String offeringId, Choice choice) {}
    public record BillingItem(String offeringId, String name, int credits, Choice choice) {}
    public static class BillingEvent {
        public String id = UUID.randomUUID().toString();
        public long sequence;
        public String studentId;
        public String semesterId;
        public String reason;
        public Instant createdAt = Instant.now();
        public List<BillingItem> items = new ArrayList<>();
        public String status = "PENDENTE";
        public int attempts;
        public String lastError;
    }
}
