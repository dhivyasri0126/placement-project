# Current Execution Queue — CareerPilot

> **Rule:** Work strictly in dependency order. Never start a downstream task while an upstream dependency or `BLK-*` is unresolved. Update this file as soon as the active task is `[VERIFIED]`.

---

## 1. Active Ordered Queue (Immediate Next Steps)

| Order | Task ID | Phase | Priority | Summary | Unblocks |
|---|---|---|---|---|---|
| **1 (NOW)** | `BASE-002` | P0 | P1 | Fix 5 `oxlint` warnings in `AuthContext.tsx` | `FE-001`, `FE-002` |
| **2** | `FOUND-001` | P1 | P0 | Global RFC 9457 `ProblemDetails` `@RestControllerAdvice` | `FOUND-002`, `AUTH-001`, `PROF-001`, `RES-001`, `AI-001` |
| **3** | `FOUND-002` | P1 | P0 | Custom `AuthenticationEntryPoint` & `AccessDeniedHandler` | `AUTH-001`, `AUTH-002` |
| **4** | `DB-002` | P2 | P0 | `V4` migration: seed `role_permissions` + sample `company_roles` & skills | `AUTH-001`, `PROF-001`, `COMP-001` |
| **5** | `DB-003` | P2 | P0 | `V5` migration: `refresh_sessions` & `password_reset_tokens` | `AUTH-002`, `AUTH-004` |
| **6** | `AUTH-001` | P3 | P0 | Lock `/register` to `STUDENT` + fix email casing bug | `STF-001`, `ADM-001` |

---

## 2. NEXT TASK TO EXECUTE: `BASE-002`

### Task
Fix the 5 `oxlint` warnings in `careerpilot-frontend/src/context/AuthContext.tsx` without changing auth behavior.

### Before Starting — Inspect
- [careerpilot-frontend/src/context/AuthContext.tsx](../careerpilot-frontend/src/context/AuthContext.tsx)
- [careerpilot-frontend/src/api/client.ts](../careerpilot-frontend/src/api/client.ts)

### Implementation Steps
1. Document the prompt in `prompts/base-006-fix-oxlint-warnings.md` per [prompts/README.md](../prompts/README.md).
2. Move `calculateRefreshDelay` and `useAuth` (or configure clean helper exports) to resolve `react(only-export-components)`.
3. Restructure `scheduleSilentRefresh` / `handleAuthSuccess` so `handleAuthSuccess` is not referenced before initialization (`react(immutability)`, `preserve-manual-memoization`, `exhaustive-deps`).
4. Verify `pnpm run lint` and `pnpm run build`.

### Validation Command
```bash
cd careerpilot-frontend && pnpm run lint && pnpm run build
```

### Definition of Done
- `pnpm run lint` exits with `0` errors and `0` warnings.
- `pnpm run build` exits with `0`.
- `BASE-002` marked `[VERIFIED]` in [sdd/MASTER_TRACKER.md](./MASTER_TRACKER.md).
- `TD-011` closed in [sdd/DECISIONS_AND_BLOCKERS.md](./DECISIONS_AND_BLOCKERS.md).
- Queue advanced to **`FOUND-001`**.
