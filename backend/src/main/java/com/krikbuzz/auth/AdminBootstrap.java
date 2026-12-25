package com.krikbuzz.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public AdminBootstrap(
        UserRepository users,
        PasswordEncoder encoder,
        @Value("${app.admin.email:}") String email,
        @Value("${app.admin.password:}") String password
    ) {
        this.users = users;
        this.encoder = encoder;
        this.email = email == null ? "" : email.trim().toLowerCase();
        this.password = password == null ? "" : password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) return;
        if (email.isBlank() || password.isBlank()) {
            throw new IllegalStateException("Both ADMIN_EMAIL and ADMIN_PASSWORD must be set together");
        }
        if (password.length() < 12) {
            throw new IllegalStateException("ADMIN_PASSWORD must be at least 12 characters");
        }
        if (!users.existsByEmail(email)) {
            users.save(new User(email, encoder.encode(password), "Krikbuzz Admin", Role.ADMIN));
        }
    }
}
