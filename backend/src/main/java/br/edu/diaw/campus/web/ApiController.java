package br.edu.diaw.campus.web;

import br.edu.diaw.campus.model.*;
import br.edu.diaw.campus.service.CampusService;
import br.edu.diaw.campus.web.Requests.*;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final CampusService service;
    public ApiController(CampusService service) { this.service=service; }
    @GetMapping("/health") public Map<String,String> health() { return Map.of("status","UP"); }
    @GetMapping("/auth/csrf") public Map<String,String> csrf(CsrfToken token) {
        return Map.of("token",token.getToken(),"headerName",token.getHeaderName());
    }
    @GetMapping("/auth/me") public User me(Principal p) { return service.current(p.getName()); }
    @PutMapping("/auth/password") public void password(Principal p, @Valid @RequestBody PasswordInput i) { service.password(me(p),i); }
    @GetMapping("/courses") public List<Course> courses() { return service.courses.findAll(); }
    @GetMapping("/disciplines") public List<Discipline> disciplines() { return service.disciplines.findAll(); }
    @GetMapping("/semesters") public List<Map<String,Object>> semesters(Principal p) { return service.views(me(p)); }
    @GetMapping("/semesters/{id}/offerings/{offering}/students")
    @PreAuthorize("hasAnyRole('SECRETARIA','PROFESSOR')")
    public List<Map<String,Object>> roster(Principal p,@PathVariable String id,@PathVariable String offering) { return service.roster(me(p),id,offering); }
    @PostMapping("/semesters/{id}/enrollments") @PreAuthorize("hasRole('ALUNO')")
    public void enroll(Principal p,@PathVariable String id,@Valid @RequestBody EnrollmentInput i) { service.enroll(me(p),id,i); }
    @DeleteMapping("/semesters/{id}/enrollments/{offering}") @PreAuthorize("hasRole('ALUNO')")
    public void cancel(Principal p,@PathVariable String id,@PathVariable String offering) { service.cancel(me(p),id,offering); }

    @GetMapping("/admin/users") @PreAuthorize("hasRole('SECRETARIA')")
    public List<User> users() { return service.users.findAll(); }
    @PostMapping("/admin/users") @PreAuthorize("hasRole('SECRETARIA')")
    public User createUser(@Valid @RequestBody UserInput i) { return service.createUser(i); }
    @PutMapping("/admin/users/{id}") @PreAuthorize("hasRole('SECRETARIA')")
    public User updateUser(@PathVariable String id,@Valid @RequestBody UserUpdate i) { return service.updateUser(id,i); }
    @PostMapping("/admin/courses") @PreAuthorize("hasRole('SECRETARIA')")
    public Course course(@Valid @RequestBody CourseInput i) { return service.saveCourse(null,i); }
    @PutMapping("/admin/courses/{id}") @PreAuthorize("hasRole('SECRETARIA')")
    public Course updateCourse(@PathVariable String id,@Valid @RequestBody CourseInput i) { return service.saveCourse(id,i); }
    @DeleteMapping("/admin/courses/{id}") @PreAuthorize("hasRole('SECRETARIA')")
    public void deleteCourse(@PathVariable String id) { service.deleteCourse(id); }
    @PostMapping("/admin/disciplines") @PreAuthorize("hasRole('SECRETARIA')")
    public Discipline discipline(@Valid @RequestBody DisciplineInput i) { return service.saveDiscipline(null,i); }
    @PutMapping("/admin/disciplines/{id}") @PreAuthorize("hasRole('SECRETARIA')")
    public Discipline updateDiscipline(@PathVariable String id,@Valid @RequestBody DisciplineInput i) { return service.saveDiscipline(id,i); }
    @DeleteMapping("/admin/disciplines/{id}") @PreAuthorize("hasRole('SECRETARIA')")
    public void deleteDiscipline(@PathVariable String id) { service.deleteDiscipline(id); }
    @PostMapping("/admin/semesters") @PreAuthorize("hasRole('SECRETARIA')")
    public Map<String,String> semester(@Valid @RequestBody SemesterInput i) { return Map.of("id",service.createSemester(i).id); }
    @PostMapping("/admin/semesters/{id}/close") @PreAuthorize("hasRole('SECRETARIA')")
    public void close(@PathVariable String id) { service.close(id); }
    @GetMapping("/admin/billing") @PreAuthorize("hasRole('SECRETARIA')")
    public List<Semester.BillingEvent> events() { return service.semesters.findAll().stream().flatMap(s -> s.events.stream()).toList(); }
}