package com.example.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class AgentTools {
    private final JdbcTemplate jdbc;
    private final Path workspace;
    private final RestClient rest;
    private final AgentProperties properties;
    private final JavaMailSender mailSender;

    public AgentTools(JdbcTemplate jdbc, RestClient rest, AgentProperties properties,
                      org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSender) throws IOException {
        this.jdbc = jdbc;
        this.rest = rest;
        this.properties = properties;
        this.workspace = Path.of(properties.filesystem().root()).toAbsolutePath().normalize();
        Files.createDirectories(workspace);
        this.mailSender = mailSender.getIfAvailable();
    }

    @Tool(description = "Read a UTF-8 text file inside the agent workspace. Never use paths outside the workspace.")
    public String readWorkspaceFile(@ToolParam(description = "Relative file path") String relativePath) {
        try {
            Path file = safePath(relativePath);
            if (!Files.exists(file) || !Files.isRegularFile(file)) return "File not found.";
            return Files.readString(file);
        } catch (Exception e) { return "File read failed: " + e.getMessage(); }
    }

    @Tool(description = "Write a UTF-8 text file inside the agent workspace. This changes local data.")
    public String writeWorkspaceFile(@ToolParam(description = "Relative file path") String relativePath,
                                     @ToolParam(description = "Text content") String content) {
        try {
            Path file = safePath(relativePath);
            Files.createDirectories(file.getParent());
            Files.writeString(file, content);
            return "Wrote " + relativePath + " (" + content.length() + " characters).";
        } catch (Exception e) { return "File write failed: " + e.getMessage(); }
    }

    @Tool(description = "Run a read-only SQL query against the application PostgreSQL database. Only SELECT statements are allowed.")
    public List<Map<String,Object>> queryDatabase(
            @ToolParam(description = "A single read-only SELECT statement; no semicolons") String sql) {
        String normalized = sql == null ? "" : sql.strip().toLowerCase();
        if (!normalized.startsWith("select ") || normalized.contains(";") ||
                normalized.matches("(?s).*(insert|update|delete|drop|alter|truncate|create|grant|copy).*")) {
            return List.of(Map.of("error", "Only a single read-only SELECT query is allowed."));
        }
        try {
            return jdbc.queryForList(sql);
        } catch (Exception e) { return List.of(Map.of("error", e.getMessage())); }
    }

    @Tool(description = "Call an HTTP GET endpoint. Use only trusted, user-authorized public or internal URLs; never send secrets.")
    public String httpGet(@ToolParam(description = "Absolute HTTP or HTTPS URL") String url) {
        try {
            if (!(url.startsWith("https://") || url.startsWith("http://"))) return "Only HTTP(S) URLs are supported.";
            return rest.get().uri(url).retrieve().body(String.class);
        } catch (Exception e) { return "HTTP GET failed: " + e.getMessage(); }
    }

    @Tool(description = "Search the web using Tavily. Requires TAVILY_API_KEY. Returns concise search results.")
    public String webSearch(@ToolParam(description = "Search query") String query) {
        if (properties.web().apiKey() == null || properties.web().apiKey().isBlank())
            return "Web search is not configured. Set TAVILY_API_KEY.";
        try {
            Map<?,?> response = rest.post().uri(properties.web().searchUrl())
                    .header("Authorization", "Bearer " + properties.web().apiKey())
                    .body(Map.of("query", query, "max_results", 5, "search_depth", "basic"))
                    .retrieve().body(Map.class);
            return String.valueOf(response);
        } catch (Exception e) { return "Web search failed: " + e.getMessage(); }
    }

    @Tool(description = "Send an email. This is an external side effect and requires explicit approval from the caller.")
    public String sendEmail(@ToolParam(description = "Recipient email address") String to,
                            @ToolParam(description = "Email subject") String subject,
                            @ToolParam(description = "Plain text email body") String body) {
        if (!properties.email().enabled()) return "Email sending is disabled. Set AGENT_EMAIL_ENABLED=true and configure SMTP.";
        if (mailSender == null) return "Mail sender is unavailable. Configure SMTP.";
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(properties.email().from());
            message.setTo(to); message.setSubject(subject); message.setText(body);
            mailSender.send(message);
            return "Email sent to " + to;
        } catch (Exception e) { return "Email send failed: " + e.getMessage(); }
    }

    private Path safePath(String relative) {
        Path target = workspace.resolve(relative).normalize();
        if (!target.startsWith(workspace)) throw new SecurityException("Path escapes workspace");
        return target;
    }
}
