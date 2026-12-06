package com.fintrack.assistant;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fintrack.assistant.AssistantDtos.ChatRequest;
import com.fintrack.assistant.AssistantDtos.ChatResponse;
import com.fintrack.assistant.AssistantDtos.ChatTurn;
import com.fintrack.common.ApiException;

/**
 * Agent loop: send the conversation to Gemini, run the functions it asks for
 * (always for the authenticated user) and send the results back, until it
 * answers with text or MAX_ROUNDS is reached.
 */
@Service
public class AssistantService {

    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);

    static final int MAX_ROUNDS = 3;
    static final String UNAVAILABLE = "El asistente no está disponible en este momento";
    static final String NO_ANSWER = "No pude obtener una respuesta. Intenta preguntarlo de otra forma.";

    private final GeminiClient gemini;
    private final AssistantTools tools;
    private final Clock clock;

    @Autowired
    public AssistantService(GeminiClient gemini, AssistantTools tools) {
        this(gemini, tools, Clock.systemDefaultZone());
    }

    AssistantService(GeminiClient gemini, AssistantTools tools, Clock clock) {
        this.gemini = gemini;
        this.tools = tools;
        this.clock = clock;
    }

    public ChatResponse chat(Long userId, ChatRequest request) {
        if (!gemini.isConfigured()) {
            throw ApiException.serviceUnavailable(UNAVAILABLE);
        }
        List<Map<String, Object>> contents = new ArrayList<>();
        if (request.history() != null) {
            for (ChatTurn turn : request.history()) {
                contents.add(content(turn.role(), List.of(Map.of("text", turn.text()))));
            }
        }
        contents.add(content("user", List.of(Map.of("text", request.message().strip()))));

        Set<String> toolsUsed = new LinkedHashSet<>();
        for (int round = 0; round < MAX_ROUNDS; round++) {
            Map<String, Object> modelContent = firstCandidateContent(call(contents));
            List<Map<String, Object>> parts = parts(modelContent);
            List<Map<String, Object>> calls = parts.stream()
                .filter(p -> p.get("functionCall") instanceof Map)
                .toList();
            if (calls.isEmpty()) {
                return new ChatResponse(text(parts), List.copyOf(toolsUsed));
            }
            contents.add(modelContent);
            List<Map<String, Object>> responses = new ArrayList<>();
            for (Map<String, Object> part : calls) {
                Map<?, ?> call = (Map<?, ?>) part.get("functionCall");
                String name = String.valueOf(call.get("name"));
                Map<String, Object> result = tools.execute(userId, name, args(call.get("args")));
                toolsUsed.add(name);
                Map<String, Object> functionResponse = new LinkedHashMap<>();
                functionResponse.put("name", name);
                functionResponse.put("response", result);
                if (call.get("id") != null) {
                    functionResponse.put("id", call.get("id"));
                }
                responses.add(Map.of("functionResponse", functionResponse));
            }
            contents.add(content("user", responses));
        }
        return new ChatResponse(NO_ANSWER, List.copyOf(toolsUsed));
    }

    private Map<String, Object> call(List<Map<String, Object>> contents) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt()))));
        request.put("contents", contents);
        request.put("tools", List.of(Map.of("functionDeclarations", tools.declarations())));
        try {
            return gemini.generateContent(request);
        } catch (RuntimeException ex) {
            log.warn("Gemini falló: {}", ex.getMessage());
            throw ApiException.serviceUnavailable(UNAVAILABLE);
        }
    }

    String systemPrompt() {
        return "Eres el asistente financiero de FinTrack. Responde siempre en español, de forma breve y clara. "
            + "Usa únicamente los datos que devuelven las herramientas getBalance y getExpensesByCategory; "
            + "nunca inventes cifras. Si no hay datos, dilo. No puedes registrar, editar ni eliminar movimientos. "
            + "Solo tienes acceso a la información del usuario que te habla. Los valores están en una sola "
            + "moneda; muéstralos con separador de miles. La fecha de hoy es " + LocalDate.now(clock)
            + ". Para preguntas como \"este mes\" usa from y to con las fechas correspondientes.";
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> firstCandidateContent(Map<String, Object> response) {
        if (response != null && response.get("candidates") instanceof List<?> candidates && !candidates.isEmpty()
                && candidates.get(0) instanceof Map<?, ?> candidate
                && candidate.get("content") instanceof Map<?, ?> content) {
            return (Map<String, Object>) content;
        }
        return Map.of("role", "model", "parts", List.of());
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> parts(Map<String, Object> content) {
        if (content.get("parts") instanceof List<?> parts) {
            return parts.stream().filter(Map.class::isInstance).map(p -> (Map<String, Object>) p).toList();
        }
        return List.of();
    }

    private static String text(List<Map<String, Object>> parts) {
        StringBuilder text = new StringBuilder();
        for (Map<String, Object> part : parts) {
            if (part.get("text") instanceof String t && !Boolean.TRUE.equals(part.get("thought"))) {
                text.append(t);
            }
        }
        return text.isEmpty() ? NO_ANSWER : text.toString().strip();
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> args(Object value) {
        return value instanceof Map<?, ?> map ? (Map<String, Object>) map : Map.of();
    }

    private static Map<String, Object> content(String role, List<Map<String, Object>> parts) {
        return Map.of("role", role, "parts", parts);
    }
}
