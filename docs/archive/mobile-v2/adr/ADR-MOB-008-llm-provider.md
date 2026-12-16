# ADR-MOB-008: LLM provider

- **Status:** Accepted
- **Date:** 2026-12-10
- **Decider:** Hoàng Thái Minh (owner)

## Decision

Server-side, provider-agnostic `LlmAdapter`; default implementation uses the Anthropic Claude API. Keys stay server-side. Provider/model/version and prompt template version are recorded per run. Output is always a draft requiring human approval.

## Consequences

Owner must provide an API key and set a monthly spend cap before M8; no learner personal data is sent to the provider.

## Related QA cases

IMPORT-015, IMPORT-023
