package br.edu.diaw.campus.service;

import br.edu.diaw.campus.model.Semester;
import br.edu.diaw.campus.model.Semester.*;
import java.time.Instant;

public final class EnrollmentRules {
    private EnrollmentRules() {}
    public static void requireWindow(Semester s, Instant now) {
        require(s.status == Status.ABERTO && !now.isBefore(s.opensAt) && now.isBefore(s.closesAt),
            "O período de matrículas está fechado.");
    }
    public static Offering offering(Semester s, String id) {
        return s.offerings.stream().filter(o -> o.id.equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Oferta não encontrada."));
    }
    public static long count(Semester s, String offeringId) {
        return s.selections.stream().filter(x -> x.offeringId().equals(offeringId)).count();
    }
    public static void enroll(Semester s, String studentId, String offeringId, Choice choice, Instant now) {
        requireWindow(s, now);
        Offering o = offering(s, offeringId);
        require(o.status != OfferingStatus.CANCELADA, "Disciplina cancelada.");
        require(s.selections.stream().noneMatch(x -> x.studentId().equals(studentId) && x.offeringId().equals(offeringId)), "Você já está matriculado nesta disciplina.");
        long chosen = s.selections.stream().filter(x -> x.studentId().equals(studentId) && x.choice() == choice).count();
        require(chosen < (choice == Choice.OBRIGATORIA ? 4 : 2), "Limite de " + (choice == Choice.OBRIGATORIA ? "4 obrigatórias" : "2 optativas") + " atingido.");
        require(count(s, offeringId) < 60, "Turma lotada: máximo de 60 alunos.");
        s.selections.add(new Selection(studentId, offeringId, choice));
        event(s, studentId, "MATRICULA");
    }
    public static void cancel(Semester s, String studentId, String offeringId, Instant now) {
        requireWindow(s, now);
        require(s.selections.removeIf(x -> x.studentId().equals(studentId) && x.offeringId().equals(offeringId)), "Matrícula não encontrada.");
        event(s, studentId, "CANCELAMENTO");
    }
    public static void close(Semester s) {
        require(s.status == Status.ABERTO, "Semestre já encerrado.");
        s.status = Status.ENCERRADO;
        for (Offering o : s.offerings) o.status = count(s, o.id) >= 3 ? OfferingStatus.ATIVA : OfferingStatus.CANCELADA;
        s.selections.stream().map(Selection::studentId).distinct().toList().forEach(id -> event(s, id, "FECHAMENTO"));
    }
    public static void event(Semester s, String studentId, String reason) {
        BillingEvent e = new BillingEvent();
        e.sequence = s.events.size() + 1L; e.studentId = studentId; e.semesterId = s.id; e.reason = reason;
        for (Selection x : s.selections) if (x.studentId().equals(studentId)) {
            Offering o = offering(s, x.offeringId());
            if (o.status != OfferingStatus.CANCELADA) e.items.add(new BillingItem(o.id, o.name, o.credits, x.choice()));
        }
        s.events.add(e);
    }
    public static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }
}
