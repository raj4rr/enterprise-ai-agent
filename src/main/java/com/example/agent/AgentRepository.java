package com.example.agent;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AgentRepository {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    public AgentRepository(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc; this.mapper = mapper;
    }
    public void create(UUID id, String conversationId, String request) {
        jdbc.update("INSERT INTO agent_task(id,conversation_id,user_request,status) VALUES (?,?,?,'RUNNING')",
                id, conversationId, request);
    }
    public void update(UUID id, String status, String answer, int iterations) {
        jdbc.update("UPDATE agent_task SET status=?,final_answer=?,iterations=?,updated_at=now() WHERE id=?",
                status, answer, iterations, id);
    }
    public void event(UUID taskId, String type, String agent, Map<String,Object> data) {
        try {
            jdbc.update("INSERT INTO agent_task_event(task_id,event_type,agent_name,content) VALUES (?,?,?,?::jsonb)",
                    taskId, type, agent, mapper.writeValueAsString(data));
        } catch (Exception e) {
            throw new IllegalStateException("Unable to persist agent event", e);
        }
    }
    public List<ApiModels.AgentEvent> events(UUID taskId) {
        return jdbc.query("SELECT event_type,agent_name,content FROM agent_task_event WHERE task_id=? ORDER BY id",
                (rs, n) -> {
                    try {
                        Map<String, Object> content = mapper.readValue(rs.getString(3), new TypeReference<Map<String, Object>>() {});
                        return new ApiModels.AgentEvent(rs.getString(1), rs.getString(2), content);
                    } catch (Exception e) {
                        throw new IllegalStateException("Failed to parse event content json", e);
                    }
                }, taskId);
    }
}
