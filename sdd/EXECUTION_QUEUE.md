# Current Execution Queue — CareerPilot

> **Rule:** Work strictly in dependency order. Never start a downstream task while an upstream dependency or `BLK-*` is unresolved. Update this file as soon as the active task is `[VERIFIED]`.

---

## 1. Active Ordered Queue (Immediate Next Steps)

| Order | Task ID | Phase | Priority | Summary | Unblocks |
|---|---|---|---|---|---|
| **1 (NOW)** | `BASE-001` | P0 | P0 | Fix backend test DB config (`contextLoads` green) | `FOUND-001`, `DB-001` |
| **2** | `BASE-002` | P0 | P1 | Fix 5 `oxlint` warnings in `AuthContext.tsx` | `FE-001`, `FE-002` |
| **3** | `FOUND-001` | P1 | P0 | Global RFC 9457 `ProblemDetails` `@RestControllerAdvice` | `FOUND-002`, `AUTH-001`, `PROF-001`, `RES-001`, `AI-001` |
| **4** | `FOUND-002` | P1 | P0 | Custom `AuthenticationEntryPoint` & `AccessDeniedHandler` | `AUTH-001`, `AUTH-002` |
| **5** | `DB-001` | P2 | P0 | Verify `V1`–`V3` Flyway migrations against live Postgres 16 | `DB-002`, `DB-003` |
| **6** | `DB-002` | P2 | P0 | `V4` migration: seed `role_permissions` + sample `company_roles` & skills | `AUTH-001`, `PROF-001`, `COMP-001` |
| **7** | `AUTH-001` | P3 | P0 | Lock `/register` to `STUDENT` + fix email casing bug | `STF-001`, `ADM-001` |

---

## 2. NEXT TASK TO EXECUTE: `BASE-001`

### Task
Fix Backend Test Database Configuration so `CareerpilotBackendApplicationTests.contextLoads` and all Maven tests pass.

### Before Starting — Inspect
- [careerpilot-backend/pom.xml](../careerpilot-backend/pom.xml)
- [careerpilot-backend/src/main/resources/application.properties](../careerpilot-backend/src/main/resources/application.properties)
- [careerpilot-backend/src/test/resources/application.properties](../careerpilot-backend/src/test/resources/application.properties) (currently 0 bytes)
- [careerpilot-backend/src/test/java/com/careerpilot/CareerpilotBackendApplicationTests.java](../careerpilot-backend/src/test/java/com/careerpilot/CareerpilotBackendApplicationTests.java)

### Decision Required Before Coding
- **Option A:** Configure H2 in PostgreSQL compatibility mode (`jdbc:h2:mem:testdb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH`) in `src/test/resources/application.properties` — fast and requires no Docker for unit/context tests, but may diverge on PostgreSQL-specific `jsonb`/RLS syntax later.
- **Option B (Recommended):** Use **Testcontainers PostgreSQL** (`org.testcontainers:postgresql`) or dedicated local test Postgres for `@SpringBootTest` / Flyway tests — guarantees 100% Flyway SQL and PostgreSQL parity.

### Implementation Steps
1. Document the prompt in `prompts/base-005-fix-backend-test-db.md` per [prompts/README.md](../prompts/README.md).
2. Apply the chosen test DB configuration in `careerpilot-backend/src/test/resources/application.properties` (and `pom.xml` if Option B is chosen).
3. Verify `CareerpilotBackendApplicationTests.contextLoads` and all controller tests run cleanly.

### Validation Command
```bash
cd careerpilot-backend && ./mvnw test
```

### Definition of Done
- `./mvnw test` exits with code `0` (0 errors, 0 failures, 0 skipped).
- `BASE-001` marked `[VERIFIED]` in [sdd/MASTER_TRACKER.md](./MASTER_TRACKER.md).
- `BLK-001` and `TD-001` closed in [sdd/DECISIONS_AND_BLOCKERS.md](./DECISIONS_AND_BLOCKERS.md).
- Queue advanced to **`BASE-002`**.
