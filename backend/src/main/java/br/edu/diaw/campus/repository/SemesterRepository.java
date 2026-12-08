package br.edu.diaw.campus.repository;
import br.edu.diaw.campus.model.Semester;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface SemesterRepository extends MongoRepository<Semester, String> {}
