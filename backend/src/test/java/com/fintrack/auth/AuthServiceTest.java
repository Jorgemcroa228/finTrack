package com.fintrack.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import com.fintrack.TestData;
import com.fintrack.auth.AuthDtos.AuthResponse;
import com.fintrack.auth.AuthDtos.LoginRequest;
import com.fintrack.auth.AuthDtos.RegisterRequest;
import com.fintrack.common.ApiException;
import com.fintrack.notification.UserRegisteredEvent;
import com.fintrack.user.Role;
import com.fintrack.user.User;
import com.fintrack.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;
    @Mock
    private TokenService tokens;
    @Mock
    private ApplicationEventPublisher events;

    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, TestData.ENCODER, tokens, events);
    }

    @Test
    void registerStoresHashNormalizedEmailAndUserRole() {
        when(users.existsByEmail("ana@mail.com")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(tokens.issue(any())).thenReturn("token");

        AuthResponse response = service.register(new RegisterRequest(" Ana ", " Ana@Mail.com ", "password1"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("password1").startsWith("$2a$");
        assertThat(TestData.ENCODER.matches("password1", saved.getValue().getPasswordHash())).isTrue();
        assertThat(saved.getValue().getEmail()).isEqualTo("ana@mail.com");
        assertThat(saved.getValue().getName()).isEqualTo("Ana");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(response.token()).isEqualTo("token");
    }

    @Test
    void registerWithRepeatedEmailIsConflict() {
        when(users.existsByEmail("ana@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("Ana", "ana@mail.com", "password1")))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(users, never()).save(any());
    }

    @Test
    void loginWithCorrectPasswordReturnsToken() {
        User user = TestData.user(1L, "ana@mail.com", "password1", Role.USER);
        when(users.findByEmail("ana@mail.com")).thenReturn(Optional.of(user));
        when(tokens.issue(user)).thenReturn("token");

        AuthResponse response = service.login(new LoginRequest("ANA@mail.com", "password1"));

        assertThat(response.token()).isEqualTo("token");
        assertThat(response.user().email()).isEqualTo("ana@mail.com");
    }

    @Test
    void wrongPasswordAndUnknownEmailFailTheSameWay() {
        User user = TestData.user(1L, "ana@mail.com", "password1", Role.USER);
        when(users.findByEmail("ana@mail.com")).thenReturn(Optional.of(user));
        when(users.findByEmail("nobody@mail.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("ana@mail.com", "wrong-pass")))
            .isInstanceOfSatisfying(ApiException.class, ex -> {
                assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                assertThat(ex.getMessage()).isEqualTo(AuthService.INVALID_CREDENTIALS);
            });
        assertThatThrownBy(() -> service.login(new LoginRequest("nobody@mail.com", "password1")))
            .isInstanceOfSatisfying(ApiException.class, ex -> {
                assertThat(ex.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                assertThat(ex.getMessage()).isEqualTo(AuthService.INVALID_CREDENTIALS);
            });
    }

    @Test
    void registerPublishesTheWelcomeEmailEvent() {
        when(users.existsByEmail("ana@mail.com")).thenReturn(false);
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(tokens.issue(any())).thenReturn("token");

        service.register(new RegisterRequest("Ana", "ana@mail.com", "password1"));

        verify(events).publishEvent(new UserRegisteredEvent("ana@mail.com", "Ana"));
    }
}
