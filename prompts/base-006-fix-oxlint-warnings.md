# Prompt: BASE-002 — Fix Frontend Oxlint Warnings in AuthContext

**Task ID:** `BASE-002`  
**Phase:** Phase 0 — Repository & Toolchain Baseline  
**Date:** 2026-12-08

## Prompt
Resolve the 5 `oxlint` warnings in `careerpilot-frontend/src/context/AuthContext.tsx` (`react(immutability)`, `react(only-export-components)`, `react(preserve-manual-memoization)`, `react-hooks(exhaustive-deps)`) without altering authentication or silent-refresh behavior.

## Acceptance Criteria
- `cd careerpilot-frontend && pnpm run lint` reports 0 errors and 0 warnings.
- `cd careerpilot-frontend && pnpm run build` succeeds with 0 TypeScript or Vite errors.
