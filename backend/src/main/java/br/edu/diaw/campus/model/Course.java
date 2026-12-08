package br.edu.diaw.campus.model;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("courses")
public class Course {
    @Id public String id;
    public String name;
    public int credits;
}
