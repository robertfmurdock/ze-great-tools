# TOOL-136 — Pause Maven publishing until the January quota reset

**Work card protocol: 5**

## Goal

Keep development and independent releases running while Central blocks com.zegreatrob. Resume ordinary Maven publishing on the first eligible release from 2027-01-01 UTC.

## Flow

1. The [workflow](../../.github/workflows/main.yml) runs Build with the usual checks and invokes Gradle release with the calculated version.
2. The [root release](../../build.gradle.kts) omits the Tools release and Sonatype staging while paused. This also withholds Tools Plugin Portal versions that may need matching libraries. CLI publication, GitHub downloads and the standalone Dashboard plugin retain their existing conditions.
3. Once the UTC cutoff passes, the same command selects the original tasks. The pause applies to normal root releases, with no replay of skipped versions.

## Constraints and acceptance evidence

- Compare stable and snapshot release dry runs before, during and at expiry. Check task selection for Central, Portal, npm, GitHub and ordinary verification. Dry runs cannot prove remote quota availability.
- Run the existing root check. Keep genuine failures visible.

## Outcome and verification

The root release replaces the expired November snapshot exception. MavenPublishingPaused supplies a configuration-cache input that changes at midnight UTC. A direct date check could leave a cached graph paused. The root owns the two edges to the Tools release and staging tasks. No workflow step or published plugin changed.

Compared `./gradlew release --dry-run --no-configuration-cache` with `-Pversion=5.11.2` and `-Pversion=5.11.2-SNAPSHOT` against the original graphs. Both retained check and CLI publishing tasks with zero Sonatype tasks during the pause. Stable retained asset validation, GitHub release tasks and Dashboard publication. Substituting January 1 for the UTC clock restored the complete stable task list and all 50 snapshot uploads. Restored the real clock before validation. The review found no additional Central path in the root release.

## Execution log

- 2026-12-19 — [TOOL-134](../work/TOOL-134-linux-native-clis.md) recorded Central blocking 5.11.1. Both baseline release graphs select 50 Sonatype uploads. Used real Gradle dry runs for this temporary task selection change. A permanent fixture would duplicate the composite build to test a short-lived calendar rule.
