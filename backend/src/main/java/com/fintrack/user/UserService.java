package com.fintrack.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.auth.AuthDtos.AuthResponse;
import com.fintrack.auth.TokenService;
import com.fintrack.common.ApiException;
import com.fintrack.common.Emails;
import com.fintrack.user.UserDtos.UpdateMeRequest;

@Service
public class UserService {

    static final String LAST_ADMIN = "Debe quedar al menos un administrador";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public UserService(UserRepository users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    @Transactional(readOnly = true)
    public UserResponse getMe(Long userId) {
        return UserResponse.from(find(userId));
    }

    /** Returns a new token because name and role travel inside it. */
    @Transactional
    public AuthResponse updateMe(Long userId, UpdateMeRequest request) {
        User user = find(userId);
        checkPassword(user, request.currentPassword());
        if (request.name() != null) {
            user.setName(request.name().trim());
        }
        if (request.email() != null) {
            String email = Emails.normalize(request.email());
            if (!email.equals(user.getEmail()) && users.existsByEmail(email)) {
                throw ApiException.conflict("El correo ya está registrado");
            }
            user.setEmail(email);
        }
        if (request.newPassword() != null) {
            user.setPasswordHash(encoder.encode(request.newPassword()));
        }
        users.save(user);
        return new AuthResponse(tokens.issue(user), UserResponse.from(user));
    }

    @Transactional
    public void deleteMe(Long userId, String currentPassword) {
        User user = find(userId);
        checkPassword(user, currentPassword);
        if (user.getRole() == Role.ADMIN && users.countByRole(Role.ADMIN) <= 1) {
            throw ApiException.conflict(LAST_ADMIN);
        }
        users.delete(user);
    }

    private User find(Long userId) {
        return users.findById(userId).orElseThrow(() -> ApiException.unauthorized("Sesión no válida"));
    }

    /** 403 (not 401): the session is valid, only the confirmation password is wrong. */
    private void checkPassword(User user, String password) {
        if (!encoder.matches(password, user.getPasswordHash())) {
            throw ApiException.forbidden("La contraseña actual no es correcta");
        }
    }
}
