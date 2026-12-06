package com.fintrack.assistant;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fintrack.assistant.AssistantDtos.ChatRequest;
import com.fintrack.assistant.AssistantDtos.ChatResponse;
import com.fintrack.common.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {

    private final AssistantService service;

    public AssistantController(AssistantService service) {
        this.service = service;
    }

    /** The user id comes from the JWT; the tools never see another user's data. */
    @PostMapping("/chat")
    public ChatResponse chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChatRequest request) {
        return service.chat(CurrentUser.id(jwt), request);
    }
}
