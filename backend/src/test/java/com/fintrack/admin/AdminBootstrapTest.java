package com.fintrack.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fintrack.TestData;
import com.fintrack.user.Role;
import com.fintrack.user.User;
import com.fintrack.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    @Mock
    private UserRepository users;

    private AdminBootstrap bootstrap(String email, String password) {
        return new AdminBootstrap(users, TestData.ENCODER, email, password);
    }

    @Test
    void createsAdminWhenThereIsNone() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(false);
        when(users.findByEmail("admin@mail.com")).thenReturn(Optional.empty());

        bootstrap("Admin@Mail.com", "adminpass").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("admin@mail.com");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.ADMIN);
        assertThat(TestData.ENCODER.matches("adminpass", saved.getValue().getPasswordHash())).isTrue();
    }

    @Test
    void doesNothingWhenAnAdminExists() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(true);

        bootstrap("admin@mail.com", "adminpass").run(null);

        verify(users, never()).save(any());
    }

    @Test
    void onlyWarnsWhenVariablesAreMissing() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(false);

        bootstrap("", "").run(null);

        verify(users, never()).save(any());
    }

    @Test
    void doesNotCreateAdminWithShortPassword() {
        when(users.existsByRole(Role.ADMIN)).thenReturn(false);

        bootstrap("admin@mail.com", "short").run(null);

        verify(users, never()).save(any());
    }

    @Test
    void promotesExistingUserWithThatEmail() {
        User ana = TestData.user(1L, "admin@mail.com", "password1", Role.USER);
        when(users.existsByRole(Role.ADMIN)).thenReturn(false);
        when(users.findByEmail("admin@mail.com")).thenReturn(Optional.of(ana));

        bootstrap("admin@mail.com", "adminpass").run(null);

        assertThat(ana.getRole()).isEqualTo(Role.ADMIN);
        assertThat(TestData.ENCODER.matches("password1", ana.getPasswordHash())).isTrue();
        verify(users).save(ana);
    }
}
