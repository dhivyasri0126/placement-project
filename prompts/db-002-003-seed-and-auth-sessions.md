# Prompt: DB-002 & DB-003 — Seed RBAC Permissions/Company Roles (V4) and Auth Session Tables (V5)

**Task IDs:** `DB-002`, `DB-003`  
**Phase:** Phase 2 — Database Foundation  
**Date:** 2026-12-08

## Prompt
1. Create `V4__seed_permissions_and_roles.sql` to map the 15 seeded permissions in `V1` to `STUDENT`, `STAFF`, and `SUPER_ADMIN` in `role_permissions`, and seed initial `company_roles` and `company_role_skill_requirements` for `Google`, `Amazon`, `Microsoft`, and `TCS`.
2. Create `V5__auth_sessions_and_reset.sql` to add `refresh_sessions` and `password_reset_tokens` tables with FKs and indexes per `docs/05-data-model.md` §11.

## Acceptance Criteria
- Flyway `V1`–`V5` apply cleanly on PostgreSQL 16 and `ddl-auto=validate` passes.
- Integration test verifies `role_permissions`, `company_roles`, and `company_role_skill_requirements` are populated.
