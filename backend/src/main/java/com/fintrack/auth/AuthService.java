package com.fintrack.auth;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.auth.AuthDtos.AuthResponse;
import com.fintrack.auth.AuthDtos.LoginRequest;
import com.fintrack.auth.AuthDtos.RegisterRequest;
import com.fintrack.common.ApiException;
import com.fintrack.common.Emails;
import com.fintrack.notification.UserRegisteredEvent;
import com.fintrack.user.Role;
import com.fintrack.user.User;
import com.fintrack.user.UserRepository;
import com.fintrack.user.UserResponse;

@Service
public class AuthService {

    static final String INVALID_CREDENTIALS = "Correo o contraseña incorrectos";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final ApplicationEventPublisher events;
    /** Compared against when the email does not exist, so both failures take about the same time. */
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder encoder, TokenService tokens,
            ApplicationEventPublisher events) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
        this.events = events;
        this.dummyHash = encoder.encode("fintrack-dummy-password");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = Emails.normalize(request.email());
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("El correo ya está registrado");
        }
        // Sign up always creates a USER; roles are only changed by an administrator.
        User user = users.save(new User(request.name().trim(), email, encoder.encode(request.password()), Role.USER));
        // Welcome email, sent after the commit (spec 005, M5).
        events.publishEvent(new UserRegisteredEvent(user.getEmail(), user.getName()));
        return response(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(Emails.normalize(request.email())).orElse(null);
        if (user == null) {
            encoder.matches(request.password(), dummyHash);
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        return response(user);
    }

    AuthResponse response(User user) {
        return new AuthResponse(tokens.issue(user), UserResponse.from(user));
    }
}
