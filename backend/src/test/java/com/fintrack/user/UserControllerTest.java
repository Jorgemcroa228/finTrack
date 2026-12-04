package com.fintrack.user;

import static com.fintrack.TestData.jwtFor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.auth.AuthDtos.AuthResponse;
import com.fintrack.common.ApiException;
import com.fintrack.config.JwtConfig;
import com.fintrack.config.SecurityConfig;

@WebMvcTest(UserController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class UserControllerTest {

    private static final UserResponse ANA = new UserResponse(1L, "Ana", "ana@mail.com", Role.USER);

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private UserService userService;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void getMeUsesTheIdFromTheToken() throws Exception {
        when(userService.getMe(1L)).thenReturn(ANA);

        mockMvc.perform(get("/api/users/me").with(jwtFor(1L, Role.USER)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("ana@mail.com"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void updateMeReturnsNewToken() throws Exception {
        when(userService.updateMe(eq(1L), any())).thenReturn(new AuthResponse("new-token", ANA));

        mockMvc.perform(put("/api/users/me").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"currentPassword\":\"password1\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("new-token"));
    }

    @Test
    void updateMeWithoutCurrentPasswordReturns400() throws Exception {
        mockMvc.perform(put("/api/users/me").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void updateMeWithWrongPasswordReturns403() throws Exception {
        when(userService.updateMe(eq(1L), any())).thenThrow(ApiException.forbidden("La contraseña actual no es correcta"));

        mockMvc.perform(put("/api/users/me").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"currentPassword\":\"wrong-pass\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error").value("La contraseña actual no es correcta"));
    }

    @Test
    void deleteMeReturns204() throws Exception {
        mockMvc.perform(delete("/api/users/me").with(jwtFor(1L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"password1\"}"))
            .andExpect(status().isNoContent());

        verify(userService).deleteMe(1L, "password1");
    }
}
