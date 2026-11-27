package com.example.agent;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "agent")
public record AgentProperties(Execution execution, Filesystem filesystem, Web web, Email email) {
    public record Execution(int maxIterations, int timeoutSeconds, boolean requireApprovalForSideEffects) {}
    public record Filesystem(String root) {}
    public record Web(String searchUrl, String apiKey) {}
    public record Email(boolean enabled, String from) {}
}
