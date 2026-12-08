# Prompt: FOUND-001 & FOUND-002 — Global ProblemDetails Exception Handler & Security 401/403 Handlers

**Task IDs:** `FOUND-001`, `FOUND-002`  
**Phase:** Phase 1 — Backend Foundation & Shared Contracts  
**Date:** 2026-12-08

## Prompt
1. Implement `com.careerpilot.shared.exception.GlobalExceptionHandler` (`@RestControllerAdvice`) returning RFC 9457 `ProblemDetail` responses for validation errors, bad requests, authentication/authorization failures, not found, conflict, payload too large, and unexpected server errors (without leaking stack traces).
2. Implement `RestAuthenticationEntryPoint` (401) and `RestAccessDeniedHandler` (403) returning `application/problem+json` `ProblemDetail` payloads, and wire them into `SecurityConfig`.

## Acceptance Criteria
- Validation, 400, 401, 403, 404, 409, 413, and 500 errors return structured RFC 9457 `ProblemDetail` JSON.
- Unauthenticated requests to protected endpoints return `401` `application/problem+json`.
- Authenticated requests lacking required role/authority return `403` `application/problem+json`.
- Unit and `@SpringBootTest` security integration tests pass.
