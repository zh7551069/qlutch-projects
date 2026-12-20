---
title: 'Record why practice-card generation failed'
type: bugfix
ticket: ''
created: '2026-12-20'
status: built
baseline_revision: '37b260198facb654b96675b4ada9479575ecad34'
route: oneshot
route_source: auto
risk: low
review: quick
review_source: pinned
lenses_ran: [quick]
review_loop_iteration: 0
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** When Android practice-card generation fails, the job is stored as failed_retryable / INTERNAL / 生成失败, and the underlying error is discarded. API and worker logs do not say which knowledge point, which material batch, or why the model call failed. The provider layer also replaces transport errors, non-2xx responses, and unusable responses with the bare sentinels "provider call failed" and "provider response unusable".

**Approach:** On each practice-generation failure, write one server log line with the job id, pack id, knowledge point, material batch when known, and the error text. Keep the provider error's original cause in that text (status, provider error code, or a short excerpt) while the returned error still matches the existing sentinels. Do not change the client-facing failure message or job status.

**Success signal:** A failed practice-card generation writes a log line that names the job, pack, knowledge point, and the underlying reason, and the polled job still reports failed_retryable with 生成失败.

</frozen-after-approval>

## Tasks & Acceptance

**Execution:**
- [ ] `services/api/internal/knowledge/practice.go` -- log the discarded error at every failPracticeGeneration call in runPracticeGeneration and resumePracticeGeneration, including panic recovery, with job id, pack id, and node id/title/position when a node is in hand.
- [ ] `services/api/internal/knowledge/practice_generate.go` -- wrap a RunS02 or material error with the batch index and content type so the logged error says which material batch failed.
- [ ] `services/airuntime/remote.go` and `services/airuntime/parse.go` -- attach status, transport cause, provider error code, or a truncated response excerpt to errCall and errParse with wrapping so errors.Is still matches.
- [ ] unit tests -- cover that a wrapped provider error still matches the sentinel and that its text includes the cause.

**Acceptance Criteria:**
- WHEN practice-card generation fails, the system shall write a log line containing the generation job id, pack id, and the error text.
- WHEN the failure happens while generating one knowledge point, the system shall include that point's id, title, and position.
- WHEN the model call fails, the logged error text shall distinguish a request failure, a non-2xx status, and an unusable response, and include the status or provider code when one exists.
- WHEN generation fails, the job status and client message shall stay failed_retryable and 生成失败.
- The change shall not log API keys, authorization headers, or full image bytes.

## Implementation Notes

Oneshot: the change is logging plus error wrapping, estimated under 100 lines, and does not change stored status, API fields, or client behavior.

- Logged each practice-generation failure with job id, pack id, stage, and the error. Node id, title, and position are included when the failure is inside a knowledge point.
- Generation errors name the material batch index and content type. Filenames are not on the batch passed to the model.
- Provider failures keep the sentinel via wrapping, and add HTTP status, provider error code or type, transport cause, or a short model-output excerpt. Provider error messages and raw error bodies are not logged, because an existing test requires that vendor secrets and the API key stay out of the error text.
- Client job status and message are unchanged.

## Plan Change Log

## Review Triage Log

- medium, patched: a panic while generating one knowledge point logged the job and pack but not that point. The recovery now logs the current node.
- medium, patched: audio materials use parseMultimodal, which still returned bare provider sentinels. It now keeps the provider code or the parse reason, without the provider message or raw body.

## Verification

**Commands:**
- `go test ./services/api/internal/knowledge/ ./services/airuntime/` -- expected: PASS
- `go build ./services/api/... ./services/airuntime/...` -- expected: success
