# Current Execution Queue — CareerPilot

> **Rule:** Work strictly in dependency order. Never start a downstream task while an upstream dependency or `BLK-*` is unresolved. Update this file as soon as the active task is `[VERIFIED]`.

---

## 1. Active Ordered Queue (Immediate Next Steps)

| Order | Task ID | Phase | Priority | Summary | Unblocks |
|---|---|---|---|---|---|
| **1 (NOW)** | `DB-002` | P2 | P0 | `V4` migration: seed `role_permissions` + sample `company_roles` & skills | `AUTH-001`, `PROF-001`, `COMP-001` |
| **2** | `DB-003` | P2 | P0 | `V5` migration: `refresh_sessions` & `password_reset_tokens` | `AUTH-002`, `AUTH-004` |
| **3** | `AUTH-001` | P3 | P0 | Lock `/register` to `STUDENT` + fix email casing bug | `STF-001`, `ADM-001` |
| **4** | `AUTH-002` | P3 | P0 | Server-side `refresh_sessions` rotation/revocation & token `type` check | `AUTH-003`, `SEC-001` |
| **5** | `BASE-003` | P0 | P1 | Setup Vitest + React Testing Library for frontend | `FE-001`, `FE-002` |
| **6** | `FOUND-003` | P1 | P1 | Implement `AuditLog` entity, repository & `AuditService` | `AI-001`, `STF-001`, `ADM-001` |

---

## 2. NEXT TASK TO EXECUTE: `DB-002`

### Task
Create Flyway migration `V4__seed_permissions_and_roles.sql` to populate `role_permissions` for `STUDENT`, `STAFF`, and `SUPER_ADMIN` and seed initial `company_roles` and `company_role_skill_requirements` for the seeded companies (`Google`, `Amazon`, `Microsoft`, `TCS`).

### Before Starting — Inspect
- [V1__initial_schema.sql](../careerpilot-backend/src/main/resources/db/migration/V1__initial_schema.sql) (15 seeded `permissions` + 3 `roles`)
- [V2__companies.sql](../careerpilot-backend/src/main/resources/db/migration/V2__companies.sql) (4 seeded `companies`)
- [docs/06-security-spec.md](../docs/06-security-spec.md) (§17.2 RBAC permission matrix)

### Implementation Steps
1. Document the prompt in `prompts/db-002-seed-permissions-and-roles.md`.
2. Write `careerpilot-backend/src/main/resources/db/migration/V4__seed_permissions_and_roles.sql` using idempotent `INSERT ... ON CONFLICT DO NOTHING` / `SELECT` lookups by role/permission name.
3. Add a Flyway/repository verification test confirming `role_permissions`, `company_roles`, and `company_role_skill_requirements` are populated.

### Validation Command
```bash
cd careerpilot-backend && ./mvnw test
```

### Definition of Done
- `./mvnw test` exits with `0` (Flyway `V1`–`V4` + `ddl-auto=validate` pass on PostgreSQL 16).
- `DB-002` marked `[VERIFIED]` in [sdd/MASTER_TRACKER.md](./MASTER_TRACKER.md).
- Queue advanced to **`DB-003`**.
