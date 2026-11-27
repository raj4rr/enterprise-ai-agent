CREATE TABLE IF NOT EXISTS agent_task (
    id UUID PRIMARY KEY,
    conversation_id VARCHAR(120) NOT NULL,
    user_request TEXT NOT NULL,
    status VARCHAR(30) NOT NULL,
    final_answer TEXT,
    iterations INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS agent_task_event (
    id BIGSERIAL PRIMARY KEY,
    task_id UUID NOT NULL REFERENCES agent_task(id) ON DELETE CASCADE,
    event_type VARCHAR(50) NOT NULL,
    agent_name VARCHAR(80),
    content JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
