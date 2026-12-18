# TOOL-121 — Review and correct public API boundaries across the repository

**Work card protocol: 5**

## Goal

Make the code, documentation and compatibility work match the [supported API boundaries](../context/TOOL_DESIGN.md#supported-api-boundaries) of every tool in this repository. Keep Gradle configuration safe and straightforward for build authors. Let maintainers change shared implementation code without maintaining accidental standalone library contracts. Deliver the corrections as part of this card.

## Flow

1. A build author applies a plugin and configures its extensions, tasks and DSL. Trace what the author can use through public signatures, including inherited members, generic arguments, callbacks and return values. Follow exposed types across module boundaries.
2. A library user relies on an explicitly supported API. Identify the designation and intended use for each such API, checking format APIs in particular. Distinguish evidence of actual use from a support commitment.
3. A maintainer changes shared code. Trace internal callers and the promises made by docs, examples, tests, deprecations and compatibility overloads. Correct mismatches while preserving supported behavior and required distribution dependencies.

## Constraints and acceptance evidence

- Inventory all tools and intermediate libraries across included builds, including public Gradle plugins outside `tools/`. Record the revision reviewed, modules covered, supported entry points, evidence for each designation and any justified cross-module exposure. Check publication wiring to understand distribution. Visibility, publication and direct tests alone cannot establish support.
- Start with [Work Cards](../../tools/work-cards-plugin/README.md). Trace [ListWorkCardsTask.status](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/ListWorkCardsTask.kt) to its core enum. Separately examine [ListedWorkCard and WorkCardFilter](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt), their constructor and copy compatibility code, and the completion overload. Reconcile [TOOL-120](../work_completed/TOOL-120-sort-work-cards-by-history.md)'s specific migration commitments with the narrower supported surface. Preserve CLI flags, settings and Gradle behavior.
- Remove unnecessary compatibility code and misleading usage guidance. Narrow visibility where callers permit it. Retain shared logic, direct behavior tests and artifacts needed by adapters. Keep format APIs only as broad as their stated consumer needs justify.
- Prefer Gradle-owned types and translate at the plugin boundary where this makes configuration safer. Treat existing exposed types as public even when exposure was accidental. Preserve existing build scripts and compiled plugin consumers. Where a breaking correction is needed, deliver the compatible migration now under the [deprecation rules](../context/PLAYBOOK_CODE_STYLE.md#api-deprecation) and record when removal becomes possible. Explain exceptions and avoid wrappers that add no caller benefit.
- For each correction, link the affected declarations and show the caller impact before and after. Exercise representative consumer builds for changed plugin APIs, including existing and replacement usage. Verify supported library consumers and adapter behavior on affected targets. Use existing tests where sufficient and run `./gradlew check -q --console=plain` for behavior or build changes.
- Close with a concise account of what changed, what remains public and why. Resolve ambiguous commitments with the maintainer before withdrawing them. Record any genuinely deferred breaking removals separately. An inventory or list of recommendations alone does not complete this card.

## Plan

1. Map the repository's tools, library designations and Gradle entry points. Trace and correct Work Cards first to establish how the distinction applies to a real consumer.
2. Work through the remaining tools in independently verifiable slices. Correct each tool's code, documentation and tests together, preserving established public usage.
3. Recheck the inventory against the resulting signatures and documentation. Verify migrations, retained exceptions and repository checks.

## Execution log

- 2026-12-18 — The maintainer clarified the support boundary in the discussion following TOOL-120. Guidance landed in `853fa663`. This card applies it to existing code across the repository.
- 2026-12-18 — Reviewed TOOL-120 at `4c8f8a91`. Gradle exposes `WorkCardListStatus` through the task property, while [ListedWorkCard](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt) stays behind the report renderer. Removed its manual JVM constructor and copy overloads and replaced the completion flag with a single internal missing-date label. Direct model consumers lose those signatures. CLI and Gradle keep the same output. Retained the deprecated completion entry point for TOOL-120's explicit current-major commitment. TOOL-103's filter and the broader inventory remain open.
