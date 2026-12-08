# Prompt: AI-RES-001 & AI-RES-002 — Resume AI Analysis Backend & Frontend Integration

**Task IDs:** `AI-RES-001`, `AI-RES-002`  
**Phase:** Phase 8 — Resume AI Analysis  
**Date:** 2026-12-08

## Prompt
1. (`AI-RES-001`) Add Flyway `V6__resume_analysis_provenance.sql`, `ResumeAnalysisRepository`, `ResumeAnalysisDto`, `POST /api/v1/resumes/{id}/analyze`, and `GET /api/v1/resumes/{id}/analysis` using `AiApplicationService`.
2. (`AI-RES-002`) Update `ResumeAnalysisPage.tsx` to load real analysis data from the backend, trigger analysis on demand, and replace all hardcoded mock scores, skills, projects, and suggestions with `Not available yet` / real state UI.

## Acceptance Criteria
- Only the owning `STUDENT` can trigger or retrieve resume analysis.
- AI provenance (`modelProvider`, `modelName`, `promptVersion`) and structured results are persisted.
- `ResumeAnalysisPage.tsx` contains zero hardcoded mock analysis data and handles loading, empty, failed, and analyzing states.
