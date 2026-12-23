# TOOL-271 — Dogfood January defaults in the Tools repository

**Work card protocol: 7**

## Goal

Use available 5.x features in everyday contributor and release paths ahead of [TOOL-156](../work/TOOL-156-january-major-removals.md). Preserve external defaults and the existing release contract.

## Flow

Contributors run reports in this checkout. CI calculates a version, checks the build and tags the verified release. Compare those consumers with the January register and exercise compatible settings locally.

## Constraints and acceptance evidence

Verify report boundaries against origin, inspect calculation evidence and tag inputs without pushing, and check Maven inventory coverage. Run root check. Record gaps where this repository lacks a caller or local evidence cannot establish hosted behavior.

## Outcome

The [Digger instructions](../context/DIGGER_USAGE.md#dogfooding-in-ze-great-tools), [release instructions](../context/GITHUB_ACTIONS_PLAYBOOK.md#planned-tools-publication), [archive audit](../context/GRADLE_PLAYBOOK.md#audit-the-tools-maven-archive) and [signed rehearsal](../../docs/fingerprint-plugin-bom.md#rehearse-composite-recovery-with-both-registries) exercise the available defaults. No public default, release destination or approval changed.

## Component map and test walkthrough

1. Contributors — [.digger](../../.digger) supplies both Gradle and CLI. At 9f4003f1 both Gradle reports blocked credit until origin was readable and 5.23.0 restored. Current, all and JVM current then agreed on TOOL-270 alone since 6a7f76df. Work Cards already uses entered sorting. The archive listing returned TOOL-270 first.
2. Version and tag — [.tagger](../../.tagger) centralizes main, required provenance and requested scope for the [build](../../build.gradle.kts) and CLI. The [workflow](../../.github/workflows/main.yml) retains the checkout and explicitly forces the Action snapshot. In a clean local clone at 9f4003f1 with the new settings, Gradle calculated 5.23.1. JVM tag dry-run selected only refs/tags/5.23.1 at that SHA and refused 5.23.2. The dirty checkout produced a snapshot and rejected a missing record. No live push or hosted run.
3. Maven — [Tools](../../tools/build.gradle.kts) already selects all Maven projects separately from production. The root explicitly aggregates that inventory. At uniform 5.23.1 the recovery dry run verified 50 publications and 228 files including the BOM. The standalone TSV matched the composite Tools input after normalizing only tools to :tools.
4. Selective recovery — [CompositeRecoveryTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/CompositeRecoveryTest.kt), “each release resumes the fourth GitHub upload and the library successor retains both plugin versions after Action recovery”, now supplies strict inputs through its runner. It checks exact uploads, absent proof on rejected recovery, retained plugin versions via consumer output and the next snapshot. Protected delivery pushes its own tag. This exercises local substitutes for both registries and GitHub. Tools production uses its own planned publication flow. Certifier has no repository trust-store installation, and Action inheritance has no opt-in.

## Execution log

- 2026-12-22 — RoB requested a repository dogfooding pass with priority on pending defaults. The initial dirty/ahead calculation returned a snapshot. Reused real consumer commands and existing scenarios for configuration changes.
- The SSH session lacked read access. A per-command HTTPS mapping exposed [the missing tag](../digger-dogfooding.md#release-boundary-verification). Fetched only that tag. Kept the publisher setting shared.
- Strict planning and staging alone left release without the required flag and the retry clone without a tag. Kept one runner setting through recovery and updated the example. TestMints review traced the retry through actual consumers. The opt-in scenario took 47.7 and 69.8 s versus an earlier 50.8 s with concurrent Gradle work during validation. No new invocation in check.
- Defect escape — The root uses the packaged plugin and includes six additional Dashboard files. The standalone [bootstrap](../../tools-verification/fingerprint-bootstrap/build.gradle.kts) compiled only Kotlin so preparePublicationAudit failed loading its script. Added the original resources alongside Kotlin. The same audit command now produces a usable script. Gradle review found no need for another task or copied script. IDEA formatting and inspections passed on the guide.
