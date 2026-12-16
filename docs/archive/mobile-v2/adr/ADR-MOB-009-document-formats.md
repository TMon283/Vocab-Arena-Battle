# ADR-MOB-009: Supported teacher document formats

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

MVP accepts text-based PDF, DOCX, XLSX and CSV. PPTX is disabled (rejected with a clear message). No OCR; image-only/scanned PDFs are rejected as low-confidence extraction.

## Consequences

PPTX/OCR can be enabled later through a new ADR plus extraction test suite.

## Related QA cases

IMPORT-005, IMPORT-006
