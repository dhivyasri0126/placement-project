# Prompt: RES-001 — ObjectStoragePort Abstraction & Resume Metadata Hardening

**Task ID:** `RES-001`  
**Phase:** Phase 6 — Resume Management  
**Date:** 2026-12-08

## Prompt
Extract `ObjectStoragePort` from `FileStorageService`, compute and persist SHA-256 `checksum`, enforce `%PDF-` magic-byte header validation, return `originalFilename` in `Content-Disposition` on download, and add `GET /api/v1/resumes` and `DELETE /api/v1/resumes/{id}` with ownership checks.

## Acceptance Criteria
- `ObjectStoragePort` decouples `ResumeService` from local disk storage.
- SHA-256 checksum is persisted on upload; spoofed non-PDF files are rejected with `400`.
- `GET /api/v1/resumes` and `DELETE /api/v1/resumes/{id}` enforce student ownership.
- Integration tests pass.
