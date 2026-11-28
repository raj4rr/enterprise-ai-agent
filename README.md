# Enterprise AI Agent MVP (Java 21)

A runnable starter implementation of:

**LLM + Instructions + Tools + Context/Memory + External Agent Loop**

## Included

- Java 21, Spring Boot 3.4.12, Spring AI 1.0.3
- OpenAI and Ollama model starters (select one active provider at startup)
- Bounded supervisor-style multi-agent loop with planner/researcher/executor/reviewer roles
- Tool calling: read/write workspace files, read-only PostgreSQL query, HTTP GET, Tavily web search, SMTP email
- MCP client starter dependency and discovery hook for externally configured MCP tool providers
- PostgreSQL task/event persistence and Spring AI JDBC conversation memory
- Spring AI JDBC conversation memory; Redis task status/cache
- REST API, Docker Compose, health endpoint, basic Spring context test

## Important MVP boundaries

1. The included multi-agent implementation is a **single supervisor LLM orchestrating specialist roles through instructions**, not independent concurrently-running agent processes. This keeps the MVP understandable and bounded. A later iteration can split each role into its own model/client and add delegation.
2. Redis stores task status/cache. Conversation history is persisted through Spring AI's JDBC chat-memory repository in PostgreSQL. Semantic long-term memory / RAG ingestion is not included in this first MVP.
3. MCP support is wired to Spring AI `ToolCallbackProvider` discovery. Add MCP server connections under `spring.ai.mcp.client` using the exact transport configuration for the MCP servers you deploy; do not enable MCP without trusted server configuration.
4. The `approveSideEffects` request field is retained in the API contract, but the current MVP does not enforce per-tool approval inside Spring AI's automatic tool-calling loop. Keep email disabled and do not expose this API publicly until approval middleware is added.
5. HTTP GET and web search need production SSRF protection, URL allowlists, rate limiting and response-size limits before deployment.
6. The database tool is read-only and only permits one SELECT statement. Restrict its DB role further in production.
7. OpenAI and Ollama are both configured, but Spring AI auto-configuration selects one chat model at application startup using `AI_CHAT_MODEL`. Per-request dynamic model switching is a follow-up enhancement.

## Prerequisites

- JDK 21
- Maven 3.9+
- Docker + Docker Compose
- Optional: OpenAI API key, Tavily API key, SMTP account

## 1. Configure

```bash
cp .env.example .env
# Edit .env and set OPENAI_API_KEY if using OpenAI.
```

## 2. Start infrastructure

```bash
docker compose up -d postgres redis
```

PostgreSQL is exposed on host port `5434` to avoid conflicting with a local PostgreSQL on `5432`. Redis is on `6380`.

## 3. Run locally with Ollama

Start Ollama separately or use the compose profile:

```bash
docker compose --profile local-llm up -d ollama
docker exec -it agent-ollama ollama pull qwen2.5:1.5b
```

Set `OLLAMA_BASE_URL=http://localhost:11434` in `.env` when running the app on your host, then:

```bash
AI_CHAT_MODEL=ollama mvn spring-boot:run
```

For local host execution, Docker Compose's `.env` is not automatically loaded by Maven. Export variables or use `source .env` after converting the file to shell-compatible assignments.

## 4. Run with OpenAI

```bash
export OPENAI_API_KEY="your-key"
export AI_CHAT_MODEL=openai
mvn spring-boot:run
```

## 5. Run the app in Docker

```bash
docker compose --profile app up --build
```

For Docker app + Ollama, start both profiles and use `OLLAMA_BASE_URL=http://ollama:11434`:

```bash
docker compose --profile local-llm --profile app up --build
docker exec -it agent-ollama ollama pull qwen2.5:1.5b
```

## 6. Call the API

```bash
curl -X POST http://localhost:8082/api/v1/agent/run \
  -H 'Content-Type: application/json' \
  -d '{
    "message": "Use the database tool to inspect the agent_task table and summarize the latest task statuses.",
    "conversationId": "demo-session-1",
    "approveSideEffects": false
  }'
```

Health:

```bash
curl http://localhost:8082/api/v1/agent/health
curl http://localhost:8082/actuator/health
```

## 7. Try tools

- Filesystem: "Write a file named notes/demo.txt containing a short deployment checklist, then read it back."
- Database: "Run SELECT count(*) AS tasks FROM agent_task."
- Web: "Search the web for the latest Spring AI MCP documentation and summarize sources." Requires `TAVILY_API_KEY`.
- HTTP: "GET https://example.com and summarize the response."
- Email: disabled by default. Configure SMTP and set `AGENT_EMAIL_ENABLED=true`. Do not enable until explicit approval middleware is implemented.

## 8. Tests

```bash
mvn test
```

The context test requires PostgreSQL and Redis because the application context uses those services. Start infrastructure first.

## API contract

`POST /api/v1/agent/run`

```json
{
  "message": "Your task",
  "conversationId": "optional-session-id",
  "provider": "optional-metadata",
  "approveSideEffects": false
}
```

Returns a task ID, conversation ID, status, answer, iteration count, and persisted event timeline.

## Production hardening checklist

- Add authentication/authorization (OAuth2 resource server / JWT).
- Add per-tool authorization and explicit approval workflow for all external side effects.
- Add URL allowlists, DNS/IP checks and SSRF protection for HTTP tools.
- Add timeouts, retries, circuit breakers, rate limits and token budgets.
- Add MCP server authentication and trust registry.
- Add document ingestion, chunking, embeddings and retrieval evaluation for RAG.
- Add asynchronous task API, cancellation, streaming events and durable queue.
- Add structured output schemas and independent specialist agents.
- Use separate least-privilege database roles and secrets manager.
