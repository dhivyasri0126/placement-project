# Prompt: BASE-001 — Fix Backend Test Database Configuration

**Task ID:** `BASE-001`  
**Phase:** Phase 0 — Repository & Toolchain Baseline  
**Date:** 2026-12-08

## Prompt
Review the failing `CareerpilotBackendApplicationTests.contextLoads` test and configure the backend test database so that `./mvnw test` runs and validates Flyway migrations and JPA schema validation reliably.

## Decision Point
- **Option A:** Configure H2 in PostgreSQL compatibility mode in `src/test/resources/application.properties`. Fast, no Docker required, but diverges from PostgreSQL-specific SQL (`TIMESTAMPTZ`, `jsonb`, RLS).
- **Option B (Recommended — Selected):** Use **Testcontainers PostgreSQL** (`spring-boot-testcontainers` + `testcontainers-postgresql` + `testcontainers-junit-jupiter` with `postgres:16-alpine` and `@ServiceConnection`). Guarantees 100% Flyway SQL and PostgreSQL 16 parity.

## Acceptance Criteria
- `careerpilot-backend/src/test/resources/application.properties` is populated for test execution.
- `CareerpilotBackendApplicationTests.contextLoads` passes against a real PostgreSQL 16 Testcontainer with Flyway migrations (`V1`–`V3`) and `spring.jpa.hibernate.ddl-auto=validate`.
- `./mvnw test` exits with code `0` (0 failures, 0 errors, 0 skipped).
