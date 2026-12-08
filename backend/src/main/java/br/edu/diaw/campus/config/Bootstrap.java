package br.edu.diaw.campus.config;

import br.edu.diaw.campus.model.User;
import br.edu.diaw.campus.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class Bootstrap implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String username, password;
    public Bootstrap(UserRepository users, PasswordEncoder encoder,
                     @Value("${app.bootstrap.username}") String username,
                     @Value("${app.bootstrap.password}") String password) {
        this.users = users; this.encoder = encoder;
        this.username = username.trim().toLowerCase(java.util.Locale.ROOT); this.password = password;
    }
    @Override public void run(String... args) {
        if (users.count() > 0) return;
        if (password.length() < 10 || username.isBlank())
            throw new IllegalStateException("No primeiro acesso, configure BOOTSTRAP_USERNAME e BOOTSTRAP_PASSWORD (mínimo 10 caracteres).");
        User u = new User(); u.username = username; u.name = "Secretaria Acadêmica";
        u.passwordHash = encoder.encode(password); u.role = User.Role.SECRETARIA;
        users.insert(u);
    }
}