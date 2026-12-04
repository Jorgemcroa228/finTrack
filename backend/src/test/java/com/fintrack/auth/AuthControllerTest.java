package com.fintrack.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import com.fintrack.user.Role;
import com.fintrack.user.UserResponse;

@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class AuthControllerTest {

    private static final AuthResponse OK = new AuthResponse("token",
        new UserResponse(1L, "Ana", "ana@mail.com", Role.USER));

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AuthService authService;

    @Test
    void registerReturns201WithTokenAndNoHash() throws Exception {
        when(authService.register(any())).thenReturn(OK);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"email\":\"ana@mail.com\",\"password\":\"password1\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token").value("token"))
            .andExpect(jsonPath("$.user.email").value("ana@mail.com"))
            .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void registerWithInvalidDataReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"email\":\"not-an-email\",\"password\":\"short\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void registerWithRepeatedEmailReturns409() throws Exception {
        when(authService.register(any())).thenThrow(ApiException.conflict("El correo ya está registrado"));

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ana\",\"email\":\"ana@mail.com\",\"password\":\"password1\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error").value("El correo ya está registrado"));
    }

    @Test
    void loginReturns200() throws Exception {
        when(authService.login(any())).thenReturn(OK);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ana@mail.com\",\"password\":\"password1\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("token"));
    }

    @Test
    void loginWithWrongCredentialsReturns401() throws Exception {
        when(authService.login(any())).thenThrow(ApiException.unauthorized(AuthService.INVALID_CREDENTIALS));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"ana@mail.com\",\"password\":\"wrong-pass\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").value(AuthService.INVALID_CREDENTIALS));
    }
}
