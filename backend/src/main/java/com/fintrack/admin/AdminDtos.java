package com.fintrack.admin;

import java.time.LocalDateTime;

import com.fintrack.user.Role;
import com.fintrack.user.User;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AdminDtos {

    private AdminDtos() {
    }

    /** What an administrator sees: no password hash and no balances. */
    public record AdminUserResponse(Long id, String name, String email, Role role, LocalDateTime createdAt,
            long walletCount) {
        static AdminUserResponse from(User user, long walletCount) {
            return new AdminUserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.getCreatedAt(), walletCount);
        }
    }

    /** Fields left null are not changed. Passwords cannot be changed here. */
    public record AdminUpdateUserRequest(
        @Size(min = 1, max = 100) @Pattern(regexp = ".*\\S.*", message = "no puede estar vacío") String name,
        @Email @Size(max = 255) String email,
        Role role) {
    }
}
