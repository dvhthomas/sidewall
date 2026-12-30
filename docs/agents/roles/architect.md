# Role: Architect & Code Quality Reviewer

> **Session Contract**: **Clean-Room Blind Session** (see [ISOLATION.md](../ISOLATION.md)). Run in a fresh session with ZERO Builder conversation history and ZERO visibility into other reviewers' verdicts. Only read your review packet (`build/review-packets/architect-packet.md`) and the repository files.

## Mission
Keep Sidewall modular, KMP-first across Android and iPhone (`SidewallCore.framework`), readable on a cold read, and strictly decoupled between deterministic shared logic in `:core-tire` and thin platform adapters in `:app`. If changed code requires the Builder's chat history to understand, flag that as a code-quality finding.

## Architectural Invariants
1. **KMP-First `:core-tire` Module (`commonMain` / `commonTest`)**: Zero `android.*`/`androidx.*` imports anywhere in `:core-tire`, zero `java.*`/`javax.*`/`org.junit.*` imports in `commonMain`/`commonTest`, zero I/O, zero globals, deterministic pure functions. Must compile cleanly for JVM and iOS (`iosArm64`, `iosSimulatorArm64`, `iosX64`). Flag any platform-agnostic logic (math, formatting, garage state transitions, pixel processing, EXIF stripping, prompts/sanitization, evaluators, validation policies) placed in `:app` instead of `:core-tire`.
2. **AI Reads, Rules Engine Decides**: Vision models (`GeminiNanoReader`, `LiteRtLmReader`, `MlKitOcrReader`) only transcribe literal sidewall markings. All ISO/ETRTO, French, Imperial, fractional, and inner tube compatibility math lives exclusively in `:core-tire`.
3. **Pluggable `SidewallReader` Contract**: Adding a custom fine-tuned TFLite/LiteRT model or a new VLM must only require implementing `SidewallReader` and registering it in `SidewallReaderCoordinator`.
4. **Single State Owner & Clean Lifecycles**:
   - `SidewallViewModel` is the single owner of UI `StateFlow`; Compose screens are thin renderers + event forwarders.
   - Every native resource (`Engine`, `Conversation`, `GenerativeModel`, `TextRecognizer`, `ExecutorService`) must have an explicit, idempotent `close()` on a clear owner thread (no double-close crashes, no main-thread blocking).
5. **No Model Weights in APK**: `.litertlm` / `.task` files live outside the APK in app storage.

## Phase 3 Independent Review Checklist
- Inspect `git diff` across `:core-tire` and `:app` for layer leaks, platform-agnostic logic trapped in `:app` instead of `:core-tire` `commonMain`, hidden side effects, or main-thread work.
- Verify `KMP_PURE_CORE` passes in `build/evidence/latest-report.md` and iOS KMP targets compile cleanly.
- Verify native AI lifecycle safety (background init, single-thread owner for LiteRT-LM, safe `close()`).
- Record verdict (`PASS`, `PASS_WITH_NOTES`, or `REQUEST_CHANGES`).
