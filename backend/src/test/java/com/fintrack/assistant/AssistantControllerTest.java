package com.fintrack.assistant;

import static com.fintrack.TestData.jwtFor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fintrack.assistant.AssistantDtos.ChatResponse;
import com.fintrack.common.ApiException;
import com.fintrack.config.JwtConfig;
import com.fintrack.config.SecurityConfig;
import com.fintrack.user.Role;

@WebMvcTest(AssistantController.class)
@Import({ SecurityConfig.class, JwtConfig.class })
class AssistantControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private AssistantService service;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/assistant/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"Hola\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void answersForTheTokenUser() throws Exception {
        when(service.chat(eq(7L), any())).thenReturn(new ChatResponse("Tienes 100.", List.of("getBalance")));

        mockMvc.perform(post("/api/assistant/chat").with(jwtFor(7L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"¿Cuánto tengo?\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.answer").value("Tienes 100."))
            .andExpect(jsonPath("$.toolsUsed[0]").value("getBalance"));
    }

    @Test
    void emptyOrTooLongMessageReturns400() throws Exception {
        mockMvc.perform(post("/api/assistant/chat").with(jwtFor(7L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"  \"}"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/assistant/chat").with(jwtFor(7L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"" + "a".repeat(501) + "\"}"))
            .andExpect(status().isBadRequest());
        verify(service, never()).chat(any(), any());
    }

    @Test
    void unavailableAssistantReturns503() throws Exception {
        when(service.chat(eq(7L), any())).thenThrow(ApiException.serviceUnavailable("El asistente no está disponible en este momento"));

        mockMvc.perform(post("/api/assistant/chat").with(jwtFor(7L, Role.USER)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"Hola\"}"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.error").value("El asistente no está disponible en este momento"));
    }
}
