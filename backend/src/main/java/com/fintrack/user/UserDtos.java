package com.fintrack.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class UserDtos {

    private UserDtos() {
    }

    /** Fields left null are not changed. currentPassword is always required. */
    public record UpdateMeRequest(
        @Size(min = 1, max = 100) @Pattern(regexp = ".*\\S.*", message = "no puede estar vacío") String name,
        @Email @Size(max = 255) String email,
        @Size(min = 8, max = 72) String newPassword,
        @NotBlank String currentPassword) {
    }

    public record DeleteMeRequest(@NotBlank String currentPassword) {
    }
}
