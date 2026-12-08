package br.edu.diaw.campus.repository;
import br.edu.diaw.campus.model.Course;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface CourseRepository extends MongoRepository<Course, String> {}
