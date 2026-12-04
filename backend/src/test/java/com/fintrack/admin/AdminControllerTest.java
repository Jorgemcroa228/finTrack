package com.fintrack.admin;

import static com.fintrack.TestData.jwtFor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.admin.AdminDtos.AdminUserResponse;
import com.fintrack.common.ApiException;
import com.fintrack.config.JwtConfig;
import com.fintrack.config.SecurityConfig;
import com.fintrack.user.Role;

@WebMvcTest(AdminController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class AdminControllerTest {

    private static final AdminUserResponse ANA = new AdminUserResponse(2L, "Ana", "ana@mail.com", Role.USER,
        LocalDateTime.of(2026, 12, 4, 10, 0), 3);

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AdminService adminService;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void userRoleReturns403() throws Exception {
        mockMvc.perform(get("/api/admin/users").with(jwtFor(2L, Role.USER))).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/admin/users/3").with(jwtFor(2L, Role.USER))).andExpect(status().isForbidden());

        verifyNoInteractions(adminService);
    }

    @Test
    void adminCanListWithoutHashesOrBalances() throws Exception {
        when(adminService.listUsers()).thenReturn(List.of(ANA));

        mockMvc.perform(get("/api/admin/users").with(jwtFor(1L, Role.ADMIN)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].email").value("ana@mail.com"))
            .andExpect(jsonPath("$[0].walletCount").value(3))
            .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
            .andExpect(jsonPath("$[0].balance").doesNotExist());
    }

    @Test
    void adminCanUpdate() throws Exception {
        when(adminService.updateUser(eq(2L), any())).thenReturn(ANA);

        mockMvc.perform(put("/api/admin/users/2").with(jwtFor(1L, Role.ADMIN)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"USER\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2));
    }

    @Test
    void invalidRoleReturns400() throws Exception {
        mockMvc.perform(put("/api/admin/users/2").with(jwtFor(1L, Role.ADMIN)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"SUPERUSER\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanDelete() throws Exception {
        mockMvc.perform(delete("/api/admin/users/2").with(jwtFor(1L, Role.ADMIN))).andExpect(status().isNoContent());

        verify(adminService).deleteUser(2L);
    }

    @Test
    void lastAdminConflictReturns409() throws Exception {
        when(adminService.updateUser(eq(1L), any())).thenThrow(ApiException.conflict(AdminService.LAST_ADMIN));

        mockMvc.perform(put("/api/admin/users/1").with(jwtFor(1L, Role.ADMIN)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"USER\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error").value(AdminService.LAST_ADMIN));
    }
}
