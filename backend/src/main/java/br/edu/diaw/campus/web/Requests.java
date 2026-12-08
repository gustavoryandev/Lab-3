package br.edu.diaw.campus.web;

import br.edu.diaw.campus.model.User.Role;
import br.edu.diaw.campus.model.Semester.Choice;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public final class Requests {
    private Requests() {}
    public record CourseInput(@NotBlank @Size(max=120) String name, @Min(1) @Max(1000) int credits) {}
    public record DisciplineInput(@NotBlank @Size(max=120) String name, @Min(1) @Max(100) int credits, @NotBlank String courseId) {}
    public record UserInput(@NotBlank @Pattern(regexp="[a-zA-Z0-9._@-]{3,80}") String username,
        @NotBlank @Size(max=120) String name, @NotBlank @Size(min=10,max=72) String password,
        @NotNull Role role, String courseId) {}
    public record UserUpdate(@NotBlank @Size(max=120) String name, String courseId, @Size(max=72) String password) {}
    public record OfferingInput(@NotBlank String disciplineId, @NotBlank String professorId) {}
    public record SemesterInput(@NotBlank @Size(max=80) String name, @NotBlank String courseId,
        @NotNull Instant opensAt, @NotNull Instant closesAt,
        @NotNull @Size(min=1,max=100) List<@jakarta.validation.Valid OfferingInput> offerings) {}
    public record EnrollmentInput(@NotBlank String offeringId, @NotNull Choice choice) {}
    public record PasswordInput(@NotBlank String currentPassword, @Size(min=10,max=72) @NotBlank String newPassword) {}
}