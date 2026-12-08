# ExecPlan Template — CareerPilot

Use this template for any task in [sdd/MASTER_TRACKER.md](../sdd/MASTER_TRACKER.md) that spans multiple modules, introduces a Flyway migration, or modifies security/AI contracts.

---

## 1. Task Metadata
- **Task ID:** `<e.g., FOUND-001>`
- **Phase:** `<e.g., Phase 1 — Backend Foundation>`
- **Priority:** `<P0 | P1 | P2 | P3>`
- **Related Requirements:** `<e.g., FR-ERROR-001, NFR-SEC-005>`
- **Related Decisions / Blockers:** `<e.g., DEC-001, BLK-004>`

## 2. Authoritative Context Read
- [ ] `AGENTS.md`
- [ ] Relevant `docs/` sections: `<list exact docs>`
- [ ] `docs/13-technology-standards.md`
- [ ] Existing implementation & tests: `<list exact file paths>`

## 3. Scope & Non-Goals
- **In Scope:** `<concrete deliverables>`
- **Out of Scope:** `<what will NOT be touched>`

## 4. Step-by-Step Implementation Plan
1. `<Step 1 — exact files & changes>`
2. `<Step 2 — exact files & changes>`
3. `<Step 3 — tests to add/update>`
4. `<Step 4 — docs/ & sdd/ updates>`

## 5. Acceptance Criteria & Validation Commands
- **Acceptance Criteria:** `<copy from sdd/MASTER_TRACKER.md>`
- **Validation Commands:**
  - Backend: `cd careerpilot-backend && ./mvnw test`
  - Frontend: `cd careerpilot-frontend && pnpm run lint && pnpm run build`
  - Additional: `<e.g., curl / Playwright / Flyway check>`

## 6. Post-Completion Updates
- [ ] Update task status in `sdd/MASTER_TRACKER.md`
- [ ] Advance `sdd/EXECUTION_QUEUE.md` to the next unblocked task
- [ ] Clear resolved items in `sdd/DECISIONS_AND_BLOCKERS.md`
- [ ] Update `docs/` if any API, schema, or behavior changed
- [ ] Commit using conventional commits
