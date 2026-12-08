# Spec-Driven Development (SDD) Workflow — CareerPilot

This document defines how CareerPilot is managed using **Spec-Driven Development (SDD)**. It connects the authoritative specifications in [docs/](../docs/), the living execution trackers in [sdd/](.), the ExecPlan template in [.agent/PLANS.md](../.agent/PLANS.md), and the prompt log in [prompts/](../prompts/).

---

## 1. Source of Truth Hierarchy

1. [AGENTS.md](../AGENTS.md) — Universal agent governance and operating rules.
2. [docs/01-product-spec.md](../docs/01-product-spec.md) through [docs/13-technology-standards.md](../docs/13-technology-standards.md) — Authoritative system specifications.
3. Existing source code, Flyway migrations (`V1`–`V3`), and passing tests.
4. [sdd/MASTER_TRACKER.md](./MASTER_TRACKER.md), [sdd/EXECUTION_QUEUE.md](./EXECUTION_QUEUE.md), and [sdd/DECISIONS_AND_BLOCKERS.md](./DECISIONS_AND_BLOCKERS.md) — Living execution truth.

> **Rule:** Never duplicate full specifications inside `sdd/`. Link directly to `docs/` and update `docs/` whenever a conflict is resolved or a contract changes.

---

## 2. Linear SDD Execution Loop

Every task in [sdd/MASTER_TRACKER.md](./MASTER_TRACKER.md) MUST follow this loop:

```text
1. SELECT NEXT TASK     → Pick the top unblocked item in sdd/EXECUTION_QUEUE.md
2. INSPECT & VERIFY     → Read relevant docs/, existing code, and tests
3. RESOLVE DECISIONS    → If a DEC-* applies, choose Option A or B (Recommended)
4. DOCUMENT PROMPT/PLAN → Record prompt in prompts/ (and .agent/PLANS.md for large tasks)
5. IMPLEMENT            → Smallest correct change; follow docs/13-technology-standards.md
6. VALIDATE             → Run backend (./mvnw test), frontend (pnpm run lint && build), & new tests
7. UPDATE TRACKER       → Update task status, phase status, and blockers in sdd/
8. COMMIT               → Commit with conventional commit message (e.g., feat(...): ...)
```

---

## 3. Task & Phase Status Taxonomy

### Task Statuses
- `[NOT_STARTED]` — No meaningful implementation exists.
- `[PARTIAL]` — Some implementation exists, but acceptance criteria are incomplete.
- `[IMPLEMENTED]` — Code is written, but automated tests/validation are incomplete.
- `[TESTED]` — Implementation has passing automated tests.
- `[VERIFIED]` — Implementation, tests, security, UX, and acceptance criteria are all validated.
- `[BLOCKED]` — Cannot proceed until a `BLK-*` or `DEC-*` is resolved.
- `[NEEDS_VERIFICATION]` — Exists in repo, requires runtime verification against target environment.

### Phase Statuses
- `[PHASE_NOT_STARTED]`
- `[PHASE_IN_PROGRESS]`
- `[PHASE_BLOCKED]`
- `[PHASE_COMPLETE]` — Only when implementation, tests, security, API/UI integration, and docs are complete with zero P0/P1 blockers.

---

## 4. Directory Map

| Artifact | Purpose |
|---|---|
| [sdd/MASTER_TRACKER.md](./MASTER_TRACKER.md) | Phase plan, 38-task progress tracker, requirement traceability, release checklist |
| [sdd/EXECUTION_QUEUE.md](./EXECUTION_QUEUE.md) | Ordered execution queue and detailed runbook for the single next task |
| [sdd/DECISIONS_AND_BLOCKERS.md](./DECISIONS_AND_BLOCKERS.md) | Active blockers (`BLK-*`), open decisions (`DEC-*`), doc conflicts (`CONF-*`), tech debt (`TD-*`) |
| [.agent/PLANS.md](../.agent/PLANS.md) | ExecPlan template for multi-file or cross-module tasks |
| [prompts/README.md](../prompts/README.md) | Prompt documentation rules and history |
