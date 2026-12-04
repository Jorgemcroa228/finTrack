package com.fintrack.user;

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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.fintrack.TestData;
import com.fintrack.auth.AuthDtos.AuthResponse;
import com.fintrack.auth.TokenService;
import com.fintrack.common.ApiException;
import com.fintrack.user.UserDtos.UpdateMeRequest;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository users;
    @Mock
    private TokenService tokens;

    private UserService service;
    private User ana;

    @BeforeEach
    void setUp() {
        service = new UserService(users, TestData.ENCODER, tokens);
        ana = TestData.user(1L, "ana@mail.com", "password1", Role.USER);
        when(users.findById(1L)).thenReturn(Optional.of(ana));
    }

    @Test
    void getMeReturnsUserWithoutHash() {
        UserResponse me = service.getMe(1L);

        assertThat(me.email()).isEqualTo("ana@mail.com");
        assertThat(me.role()).isEqualTo(Role.USER);
    }

    @Test
    void updateRequiresCurrentPassword() {
        UpdateMeRequest request = new UpdateMeRequest("Ana B", null, null, "wrong-pass");

        assertThatThrownBy(() -> service.updateMe(1L, request))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(users, never()).save(any());
    }

    @Test
    void updateChangesNameEmailAndPasswordAndReturnsNewToken() {
        when(users.existsByEmail("new@mail.com")).thenReturn(false);
        when(tokens.issue(ana)).thenReturn("new-token");

        AuthResponse response = service.updateMe(1L,
            new UpdateMeRequest(" Ana B ", "New@Mail.com", "newpassword", "password1"));

        assertThat(ana.getName()).isEqualTo("Ana B");
        assertThat(ana.getEmail()).isEqualTo("new@mail.com");
        assertThat(TestData.ENCODER.matches("newpassword", ana.getPasswordHash())).isTrue();
        assertThat(response.token()).isEqualTo("new-token");
        verify(users).save(ana);
    }

    @Test
    void updateToEmailInUseIsConflict() {
        when(users.existsByEmail("used@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.updateMe(1L, new UpdateMeRequest(null, "used@mail.com", null, "password1")))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void deleteWithCorrectPasswordDeletesUser() {
        service.deleteMe(1L, "password1");

        verify(users).delete(ana);
    }

    @Test
    void deleteWithWrongPasswordIsForbidden() {
        assertThatThrownBy(() -> service.deleteMe(1L, "wrong-pass"))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(users, never()).delete(any());
    }

    @Test
    void lastAdminCannotDeleteOwnAccount() {
        ana.setRole(Role.ADMIN);
        when(users.countByRole(Role.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteMe(1L, "password1"))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(users, never()).delete(any());
    }
}
