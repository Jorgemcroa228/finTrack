package com.fintrack;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.util.ReflectionTestUtils;

import com.fintrack.user.Role;
import com.fintrack.user.User;
import com.fintrack.wallet.Wallet;

public final class TestData {

    /** Low cost factor: real BCrypt behaviour, fast tests. */
    public static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(4);

    private TestData() {
    }

    public static User user(long id, String email, String rawPassword, Role role) {
        User user = new User("User " + id, email, ENCODER.encode(rawPassword), role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    public static Wallet wallet(long id, long userId, String name, String rawPassword) {
        Wallet wallet = new Wallet(userId, name, ENCODER.encode(rawPassword));
        ReflectionTestUtils.setField(wallet, "id", id);
        return wallet;
    }

    /** MockMvc request authenticated as the given user id and role. */
    public static JwtRequestPostProcessor jwtFor(long userId, Role role) {
        return SecurityMockMvcRequestPostProcessors.jwt()
            .jwt(jwt -> jwt.subject(String.valueOf(userId)).claim("role", role.name()))
            .authorities(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
}
