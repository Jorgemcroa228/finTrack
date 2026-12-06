package com.fintrack.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import com.fintrack.assistant.AssistantDtos.ChatRequest;
import com.fintrack.assistant.AssistantDtos.ChatResponse;
import com.fintrack.assistant.AssistantDtos.ChatTurn;
import com.fintrack.common.ApiException;

@ExtendWith(MockitoExtension.class)
class AssistantServiceTest {

    @Mock
    private GeminiClient gemini;
    @Mock
    private AssistantTools tools;

    private AssistantService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-05T12:00:00Z"), ZoneOffset.UTC);
        service = new AssistantService(gemini, tools, clock);
    }

    private static Map<String, Object> textAnswer(String text) {
        return Map.of("candidates", List.of(Map.of("content", Map.of("role", "model", "parts", List.of(Map.of("text", text))))));
    }

    private static Map<String, Object> functionCall(String name, Map<String, Object> args) {
        return Map.of("candidates", List.of(Map.of("content", Map.of("role", "model",
            "parts", List.of(Map.of("functionCall", Map.of("name", name, "args", args)))))));
    }

    @Test
    void answersDirectlyWithoutTools() {
        when(gemini.isConfigured()).thenReturn(true);
        when(gemini.generateContent(anyMap())).thenReturn(textAnswer("Hola, ¿en qué te ayudo?"));

        ChatResponse response = service.chat(7L, new ChatRequest("Hola", null));

        assertThat(response.answer()).isEqualTo("Hola, ¿en qué te ayudo?");
        assertThat(response.toolsUsed()).isEmpty();
        verify(tools, never()).execute(any(), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void runsTheRequestedToolForTheTokenUserAndSendsTheResultBack() {
        when(gemini.isConfigured()).thenReturn(true);
        when(gemini.generateContent(anyMap()))
            .thenReturn(functionCall("getBalance", Map.of()))
            .thenReturn(textAnswer("Tienes 1.799,50 disponibles."));
        when(tools.execute(7L, "getBalance", Map.of())).thenReturn(Map.of("balance", "1799.50"));

        ChatResponse response = service.chat(7L, new ChatRequest("¿Cuánto dinero tengo disponible?", null));

        assertThat(response.answer()).isEqualTo("Tienes 1.799,50 disponibles.");
        assertThat(response.toolsUsed()).containsExactly("getBalance");
        ArgumentCaptor<Map<String, Object>> request = ArgumentCaptor.forClass(Map.class);
        verify(gemini, times(2)).generateContent(request.capture());
        List<Map<String, Object>> contents = (List<Map<String, Object>>) request.getAllValues().get(1).get("contents");
        assertThat(contents).hasSize(3);
        assertThat(contents.get(2).toString()).contains("functionResponse").contains("1799.50");
    }

    @Test
    void canUseBothTools() {
        when(gemini.isConfigured()).thenReturn(true);
        when(gemini.generateContent(anyMap()))
            .thenReturn(functionCall("getBalance", Map.of()))
            .thenReturn(functionCall("getExpensesByCategory", Map.of("category", "Alimentación")))
            .thenReturn(textAnswer("Listo."));
        when(tools.execute(eq(7L), any(), anyMap())).thenReturn(Map.of("ok", true));

        ChatResponse response = service.chat(7L, new ChatRequest("Resumen", null));

        assertThat(response.toolsUsed()).containsExactly("getBalance", "getExpensesByCategory");
    }

    @Test
    void stopsAfterTheMaximumNumberOfRounds() {
        when(gemini.isConfigured()).thenReturn(true);
        when(gemini.generateContent(anyMap())).thenReturn(functionCall("getBalance", Map.of()));
        when(tools.execute(eq(7L), any(), anyMap())).thenReturn(Map.of("ok", true));

        ChatResponse response = service.chat(7L, new ChatRequest("Bucle", null));

        assertThat(response.answer()).isEqualTo(AssistantService.NO_ANSWER);
        verify(gemini, times(AssistantService.MAX_ROUNDS)).generateContent(anyMap());
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendsHistoryTheSystemPromptAndTheTools() {
        when(gemini.isConfigured()).thenReturn(true);
        when(gemini.generateContent(anyMap())).thenReturn(textAnswer("Ok"));

        service.chat(7L, new ChatRequest("¿Y este mes?", List.of(new ChatTurn("user", "Hola"), new ChatTurn("model", "Hola"))));

        ArgumentCaptor<Map<String, Object>> request = ArgumentCaptor.forClass(Map.class);
        verify(gemini).generateContent(request.capture());
        assertThat((List<?>) request.getValue().get("contents")).hasSize(3);
        assertThat(request.getValue().get("systemInstruction").toString()).contains("2026-12-05").contains("nunca inventes");
        assertThat(request.getValue()).containsKey("tools");
    }

    @Test
    void withoutApiKeyReturns503() {
        when(gemini.isConfigured()).thenReturn(false);

        assertThatThrownBy(() -> service.chat(7L, new ChatRequest("Hola", null)))
            .isInstanceOf(ApiException.class)
            .extracting(ex -> ((ApiException) ex).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void geminiFailureReturns503() {
        when(gemini.isConfigured()).thenReturn(true);
        when(gemini.generateContent(anyMap())).thenThrow(new IllegalStateException("timeout"));

        assertThatThrownBy(() -> service.chat(7L, new ChatRequest("Hola", null)))
            .isInstanceOf(ApiException.class)
            .hasMessage(AssistantService.UNAVAILABLE);
    }
}
