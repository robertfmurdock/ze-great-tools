# TOOL-72 — Remediate Kotlin/JS test dependency alerts

**Work card protocol: 4**

## Goal

Remove the vulnerable npm versions GitHub flags in the Kotlin/JS test toolchain where compatible fixes exist. Prioritize the high-severity serialization advisory. Preserve test execution and dashboard reporting across `command-line-tools`, `tools`, and `tools-tests`.

## Flow

Root `./gradlew check dashboardTestSummary` invokes the included builds. The Kotlin Gradle plugin generates the test package manifests and resolves Mocha through Yarn. The shared yarn-lock convention passes Mocha-scoped resolutions into the generated root manifest and declares them as a task input. The test runner produces results used by `dashboardTestSummaryCounts` and the root dashboard summary. Root `./gradlew refreshYarnLock` regenerates the three tracked `kotlin-js-store/yarn.lock` files, which GitHub indexes from the default branch. Lockfile resolution and test/reporting parity can be checked before merge. Alert closure requires GitHub to rescan after merge.

## Alert baseline

On 2026-12-07 GitHub reported 24 open Dependabot alerts (3 high, 15 medium, 6 low). Each advisory below appears in all three tracked locks. Links in each row are ordered by `command-line-tools`, `tools`, then `tools-tests`.

| Package and locked version | Advisory and severity | First patched version | Alerts |
| --- | --- | --- | --- |
| `serialize-javascript` 6.0.2 | GHSA-5c6j-r48x-rmvq, high | 7.0.3 | [#8](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/8), [#24](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/24), [#14](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/14) |
| `serialize-javascript` 6.0.2 | CVE-2026-34043, medium | 7.0.5 | [#28](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/28), [#29](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/29), [#30](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/30) |
| `serialize-javascript` 6.0.2 | CVE-2026-115897, low | 7.1.3 | [#34](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/34), [#36](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/36), [#35](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/35) |
| `diff` 7.0.0 | CVE-2026-24001, low | 8.0.3 | [#4](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/4), [#20](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/20), [#11](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/11) |
| `glob` 10.5.0 | CVE-2026-118773, medium | 13.0.7 | [#43](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/43), [#47](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/47), [#45](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/45) |
| `glob` 10.5.0 | CVE-2026-144291, medium | 14.0.6 | [#49](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/49), [#51](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/51), [#50](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/50) |
| `minimatch` 9.0.9 | CVE-2026-118764, medium | 11.0.1 | [#38](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/38), [#42](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/42), [#40](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/40) |
| `minimatch` 9.0.9 | CVE-2026-140006, medium | 11.0.8 | [#44](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/44), [#48](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/48), [#46](https://github.com/robertfmurdock/ze-great-tools/security/dependabot/46) |

GitHub labels these dependencies runtime. The checked-in locks trace them to Mocha, including a second path to `minimatch` through `glob`. The [previous dependency review](../work_completed/TOOL-69-dependency-update-health.md) found Mocha runs repository tests and is outside the shipped tools. Confirm that boundary in generated test and production package metadata before assessing residual exposure.

## Acceptance evidence

- Inspect regenerated locks and dependency paths against every advisory range. A clean refresh with the same inputs preserves the patched versions, and both clean and incremental manifest generation apply any retained resolution.
- Run `./gradlew check -q --console=plain` and the CI `check dashboardTestSummary` path. Compare the same revision before and after the dependency change. Each included build runs the expected Kotlin/JS suites, and dashboard counts agree with the underlying test results. Verify the actual Gradle-managed Node version against package engine requirements. These checks cover repository usage of the test runner.
- After merge, a maintainer with alert access checks the default-branch rescan using `gh api --paginate 'repos/robertfmurdock/ze-great-tools/dependabot/alerts?state=open&per_page=100'`. Record which baseline IDs GitHub closed. For each residual alert, record the blocking dependency range or compatibility failure, current exposure, and upstream change that triggers another attempt. Keep residual alerts visible.

## Outcome

Commit `e2096ff6` resolves all 24 baseline alerts. The three Kotlin/JS builds retain their Mocha 11 reporting integration and the dashboard retains the baseline test counts. Remove each scoped resolution when Kotlin's selected runner tree can resolve the patched range without it.

## Execution Log

- 2026-12-07 — Reviewed the live alert inventory, the three locks, registry metadata, the previous dependency review, and Coupling's CPL-83. This repo already uses the daily refresh pattern from CPL-83. Coupling's scoped resolution and generated-manifest invalidation are relevant if a resolution is needed here. Coupling also found that Mocha 12 leaves matching-library alerts, which supports landing the serialization and diff fixes independently.
- 2026-12-07 — Latest stable Kotlin is 2.5.0, which still selects Mocha 11. The baseline Gradle check and dashboard passed with 741 tests (402 in command-line-tools). The existing Kotlin/JS test and reporting tasks will exercise the upgrade. A separate maintained test asserting the Mocha pin would duplicate lockfile verification. The current lock fails the patched-version check for serialization and diff.
- 2026-12-07 — Mocha 12.0.3 resolved serialize-javascript 7.1.5 and diff 9.0.0, but Kotlin's Mocha reporter failed at startup with `Class constructor Base cannot be invoked without 'new'`. Keep Kotlin's Mocha 11 pin until the reporter supports Mocha 12. Try scoped Yarn resolutions on that pin and use the existing Gradle test runs and generated manifests to verify compatibility.
- 2026-12-07 — A full refresh with Mocha 11 and scoped Yarn resolutions gave all three builds serialize-javascript 7.1.5, diff 8.0.4, glob 14.0.8, and minimatch 11.0.11. Both direct and glob-mediated minimatch requests now resolve to the patched 11.x line. Checked all 24 linked alert versions against the resulting locks and confirmed the generated package manifests declare Mocha in test workspaces. Remove the overrides as Kotlin adopts a compatible reporter and its selected Mocha tree resolves patched versions.
- 2026-12-07 — The full check and dashboard passed with the baseline counts of 402, 77, and 262 (741 total), including 244 Kotlin/JS tests in the generated reports. A second lock refresh reproduced all three files byte for byte. Targeted test logs showed Gradle-managed Node 24.16.0 for the embedded Kotlin line and 24.22.1 for Kotlin 2.5.0, both within the overridden packages' engine ranges. GitHub closure still requires the default-branch rescan.
- 2026-12-07 — GitHub marked all 24 baseline alert IDs fixed after indexing `e2096ff6` on `main`. The open count reached zero. The [main-branch workflow](https://github.com/robertfmurdock/ze-great-tools/actions/runs/47914080463) passed its Build and Release steps.

## Closeout review

### Component map

- The [Yarn lock convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/yarn-lock.gradle.kts) gives Kotlin's Yarn plugin the scoped resolutions and supplies the same values as input to `RootPackageJsonTask`. Yarn receives those resolutions in the generated manifest for the three included builds. Kotlin's existing Mocha 11 runner and reporter consume the resulting test installations.
- The [dashboard plugin](../../tools-plugins/dashboard-test-summary/src/main/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryPlugin.kt) collects enabled test tasks' JUnit XML and merges counts at the project and build boundaries. The [root build](../../build.gradle.kts) supplies the three build summaries to `dashboardTestSummary`.
- The convention's `refreshYarnLock` recreates the checked-in locks through Kotlin's Yarn upgrade task. GitHub indexes the resolved versions and marks alerts fixed when those versions fall outside the affected ranges.

### Test walkthrough

- The top-level `check dashboardTestSummary` exercised the Kotlin/JS test → JUnit XML → dashboard path. The 244 JS tests ran across the three included builds and their overall counts matched the 741-test baseline. The [dashboard composite tests](../../tools-plugins/dashboard-test-summary/src/test/kotlin/com/zegreatrob/tools/dashboard/DashboardTestSummaryTest.kt) assert that a shared build is counted once after configuration-cache reuse and that a failing test contributes its XML while the Gradle invocation fails.
- [`refreshYarnLockResolvesPastStaleStoredAndWorkingLocks`](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/YarnLockPluginTest.kt#L27) seeds both lock copies and checks that Gradle stores the newer in-range version. The remediation's two real refreshes separately verified the exact versions and repeatability of the three patched locks.
- The post-push Dependabot API check verified the `fixed` state for each alert ID in the baseline table. No dismissals were needed.

The final refactor review covered `d336a060..e2096ff6` and reran the full Gradle check and dashboard. It found no actionable issues. The convention retains a short comment to document the reporter incompatibility and the condition for removing the overrides.
