package com.fintrack.assistant;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AssistantDtos {

    private AssistantDtos() {
    }

    /** One previous turn of the conversation, kept by the frontend. */
    public record ChatTurn(@Pattern(regexp = "user|model") String role, @NotBlank @Size(max = 4000) String text) {
    }

    public record ChatRequest(@NotBlank @Size(max = 500) String message, @Valid @Size(max = 10) List<ChatTurn> history) {
    }

    public record ChatResponse(String answer, List<String> toolsUsed) {
    }
}
