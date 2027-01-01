# TOOL-332 — Preserve migration warnings when Gradle finalizes a default early

**Work card protocol: 8**

## Goal

Let 5.x Gradle consumers find settings affected by [the v6 cutover](../work/TOOL-156-january-major-removals.md) even when build logic finalizes them before task execution. Determine which warnings disappear, fix confirmed gaps and keep callers who choose before the first read quiet.

## Flow

1. A build leaves a changing default unspecified and calls `finalizeValue()` before requesting the affected operation. Gradle can freeze today's value before a later read asks whether the convention supplied it.
2. Trace [Tagger](../work/TOOL-326-prepare-tagger-defaults.md) calculation and tagging, [Digger](../work/TOOL-327-prepare-digger-default.md) reports, [Fingerprint](../work/TOOL-328-prepare-fingerprint-defaults.md) aggregation and project selection, and [Certifier](../work/TOOL-329-prepare-certifier-decision.md) installation from configuration through the existing warning channel.
3. Each affected operation warns through its existing channel if the changing default has been read, even before an override. Explicit choices before the first read stay quiet. A later override still controls the operation unless strict warnings stop it.

## Constraints and acceptance evidence

- Compare normal omission, early finalization, explicit old and new values and an early read followed by an override. Preserve file, extension and task precedence, absent inputs, clear operations, provider laziness and configuration cache reuse. Never change 5.x defaults or enable v6.
- Exercise the narrowest boundary that observes the warning and the intended operation. Extend existing scenarios where possible. Verify cache-on and cache-off risks where relevant. Reuse synthetic escalation tests. Record any unverified cases and measured feedback cost.
- Use supported Gradle APIs. Preserve public property types and current values. Avoid runtime tooling or publication. Follow [testing guidance](../context/TESTING.md) and [Gradle guidance](../context/GRADLE_PLAYBOOK.md).

## Execution log

- 2026-12-30 — RoB requested the investigation and implementation after the 5.x preparation review at `32ee0e49`. Explicit early finalization was an inference. The earlier Certifier cache-off issue concerned Gradle's normal task input evaluation and already has coverage.
- 2026-12-30 — The passing preparation check exercised ordinary omission. Adding only early `finalizeValue()` to the existing TestKit examples exposed five failures in 20s. Including calculation and the frozen explicit controls gave six failures in 13 examples in 20s. These probes used existing tests.
- Before the fix the plugins observed whether the convention runs during the warning decision. A frozen property returns the stored value and bypasses that convention. Gradle 9.9.4's public property API exposes the value, without a record of its source. Remembering any earlier convention read would also flag a consumer that read the default and explicitly set that same value before freezing. That could fail a deliberate 5.x choice under `warningsAsErrors`.

- 2026-12-30 — RoB chose to warn whenever the build consumed a changing default, including before an explicit override. An earlier decision might already depend on the old value. This supersedes the initial assumption that every explicit override must suppress the warning. The [upgrade guide](../../docs/drafts/upgrading-to-v6.md#set-gradle-properties-before-the-first-read) and plugin guides explain how to avoid a strict failure.

## Evidence before the fix

- [Tagger](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/TaggerExtension.kt) — freezing task provenance before calculation yielded version 1.2.1 and no warning. Freezing extension provenance and task conflict policy before tagging left only the push scope warning. Its missing value stays observable.
- [Digger](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt) — freezing `requireFreshTags` dropped the current and all reports' combined warnings from two to zero on both configuration cache store and reuse.
- [Fingerprint](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/FingerprintPlugin.kt) — freezing absent `publicationManifest` lost the aggregate warning on store and reuse. Freezing inherited `publicationProjects` with production restricted to api lost the selection warning. Selective publication uses a separate command-line property.
- [Certifier](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt) — freezing `verifyInstallation` before import lost the expected warning. Reading the default, explicitly choosing false and freezing still allowed legacy import with strict warnings.

## Test walkthrough

Gradle TestKit owns these cases because the source of a property can disappear when Gradle finalizes it. A direct value comparison in core cannot detect that. The [Action test](../../command-line-tools/tagger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/tagger/cli/TaggerActionTest.kt) checks the shared warning text while still confirming an all-tags push.

- [TagFunctionalTest](../../tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/TagFunctionalTest.kt) — `frozenProvenanceAndOverriddenConflictDefaultBothWarnAfterAnEarlyRead` freezes extension provenance and reads the task conflict policy before switching it on. The tag request must report both warnings and reject 1.2.1 on HEAD already tagged 1.2.0. `explicitTagSettingsStayQuietWhenCalculationFreezesDefaultProvenance` requires only the calculation warning and successful strict tagging. `wiringProvenanceDirectlyToTheExtensionStillWarnsWhenFrozen` checks a direct task binding in isolation.
- [FreshTagsDefaultChangeFunctionalTest](https://github.com/robertfmurdock/ze-great-tools/blob/5.31.0/tools-tests/digger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/digger/FreshTagsDefaultChangeFunctionalTest.kt) — `finalizedDefaultWarnsForTasksTheBuildRegistersItself` expects three warnings across extension calls and a custom report on cache store and reuse. `readingTheDefaultBeforePinningFalseStillWarnsOnBothReports` expects two for the built-in reports. Pinning false before reading expects zero.
- [MajorDefaultWarningsFunctionalTest](https://github.com/robertfmurdock/ze-great-tools/blob/5.31.0/tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/MajorDefaultWarningsFunctionalTest.kt) — `aggregation warns when the default manifest is finalized or read before clearing it` checks both against explicit clearing and inclusion. `restricted production warns when inherited projects are finalized or read before an override` checks the selection actually inherited, including changing the production list afterward. Explicit choices and an unrestricted read stay quiet.
- [CertifierPluginFunctionalTest](../../tools/certifier-plugin/src/functionalTest/kotlin/com/zegreatrob/certifier/functional/CertifierPluginFunctionalTest.kt) — `freezingTheDefaultFailsBeforeInstallationWithWarningsAsErrors` and `readingTheDefaultBeforePinningLegacyImportFailsBeforeInstallationWithWarningsAsErrors` require one warning, escalation and an empty store. Setting false first allows a bundle under the same strict policy.

## Outcome

Each affected property now retains the fact that Gradle resolved its changing convention. The warning decision still resolves the effective input, leaving final values, provider laziness and 5.x behavior intact apart from the intended warnings and escalation. Fingerprint records restricted selection when inherited, eliminating a second read of the production list. Shared core messages describe the default consumed without claiming it is still selected. At cutover remove the transition markers, Tagger's two temporary provenance providers (restore direct bindings), migration-only tests and warning messages per [TOOL-156](../work/TOOL-156-january-major-removals.md).

**Independent review** — /root/review332 reviewed the tests, guide and production diff in several passes (about two minutes of active review, tokens unavailable). It caught incomplete Fingerprint read coverage, missing guidance on finalization on read and a shared Tagger marker that made an explicit strict tag fail after calculation. Tracking inheritance per task fixed the mixed invocation. Review then identified bypass via direct wiring. Both cases failed before their fixes and passed afterward. The final guard marks only inheritance of an observed default. I reviewed that last guard and documented the custom binding limit after the independent review. No new runtime dependencies, tasks or publication. IDEA formatted and reported no problems in the five user documents.

**Limits** — Tagger can attribute reads made through its own two task providers. A build replacing the wiring on one task while the other inherits the same extension default can obscure which task made a direct read. A warning already resolved cannot reflect future reads. Set policies before reading and prefer the plugin's task wiring. No separate rehearsal, cross-version matrix or consumer prevalence measurement. The tests use Gradle's actual finalization and cache behavior. Eight more nested builds cover independent histories, strict side effects and file selection that a core value test cannot reproduce. In the repository run the changed Tagger cases took 0.28–0.57 s, Digger 0.39–0.53 s, both Fingerprint matrices 0.33–0.49 s and the two strict Certifier cases 0.69 s each. All 61 examples across these four suites and all 18 local Action cases passed. Markdown links passed. The only failure was two Kotlin line wraps in Tagger, corrected before rerunning.
