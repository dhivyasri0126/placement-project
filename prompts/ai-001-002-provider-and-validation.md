# Prompt: AI-001 & AI-002 — AI Provider Abstraction, Validation & Request Logging

**Task IDs:** `AI-001`, `AI-002`  
**Phase:** Phase 7 — AI Provider Abstraction  
**Date:** 2026-12-08

## Prompt
1. (`AI-001`) Implement `AiProvider` interface, `OpenRouterAdapter`, `GroqAdapter`, `AiProviderRouter`, externalized `ai.*` configuration, timeouts, and bounded retries. Fail loudly if `apiKey` is missing when invoked.
2. (`AI-002`) Implement `PromptRegistry` (versioned prompts + untrusted-data isolation), `AiOutputValidator` (schema + bounds validation), `AiRequestLog` entity/repository (`V1` `ai_request_logs`), and `AiApplicationService`.

## Acceptance Criteria
- Business services depend only on `AiApplicationService` / `AiProvider`, never OpenRouter/Groq SDKs.
- Invalid AI JSON outputs fail validation and are never persisted as completed domain records.
- Every AI invocation logs provider, model, token usage, latency, and status to `ai_request_logs`.
- Unit tests verify OpenRouter/Groq adapter parsing, fail-loud missing key, retry behavior, and invalid JSON rejection.
