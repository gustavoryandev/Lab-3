package br.edu.diaw.campus.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("users")
public class User {
    public enum Role { ALUNO, PROFESSOR, SECRETARIA }
    @Id public String id;
    @Indexed(unique = true) public String username;
    public String name;
    @JsonIgnore public String passwordHash;
    public Role role;
    public String courseId;
}
