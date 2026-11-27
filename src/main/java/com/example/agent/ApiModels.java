package com.example.agent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ApiModels {
    private ApiModels() {}
    public record AgentRequest(
            @NotBlank @Size(max = 12000) String message,
            @Size(max = 120) String conversationId,
            String provider,
            boolean approveSideEffects) {}
    public record AgentResponse(
            UUID taskId, String conversationId, String status, String answer,
            int iterations, List<AgentEvent> events) {}
    public record AgentEvent(String type, String agent, Map<String, Object> data) {}
    public record HealthResponse(String status, String application, String activeChatModel) {}
}
