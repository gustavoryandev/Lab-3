package br.edu.diaw.campus;

import br.edu.diaw.campus.model.Semester;
import br.edu.diaw.campus.model.Semester.*;
import br.edu.diaw.campus.service.EnrollmentRules;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EnrollmentRulesTest {
    private final Instant now=Instant.parse("2027-01-10T12:00:00Z");
    Semester semester() {
        Semester s=new Semester(); s.id="semester"; s.opensAt=now.minusSeconds(10); s.closesAt=now.plusSeconds(10);
        for (int i=0;i<8;i++) { Offering o=new Offering(); o.id="o"+i; o.name="Disciplina "+i; s.offerings.add(o); }
        return s;
    }
    @Test void limitsFourRequiredAndTwoOptional() {
        Semester s=semester();
        for (int i=0;i<4;i++) EnrollmentRules.enroll(s,"a","o"+i,Choice.OBRIGATORIA,now);
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.enroll(s,"a","o4",Choice.OBRIGATORIA,now));
        for (int i=4;i<6;i++) EnrollmentRules.enroll(s,"a","o"+i,Choice.OPTATIVA,now);
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.enroll(s,"a","o6",Choice.OPTATIVA,now));
        assertEquals(6,s.selections.size());
    }
    @Test void stopsAtSixtyAndCancellationReopensSeat() {
        Semester s=semester();
        for (int i=0;i<60;i++) EnrollmentRules.enroll(s,"a"+i,"o0",Choice.OBRIGATORIA,now);
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.enroll(s,"overflow","o0",Choice.OPTATIVA,now));
        EnrollmentRules.cancel(s,"a0","o0",now);
        EnrollmentRules.enroll(s,"overflow","o0",Choice.OPTATIVA,now);
        assertEquals(60,EnrollmentRules.count(s,"o0"));
    }
    @Test void blocksDuplicateAndOtherStudentsCancellation() {
        Semester s=semester(); EnrollmentRules.enroll(s,"a","o0",Choice.OBRIGATORIA,now);
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.enroll(s,"a","o0",Choice.OPTATIVA,now));
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.cancel(s,"b","o0",now));
        assertEquals(1,s.selections.size());
    }
    @Test void windowIsInclusiveAtStartAndExclusiveAtEnd() {
        Semester s=semester();
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.enroll(s,"a","o0",Choice.OBRIGATORIA,s.opensAt.minusNanos(1)));
        EnrollmentRules.enroll(s,"a","o0",Choice.OBRIGATORIA,s.opensAt);
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.cancel(s,"a","o0",s.closesAt));
        s.status=Status.ENCERRADO;
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.cancel(s,"a","o0",now));
    }
    @Test void closingConfirmsThreeAndCancelsTwoWithCorrectBilling() {
        Semester s=semester();
        for(int i=0;i<3;i++) EnrollmentRules.enroll(s,"a"+i,"o0",Choice.OBRIGATORIA,now);
        for(int i=0;i<2;i++) EnrollmentRules.enroll(s,"a"+i,"o1",Choice.OPTATIVA,now);
        EnrollmentRules.close(s);
        assertEquals(OfferingStatus.ATIVA,s.offerings.getFirst().status);
        assertEquals(OfferingStatus.CANCELADA,s.offerings.get(1).status);
        assertEquals(5,s.selections.size(),"Preserve enrollment history");
        assertEquals(3,s.events.stream().filter(e -> e.reason.equals("FECHAMENTO")).count());
        assertTrue(s.events.stream().filter(e -> e.reason.equals("FECHAMENTO")).allMatch(e -> e.items.size()==1));
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.close(s));
    }
    @Test void cancellationEmitsEmptySnapshotAndMissingOfferingFails() {
        Semester s=semester();
        assertThrows(IllegalArgumentException.class,() -> EnrollmentRules.enroll(s,"a","missing",Choice.OBRIGATORIA,now));
        EnrollmentRules.enroll(s,"a","o0",Choice.OBRIGATORIA,now);
        EnrollmentRules.cancel(s,"a","o0",now);
        assertEquals("CANCELAMENTO",s.events.getLast().reason);
        assertTrue(s.events.getLast().items.isEmpty());
    }
}