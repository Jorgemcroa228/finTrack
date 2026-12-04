package com.fintrack.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.fintrack.TestData;
import com.fintrack.admin.AdminDtos.AdminUpdateUserRequest;
import com.fintrack.admin.AdminDtos.AdminUserResponse;
import com.fintrack.common.ApiException;
import com.fintrack.user.Role;
import com.fintrack.user.User;
import com.fintrack.user.UserRepository;
import com.fintrack.wallet.WalletRepository;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserRepository users;
    @Mock
    private WalletRepository wallets;

    private AdminService service;
    private User admin;
    private User ana;

    @BeforeEach
    void setUp() {
        service = new AdminService(users, wallets);
        admin = TestData.user(1L, "admin@mail.com", "adminpass", Role.ADMIN);
        ana = TestData.user(2L, "ana@mail.com", "password1", Role.USER);
    }

    private static List<Object[]> counts(Object[]... rows) {
        return new ArrayList<>(List.of(rows));
    }

    @Test
    void listIncludesWalletCount() {
        when(users.findAllByOrderByCreatedAtAsc()).thenReturn(List.of(admin, ana));
        when(wallets.countWalletsByUser()).thenReturn(counts(new Object[] { 2L, 3L }));

        List<AdminUserResponse> list = service.listUsers();

        assertThat(list).extracting(AdminUserResponse::email).containsExactly("admin@mail.com", "ana@mail.com");
        assertThat(list).extracting(AdminUserResponse::walletCount).containsExactly(0L, 3L);
    }

    @Test
    void updateChangesNameEmailAndRole() {
        when(users.findById(2L)).thenReturn(Optional.of(ana));
        when(users.existsByEmail("ana.b@mail.com")).thenReturn(false);
        when(wallets.countWalletsByUser()).thenReturn(counts());

        AdminUserResponse response = service.updateUser(2L, new AdminUpdateUserRequest("Ana B", "Ana.B@mail.com", Role.ADMIN));

        assertThat(response.name()).isEqualTo("Ana B");
        assertThat(response.email()).isEqualTo("ana.b@mail.com");
        assertThat(response.role()).isEqualTo(Role.ADMIN);
        verify(users).save(ana);
    }

    @Test
    void updateToEmailInUseIsConflict() {
        when(users.findById(2L)).thenReturn(Optional.of(ana));
        when(users.existsByEmail("admin@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> service.updateUser(2L, new AdminUpdateUserRequest(null, "admin@mail.com", null)))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void demotingTheLastAdminIsConflict() {
        when(users.findById(1L)).thenReturn(Optional.of(admin));
        when(users.countByRole(Role.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.updateUser(1L, new AdminUpdateUserRequest(null, null, Role.USER)))
            .isInstanceOfSatisfying(ApiException.class, ex -> {
                assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(ex.getMessage()).isEqualTo(AdminService.LAST_ADMIN);
            });
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void deletingTheLastAdminIsConflict() {
        when(users.findById(1L)).thenReturn(Optional.of(admin));
        when(users.countByRole(Role.ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteUser(1L))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(users, never()).delete(any());
    }

    @Test
    void deleteRemovesUser() {
        when(users.findById(2L)).thenReturn(Optional.of(ana));

        service.deleteUser(2L);

        verify(users).delete(ana);
    }

    @Test
    void unknownUserIsNotFound() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteUser(99L))
            .isInstanceOfSatisfying(ApiException.class, ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
