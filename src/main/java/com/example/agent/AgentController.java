package com.example.agent;

import jakarta.validation.Valid;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/agent")
public class AgentController {
    private final AgentOrchestrator orchestrator;
    private final ChatModel chatModel;

    public AgentController(AgentOrchestrator orchestrator, ChatModel chatModel) {
        this.orchestrator = orchestrator; this.chatModel = chatModel;
    }

    @PostMapping("/run")
    public ResponseEntity<ApiModels.AgentResponse> run(@Valid @RequestBody ApiModels.AgentRequest request) {
        return ResponseEntity.ok(orchestrator.run(request));
    }

    @GetMapping("/health")
    public ApiModels.HealthResponse health() {
        return new ApiModels.HealthResponse("UP", "enterprise-ai-agent", chatModel.getClass().getSimpleName());
    }
}
