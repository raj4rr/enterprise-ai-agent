#!/usr/bin/env bash
set -euo pipefail
curl -fsS http://localhost:8080/api/v1/agent/health
echo
curl -fsS -X POST http://localhost:8080/api/v1/agent/run \
  -H 'Content-Type: application/json' \
  -d '{"message":"Say hello and explain your available tools.","conversationId":"smoke-test","approveSideEffects":false}'
echo
