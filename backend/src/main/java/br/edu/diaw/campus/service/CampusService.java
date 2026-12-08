package br.edu.diaw.campus.service;

import br.edu.diaw.campus.model.*;
import br.edu.diaw.campus.model.Semester.*;
import br.edu.diaw.campus.repository.*;
import br.edu.diaw.campus.web.Requests.*;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import static br.edu.diaw.campus.service.EnrollmentRules.require;

@Service
public class CampusService {
    public final UserRepository users;
    public final CourseRepository courses;
    public final DisciplineRepository disciplines;
    public final SemesterRepository semesters;
    private final PasswordEncoder encoder;
    public CampusService(UserRepository users, CourseRepository courses, DisciplineRepository disciplines,
                         SemesterRepository semesters, PasswordEncoder encoder) {
        this.users=users; this.courses=courses; this.disciplines=disciplines; this.semesters=semesters; this.encoder=encoder;
    }
    public User current(String username) {
        return users.findByUsername(username).orElseThrow(() -> new AccessDeniedException("Usuário indisponível."));
    }
    public <T> T found(Optional<T> value) {
        return value.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro não encontrado."));
    }
    public Course saveCourse(String id, CourseInput input) {
        Course c = id == null ? new Course() : found(courses.findById(id));
        c.name=input.name().trim(); c.credits=input.credits(); return courses.save(c);
    }
    public Discipline saveDiscipline(String id, DisciplineInput input) {
        found(courses.findById(input.courseId()));
        Discipline d = id == null ? new Discipline() : found(disciplines.findById(id));
        if (id != null && !Objects.equals(d.courseId, input.courseId()))
            require(semesters.findAll().stream().noneMatch(s -> s.offerings.stream().anyMatch(o -> o.disciplineId.equals(id))),
                "Disciplina já utilizada em um currículo: mantenha o curso.");
        d.name=input.name().trim(); d.credits=input.credits(); d.courseId=input.courseId(); return disciplines.save(d);
    }
    public User createUser(UserInput input) {
        validateCourse(input.role(), input.courseId());
        User u=new User(); u.name=input.name().trim(); u.username=input.username().trim().toLowerCase(Locale.ROOT);
        u.role=input.role(); u.courseId=input.role()==User.Role.ALUNO ? input.courseId() : null;
        u.passwordHash=encoder.encode(input.password()); return users.insert(u);
    }
    public User updateUser(String id, UserUpdate input) {
        User u=found(users.findById(id)); validateCourse(u.role,input.courseId());
        if (u.role==User.Role.ALUNO && !Objects.equals(u.courseId,input.courseId()))
            require(semesters.findAll().stream().noneMatch(s -> s.selections.stream().anyMatch(x -> x.studentId().equals(id))),
                "Aluno possui histórico de matrícula: mantenha o curso.");
        u.name=input.name().trim(); u.courseId=u.role==User.Role.ALUNO ? input.courseId() : null;
        if (input.password()!=null && !input.password().isBlank()) {
            require(input.password().length()>=10, "A senha deve ter pelo menos 10 caracteres.");
            u.passwordHash=encoder.encode(input.password());
        }
        return users.save(u);
    }
    private void validateCourse(User.Role role, String courseId) {
        if (role==User.Role.ALUNO) found(courses.findById(Objects.requireNonNullElse(courseId,"")));
    }
    public void password(User user, PasswordInput input) {
        require(encoder.matches(input.currentPassword(),user.passwordHash), "Senha atual incorreta.");
        user.passwordHash=encoder.encode(input.newPassword()); users.save(user);
    }
    public Semester createSemester(SemesterInput input) {
        found(courses.findById(input.courseId()));
        require(input.closesAt().isAfter(input.opensAt()), "O fim deve ser posterior ao início.");
        require(input.closesAt().isAfter(Instant.now()), "O encerramento deve estar no futuro.");
        Semester s=new Semester(); s.id=UUID.randomUUID().toString(); s.name=input.name().trim();
        s.courseId=input.courseId(); s.opensAt=input.opensAt(); s.closesAt=input.closesAt();
        Set<String> seen=new HashSet<>();
        for (OfferingInput i : input.offerings()) {
            Discipline d=found(disciplines.findById(i.disciplineId()));
            User p=found(users.findById(i.professorId()));
            require(d.courseId.equals(s.courseId), "Todas as disciplinas devem pertencer ao curso.");
            require(p.role==User.Role.PROFESSOR,"Selecione um professor.");
            require(seen.add(d.id),"Disciplina repetida no currículo.");
            Offering o=new Offering(); o.disciplineId=d.id; o.name=d.name; o.credits=d.credits;
            o.professorId=p.id; o.professorName=p.name; s.offerings.add(o);
        }
        return semesters.insert(s);
    }
    public Semester semester(String id) { return found(semesters.findById(id)); }
    public void enroll(User student, String semesterId, EnrollmentInput input) {
        Semester s=semester(semesterId);
        require(Objects.equals(student.courseId,s.courseId),"Este currículo pertence a outro curso.");
        EnrollmentRules.enroll(s,student.id,input.offeringId(),input.choice(),Instant.now());
        semesters.save(s);
    }
    public void cancel(User student, String semesterId, String offeringId) {
        Semester s=semester(semesterId);
        EnrollmentRules.cancel(s,student.id,offeringId,Instant.now()); semesters.save(s);
    }
    public void close(String id) {
        Semester s=semester(id); EnrollmentRules.close(s); semesters.save(s);
    }
    public List<Map<String,Object>> views(User u) {
        return semesters.findAll().stream()
            .filter(s -> u.role!=User.Role.ALUNO || Objects.equals(s.courseId,u.courseId))
            .map(s -> view(s,u)).toList();
    }
    private Map<String,Object> view(Semester s, User u) {
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("id",s.id); result.put("name",s.name); result.put("courseId",s.courseId);
        result.put("opensAt",s.opensAt); result.put("closesAt",s.closesAt); result.put("status",s.status);
        result.put("offerings",s.offerings.stream()
            .filter(o -> u.role!=User.Role.PROFESSOR || o.professorId.equals(u.id))
            .map(o -> Map.of("id",o.id,"name",o.name,"credits",o.credits,"professorName",o.professorName,
                "status",o.status,"count",EnrollmentRules.count(s,o.id))).toList());
        result.put("selections",u.role==User.Role.ALUNO
            ? s.selections.stream().filter(x -> x.studentId().equals(u.id)).toList() : List.of());
        return result;
    }
    public List<Map<String,Object>> roster(User u, String semesterId, String offeringId) {
        Semester s=semester(semesterId); Offering o=EnrollmentRules.offering(s,offeringId);
        if (u.role!=User.Role.SECRETARIA && !(u.role==User.Role.PROFESSOR && o.professorId.equals(u.id)))
            throw new AccessDeniedException("Você não tem acesso a esta turma.");
        return s.selections.stream().filter(x -> x.offeringId().equals(offeringId)).map(x -> {
            User student=found(users.findById(x.studentId()));
            return Map.<String,Object>of("id",student.id,"name",student.name,"username",student.username,"choice",x.choice());
        }).toList();
    }
    public void deleteCourse(String id) {
        found(courses.findById(id));
        require(disciplines.findAll().stream().noneMatch(d -> d.courseId.equals(id)) &&
            users.findAll().stream().noneMatch(u -> Objects.equals(u.courseId,id)) &&
            semesters.findAll().stream().noneMatch(s -> s.courseId.equals(id)), "Curso possui vínculos.");
        courses.deleteById(id);
    }
    public void deleteDiscipline(String id) {
        found(disciplines.findById(id));
        require(semesters.findAll().stream().noneMatch(s -> s.offerings.stream().anyMatch(o -> o.disciplineId.equals(id))),"Disciplina já utilizada em currículo.");
        disciplines.deleteById(id);
    }
}