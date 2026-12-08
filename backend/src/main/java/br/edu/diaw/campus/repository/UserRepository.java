package br.edu.diaw.campus.repository;
import br.edu.diaw.campus.model.User;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface UserRepository extends MongoRepository<User, String> {
    Optional<User> findByUsername(String username);
}
