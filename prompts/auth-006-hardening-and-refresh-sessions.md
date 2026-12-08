# Prompt: AUTH-001, AUTH-002, AUTH-003 — Auth Security Hardening & Refresh Sessions

**Task IDs:** `AUTH-001`, `AUTH-002`, `AUTH-003`  
**Phase:** Phase 3 — Authentication & Authorization  
**Date:** 2026-12-08

## Prompt
1. (`AUTH-001`) Lock public `/api/v1/auth/register` to always assign `STUDENT` role regardless of client payload, and normalize email (`toLowerCase().trim()`) consistently in `register` and `login`.
2. (`AUTH-002`) Implement `RefreshSession` entity/repository backed by `V5` `refresh_sessions`, SHA-256 token hashing, rotation with reuse detection, `/logout` session revocation, `type` claim enforcement (`access` vs `refresh`), and full role+permission claims on refresh.
3. (`AUTH-003`) Enforce `Origin` allowlist validation on cookie-backed `/api/v1/auth/refresh` and `/api/v1/auth/logout` requests.

## Acceptance Criteria
- Public `/register` with `role: "SUPER_ADMIN"` creates a `STUDENT` user; duplicate email returns `409 Conflict`.
- Refresh tokens are rejected as `Bearer` access tokens; reuse of a rotated refresh token revokes all active sessions for that user; `/logout` revokes the session.
- Disallowed `Origin` on `/refresh` or `/logout` returns `403 Forbidden`.
- All unit and integration tests pass.
