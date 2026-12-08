# Prompt: FE-001 — Add Unauthorized Page & Role-Aware Route Guards

**Task ID:** `FE-001`  
**Phase:** Phase 4 — Frontend Foundation & UX Shell  
**Date:** 2026-12-08

## Prompt
Create `UnauthorizedPage.tsx`, register `/unauthorized` in `App.tsx`, enforce `allowedRoles={['STUDENT']}` on student routes via `ProtectedRoute`, and make `Navbar.tsx` role-aware.

## Acceptance Criteria
- Unauthorized roles navigating to student routes redirect to `/unauthorized` instead of `404`.
- `pnpm run lint` and `pnpm run build` pass with 0 errors and 0 warnings.
