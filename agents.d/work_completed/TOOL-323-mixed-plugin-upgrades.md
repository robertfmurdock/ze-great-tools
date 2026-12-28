# TOOL-323 — Verify independent upgrades of published Gradle plugins

**Work card protocol: 8**

## Goal

Let a Gradle consumer upgrade one of Tagger, Digger or Work Cards within the current major and keep using tasks from an older companion plugin. Establish which published combinations exercise the two linkage risks found during review and fix any reproducible incompatibility at its owner.

## Flow

1. Start from the published plugin IDs and versions in the release records. Choose the last published callers of the affected signatures and a newer companion that brings in the changed shared library. Record the resolved plugin and core versions. A retained plugin may have a different version from the release tag.
2. Upgrade Tagger alongside older Digger. Run `currentContributionData` against known history and check the report against the expected release and authors.
3. Upgrade Digger or Tagger alongside older Work Cards. Run `listWorkCards` with its original defaults and `showWorkCardsSkill`. Check that the complete list and skill still render. Only plugins that supply skills to the shared installer should contribute one.

## Constraints and acceptance evidence

- Compare each affected task with its pre-upgrade result. Show that the older plugin actually executed against the newer core. A successful plugin application, same-version TestKit classpath or method lookup alone leaves that question open.
- Use existing consumer builds or permanent integration coverage and actual published artifacts. Record the release record, dependency selection and observable result for each path. If publication or registry access is missing, identify the unverified path. Follow [experiment rules](../context/TESTING.md#tests-and-temporary-experiments) before any disposable consumer rehearsal.
- Keep the normal feedback loop fast. Reuse existing JVM checks for known signatures. For a newly demonstrated gap, use the smallest failing TestMints example that catches it and report its runtime. Avoid a cross-product of versions or registry downloads on every check.

## Outcome

Upgrading only Tagger from 5.27.0 to 5.30.0 preserved the older Digger and Work Cards tasks in one Gradle 9.9.4 project. Both shared cores advanced. No fix or additional routine test was needed.

**Delivery limit** — This verifies the released binaries in a local Maven repository. The [quota pause](../context/GITHUB_ACTIONS_PLAYBOOK.md#deferred-tools-delivery) deferred Central and Portal distribution. On December 28 Central reported 5.11.0 for all three implementations and Portal marker metadata reported 5.11.1. Public resolution of the newer versions remains unverified.

**Independent review** — A separate reviewer checked the consumer settings, dependency resolution, both task logs, report bytes and Git history. They confirmed both upgrade paths and flagged the distinction between release archives and registry delivery. They did not repeat downloads or review the final wording. Exact duration and token count were unavailable. The coordinating agent reran the three JVM checks. Construction took 38 ms, listing 7 ms and skill export 35 ms.

## Component map

The [5.29.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.29.0) and [5.30.0](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.30.0) release assets include `publication-versions.tsv`. Used each selected coordinate's origin to retrieve `central.zip` from 5.16.0, 5.18.0, 5.22.2, 5.25.0, 5.25.1, 5.26.0, 5.27.0, 5.28.0 and 5.30.0. Verified every archive against its GitHub SHA-256 digest and extracted its Maven tree unchanged.

Applied `com.zegreatrob.tools.digger`, `com.zegreatrob.tools.work-cards` and `com.zegreatrob.tools.tagger` by version. Only the local archive repository could supply Tools groups. The consumer had no included build, resolution override or injected plugin classpath. Used a fresh Gradle home with a read-only dependency cache, cleared credentials, blocked external connections and ran offline with a separate single-use daemon per build.

| Resolved by `buildEnvironment` | Before | After |
| --- | --- | --- |
| Digger plugin | 5.25.1 | 5.25.1 |
| Work Cards plugin | 5.28.0 | 5.28.0 |
| Tagger plugin | 5.27.0 | 5.30.0 |
| `digger-core-jvm` via Tagger core | 5.25.0 | 5.30.0 |
| `work-cards-core-jvm` shared with Tagger via `skills-gradle` after upgrade | 5.28.0 | 5.30.0 |

## Test walkthrough

- Both builds executed `currentContributionData`, `listWorkCards` and `showWorkCardsSkill`. The upgraded build also executed `installToolsSkills`. Inspected the archived plugin bytecode to confirm the old Digger constructor, list default method and nine-string skill calls.
- **Digger** — An isolated copy of Git history at 5.11.2 gave the same `build/digger/current.json` bytes both times. Verified the tag, five commits from `0487590e` through `317a81c3` and the three distinct author and co-author emails against Git since 5.11.1. The old JSON writer stayed at 5.25.0. [previousPluginCanConstructTheReportReader](../../tools-tests/digger-core-test/src/jvmTest/kotlin/com/zegreatrob/tools/digger/core/DiggerPluginCompatibilityTest.kt) exercises that eight-argument constructor in routine checks.
- **Work Cards** — Both reports listed ART-2 then ART-10 with paths and excluded archived ART-3. The skill kept all nine command examples unchanged, including the archive query without `--limit`. Only the description and one explanatory sentence changed. [previousPluginListsWithItsDefaultLinkSetting and previousPluginCanStillExportItsOwnCommands](../../tools-tests/work-cards-test/src/jvmTest/kotlin/com/zegreatrob/tools/workcards/WorkCardsPluginCompatibilityTest.kt) exercise those two entry points. The shared installer wrote only `.agents/skills/tagger/SKILL.md`.

## Execution log

- 2026-12-28 — [Digger constructor](../work_completed/TOOL-318-digger-commit-evidence.md) and [Work Cards entry points](../work_completed/TOOL-316-bounded-work-card-list.md) were restored before release. [Project skill integration](../work_completed/TOOL-312-project-skills.md) covered plugin order and local edits. Those checks left mixed versions unverified.
- 2026-12-28 — RoB approved a one-off local Gradle consumer using released plugins, without publishing, editing consumer repositories or retaining a harness. Changing Tagger alone exercised both linkage risks using the official release archives. Routine builds remain unchanged.
