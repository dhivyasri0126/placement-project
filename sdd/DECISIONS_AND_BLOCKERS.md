# Decisions, Blockers, Conflicts & Technical Debt — CareerPilot

Living register for all items that affect SDD execution. Update immediately when resolved.

---

## 1. Blocker Queue (`BLK-*`)

| Blocker ID | Category | Description | Why Blocked | Affected Tasks | Owner / Resolution | Impact if Unresolved |
|---|---|---|---|---|---|---|
| **BLK-001** | Technical / Test Env | `CareerpilotBackendApplicationTests.contextLoads` fails on `./mvnw test` | `src/test/resources/application.properties` is 0 bytes; falls back to Postgres/H2 mismatch | `BASE-001` → all backend phases | Engineer: configure test DB (`BASE-001`) | Maven test build always fails |
| **BLK-002** | Security Bug | `AuthController.register` allows caller to pass any `role` (`STAFF`, `SUPER_ADMIN`) | Public registration privilege escalation risk | `AUTH-001`, `STF-001`, `ADM-001` | Engineer: force `STUDENT` on public `/register` | Any user can self-register as `SUPER_ADMIN` |
| **BLK-003** | Architectural / Config | Primary/fallback AI provider & API key not selected/configured | `08-ai-spec.md` vs `MASTER_PROMPT.md` (`OpenAI/Gemini` vs `OpenRouter/Groq`) | `AI-001`, `AI-RES-001`, `GAP-001`, `LRN-001`, `INT-001` | User/Lead: resolve `DEC-002` + set key in `.env` | AI features cannot run live |
| **BLK-004** | Technical / Contract | Global `@RestControllerAdvice` (`ProblemDetails`) missing | Controllers throw raw `IllegalArgumentException` / `SecurityException` → 500 | `FOUND-001`, all API tasks | Engineer: implement `GlobalExceptionHandler` | Frontend receives 500s instead of 400/403/404 |

---

## 2. Decision Queue (`DEC-*`)

| Decision ID | Decision | Documented Options | Current / Recommended Direction | Impact | Required Before |
|---|---|---|---|---|---|
| **DEC-001** | API Path Baseline | A: Legacy `/api/auth/*` (`04-api-spec.yaml`) vs B: `/api/v1/auth/*` (current code) | **Option B:** `/api/v1/auth/*` (already in BE & FE) | Keeps BE/FE working; updates `04-api-spec.yaml` | `AUTH-005` |
| **DEC-002** | AI Provider & Models | OpenRouter vs Groq (plus OpenAI/Gemini in older docs) | `AiProvider` interface with **OpenRouter** (primary) + **Groq** (fallback) | Determines adapter config & `.env` keys | `AI-001` |
| **DEC-003** | Email / Notification Provider | SMTP / SendGrid / SES / Resend (open in `09-integrations-spec.md`) | `NotificationPort` + log/SMTP adapter | Needed for Forgot/Reset Password & alerts | `AUTH-004`, `EXT-002` |
| **DEC-004** | Cookie Refresh CSRF Strategy | Origin/Referer allowlist + `SameSite` vs Double-Submit CSRF token | **Origin allowlist + `SameSite`** on `/api/v1/auth/{refresh,logout}` | Prevents CSRF without breaking Bearer APIs | `AUTH-003` |
| **DEC-005** | Frontend Route Prefixing | Flat (`/dashboard`, `/profile`) vs `/student/*` + `/staff/*` + `/admin/*` | Keep flat student routes + `/staff/*` & `/admin/*` | Minimal churn on existing pages | `FE-001` |
| **DEC-006** | Learning Resource Sourcing | Curated DB catalog only vs External APIs (YouTube/NPTEL/Coursera) | **Curated DB catalog** (`learning_resources`) behind `LearningResourcePort` first | Avoids unapproved/broken external APIs | `LRN-001` |
| **DEC-007** | Scoring & Readiness Formulas | Weighted composite vs simple average (open in `02-requirements.md`, `08-ai-spec.md`) | Document explicit deterministic formula before implementing | Ensures `Progress` & `Interview` scores are non-arbitrary | `INT-001`, `PROG-001` |
| **DEC-008** | Staff Visibility Scope | All students in institution vs department/batch-scoped | Explicit authorization rule per `01-product-spec.md` §5.2 | Prevents over-broad `STAFF` data access | `STF-001` |
| **DEC-009** | Prod Object Storage Vendor | AWS S3 vs Cloudflare R2 vs MinIO | `ObjectStoragePort` (local in dev, S3-compatible in prod) | Needed for multi-instance/container deployment | `EXT-001` |
| **DEC-010** | Rate Limit Thresholds | Requests/min per endpoint (open in `06-security-spec.md`) | Externalized properties in `application.properties` | Prevents AI cost/auth abuse | `SEC-001` |
| **DEC-011** | E2E & A11y Tooling | Playwright vs Cypress; axe-core | **Playwright + `@axe-core/playwright`** | Automates 3-role E2E & WCAG 2.2 AA checks | `QA-002` |
| **DEC-012** | CI/CD & Hosting Platform | GitHub Actions + Docker Compose / PaaS (open in `11-deployment-operations.md`) | **GitHub Actions + Dockerized monolith** + managed Postgres | Required for automated verification & prod | `OPS-001` |

---

## 3. Documentation Conflicts (`CONF-*`)

| Conflict ID | Conflicting Artifacts | Conflicting Statements | Likely Intended Direction | Resolution Task |
|---|---|---|---|---|
| **CONF-01** | [04-api-spec.yaml](../docs/04-api-spec.yaml) vs [AuthController.java](../careerpilot-backend/src/main/java/com/careerpilot/auth/controller/AuthController.java) | Spec defines `/api/auth/*` (`200 text/plain` register); code & FE use `/api/v1/auth/*` + `HttpOnly` refresh cookie. | Keep `/api/v1/auth/*` and update `04-api-spec.yaml`. | `AUTH-005` |
| **CONF-02** | [08-ai-spec.md](../docs/08-ai-spec.md) & [09-integrations-spec.md](../docs/09-integrations-spec.md) vs [MASTER_PROMPT.md](../MASTER_PROMPT.md) & [13-technology-standards.md](../docs/13-technology-standards.md) | Older docs cite `OpenAI` / `Gemini`; `MASTER_PROMPT.md` & `13-technology-standards.md` specify `OpenRouter` / `Groq`. | Provider-agnostic `AiProvider` with `OpenRouter` & `Groq` adapters. | `AI-001` |
| **CONF-03** | [06-security-spec.md](../docs/06-security-spec.md) (§13) vs [SecurityConfig.java](../careerpilot-backend/src/main/java/com/careerpilot/auth/config/SecurityConfig.java) | Spec requires CSRF protection for cookie auth; code disables CSRF globally. | Add Origin/SameSite/CSRF validation on `/api/v1/auth/{refresh,logout}`. | `AUTH-003` |
| **CONF-04** | [05-data-model.md](../docs/05-data-model.md) & [09-integrations-spec.md](../docs/09-integrations-spec.md) vs [FileStorageService.java](../careerpilot-backend/src/main/java/com/careerpilot/resume/service/FileStorageService.java) | Specs require external Object Storage; code writes to `./uploads/resumes`. | `ObjectStoragePort` interface (local dev adapter + S3/R2 prod adapter). | `RES-001`, `EXT-001` |
| **CONF-05** | [05-data-model.md](../docs/05-data-model.md) vs `V1`–`V3` Flyway SQL | Spec names `student_profiles`, `audit_events`, `user_permission_grants` (also `user_direct_grants`); `V1`–`V3` use `students`, `audit_logs`. | Preserve `V1`–`V3` names and evolve via `V4+` migrations; reconcile `05-data-model.md`. | `DB-002`, `DB-003` |
| **CONF-06** | [07-ux-design-spec.md](../docs/07-ux-design-spec.md) (§4) vs [App.tsx](../careerpilot-frontend/src/App.tsx) | Spec uses `/student/*`, `/staff/*`, `/admin/*`; `App.tsx` uses flat `/dashboard`, `/profile`, `/resume-analysis`. | Keep flat student routes + add `/staff/*` & `/admin/*`. | `FE-001` |
| **CONF-07** | [12-implementation-plan.md](../docs/12-implementation-plan.md) vs [MASTER_PROMPT.md](../MASTER_PROMPT.md) | `12-implementation-plan.md` orders `Auth → DB`; `MASTER_PROMPT.md` orders `Backend → DB → Auth`. | Follow repo-validated linear dependency order in [sdd/MASTER_TRACKER.md](./MASTER_TRACKER.md). | Adopted |

---

## 4. Technical Debt Register (`TD-*`)

| ID | Priority | Item | Location | Fix Task |
|---|---|---|---|---|
| `TD-001` | P0 | Empty test `application.properties` breaks `contextLoads` | `careerpilot-backend/src/test/resources/application.properties` | `BASE-001` |
| `TD-002` | P0 | Public `/register` allows self-assigning `STAFF`/`SUPER_ADMIN` role | `AuthService.java`, `RegisterRequest.java` | `AUTH-001` |
| `TD-003` | P0 | Hardcoded fallback `JWT_SECRET` in `application.properties` | `careerpilot-backend/src/main/resources/application.properties` | `OPS-001` |
| `TD-004` | P0 | Missing `@RestControllerAdvice` (`ProblemDetails`) handler | `com.careerpilot.shared.exception` | `FOUND-001` |
| `TD-005` | P1 | `AuthService.register` checks `existsByEmail` & authenticates with raw email while saving lowercased/trimmed email | `AuthService.java` | `AUTH-001` |
| `TD-006` | P1 | `AuthService.refreshToken` omits permissions; `JwtTokenProvider.validateToken` skips `type == "refresh"` check | `AuthService.java`, `JwtTokenProvider.java` | `AUTH-002` |
| `TD-007` | P1 | `ResumeAnalysisPage.tsx` uses hardcoded mocks, has dead loading block (L364–384), `alert()`, missing `URL.revokeObjectURL` | `careerpilot-frontend/src/pages/ResumeAnalysisPage.tsx` | `RES-002`, `AI-RES-002` |
| `TD-008` | P1 | `UpdateProfileRequest` lacks Bean Validation; `StudentService` skips company-role ownership check | `UpdateProfileRequest.java`, `StudentService.java` | `PROF-001` |
| `TD-009` | P1 | `CompanyService.getAllCompanies()` triggers N+1 queries and ignores `status="ACTIVE"` | `CompanyService.java` | `COMP-001` |
| `TD-010` | P1 | `ResumeController.downloadResume` uses UUID `objectKey` in `Content-Disposition`; `checksum` is `null` | `ResumeController.java`, `ResumeService.java` | `RES-001` |
| `TD-011` | P2 | 5 `oxlint` warnings in `AuthContext.tsx` | `careerpilot-frontend/src/context/AuthContext.tsx` | `BASE-002` |
| `TD-012` | P2 | `ProtectedRoute` redirects to `/unauthorized`, which has no route | `careerpilot-frontend/src/App.tsx` | `FE-001` |
| `TD-013` | P2 | `JwtAuthenticationFilter` queries `userRepository.findByEmail` on every request | `JwtAuthenticationFilter.java` | Post-MVP |
| `TD-014` | P2 | `companySchema` is defined but unused | `careerpilot-frontend/src/validations/company.schema.ts` | `PROF-002` |
| `TD-015` | P3 | Vite bundle (`559.85 kB`) exceeds 500 kB chunk warning | `careerpilot-frontend/src/App.tsx` | Post-MVP |
