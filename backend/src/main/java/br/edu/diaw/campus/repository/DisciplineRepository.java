package br.edu.diaw.campus.repository;
import br.edu.diaw.campus.model.Discipline;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface DisciplineRepository extends MongoRepository<Discipline, String> {}
