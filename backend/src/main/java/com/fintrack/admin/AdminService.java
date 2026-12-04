package com.fintrack.admin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintrack.admin.AdminDtos.AdminUpdateUserRequest;
import com.fintrack.admin.AdminDtos.AdminUserResponse;
import com.fintrack.common.ApiException;
import com.fintrack.common.Emails;
import com.fintrack.user.Role;
import com.fintrack.user.User;
import com.fintrack.user.UserRepository;
import com.fintrack.wallet.WalletRepository;

@Service
public class AdminService {

    static final String LAST_ADMIN = "Debe quedar al menos un administrador";

    private final UserRepository users;
    private final WalletRepository wallets;

    public AdminService(UserRepository users, WalletRepository wallets) {
        this.users = users;
        this.wallets = wallets;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> listUsers() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : wallets.countWalletsByUser()) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return users.findAllByOrderByCreatedAtAsc().stream()
            .map(user -> AdminUserResponse.from(user, counts.getOrDefault(user.getId(), 0L)))
            .toList();
    }

    @Transactional
    public AdminUserResponse updateUser(Long id, AdminUpdateUserRequest request) {
        User user = find(id);
        if (request.role() != null && request.role() != user.getRole()) {
            if (user.getRole() == Role.ADMIN) {
                requireAnotherAdmin();
            }
            user.setRole(request.role());
        }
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
        users.save(user);
        return AdminUserResponse.from(user, walletCount(user.getId()));
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = find(id);
        if (user.getRole() == Role.ADMIN) {
            requireAnotherAdmin();
        }
        users.delete(user);
    }

    private void requireAnotherAdmin() {
        if (users.countByRole(Role.ADMIN) <= 1) {
            throw ApiException.conflict(LAST_ADMIN);
        }
    }

    private long walletCount(Long userId) {
        return wallets.countWalletsByUser().stream()
            .filter(row -> userId.equals(row[0]))
            .mapToLong(row -> (Long) row[1])
            .findFirst()
            .orElse(0L);
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("Usuario no encontrado"));
    }
}
