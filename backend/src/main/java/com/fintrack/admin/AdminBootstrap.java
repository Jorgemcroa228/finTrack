package com.fintrack.admin;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.common.Emails;
import com.fintrack.user.Role;
import com.fintrack.user.User;
import com.fintrack.user.UserRepository;

/** Creates the first administrator from ADMIN_EMAIL / ADMIN_PASSWORD when there is none. */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email;
    private final String password;

    public AdminBootstrap(UserRepository users, PasswordEncoder encoder,
            @Value("${app.admin.email:}") String email,
            @Value("${app.admin.password:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsByRole(Role.ADMIN)) {
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            log.warn("There is no administrator. Set ADMIN_EMAIL and ADMIN_PASSWORD to create one on startup.");
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            log.warn("ADMIN_PASSWORD must be at least {} characters: administrator not created.", MIN_PASSWORD_LENGTH);
            return;
        }
        String normalized = Emails.normalize(email);
        User admin = users.findByEmail(normalized)
            .orElseGet(() -> new User("Administrador", normalized, encoder.encode(password), Role.ADMIN));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Administrator {} is ready.", normalized);
    }
}
