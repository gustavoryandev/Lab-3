package br.edu.diaw.campus.model;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("disciplines")
public class Discipline {
    @Id public String id;
    public String name;
    public int credits;
    public String courseId;
}
