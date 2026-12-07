# Remediate Kotlin/JS test dependency alerts

**Work card protocol: 4**

## Goal

Remove the vulnerable npm versions GitHub flags in the Kotlin/JS test toolchain where compatible fixes exist. Prioritize the high-severity serialization advisory. Preserve test execution and dashboard reporting across `command-line-tools`, `tools`, and `tools-tests`.

## Flow

Root `./gradlew check dashboardTestSummary` invokes the included builds. The Kotlin Gradle plugin generates the test package manifests and resolves Mocha through Yarn. The test runner produces results used by `dashboardTestSummaryCounts` and the root dashboard summary. Root `./gradlew refreshYarnLock` regenerates the three tracked `kotlin-js-store/yarn.lock` files, which GitHub indexes from the default branch. Lockfile resolution and test/reporting parity can be checked before merge. Alert closure requires GitHub to rescan after merge.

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

GitHub labels these dependencies runtime. The checked-in locks trace them to Mocha, including a second path to `minimatch` through `glob`. The [previous dependency review](../work_completed/dependency-update-health.md) found Mocha runs repository tests and is outside the shipped tools. Confirm that boundary in generated test and production package metadata before assessing residual exposure.

## Acceptance evidence

- Inspect regenerated locks and dependency paths against every advisory range. A clean refresh with the same inputs preserves the patched versions, and both clean and incremental manifest generation apply any retained resolution.
- Run `./gradlew check -q --console=plain` and the CI `check dashboardTestSummary` path. Compare the same revision before and after the dependency change. Each included build runs the expected Kotlin/JS suites, and dashboard counts agree with the underlying test results. Verify the actual Gradle-managed Node version against package engine requirements. These checks cover repository usage of the test runner.
- After merge, a maintainer with alert access checks the default-branch rescan using `gh api --paginate 'repos/robertfmurdock/ze-great-tools/dependabot/alerts?state=open&per_page=100'`. Record which baseline IDs GitHub closed. For each residual alert, record the blocking dependency range or compatibility failure, current exposure, and upstream change that triggers another attempt. Keep residual alerts visible.

## Plan

1. The build-tooling contributor starts with `command-line-tools` and captures the test/reporting baseline. Check for a compatible Kotlin Gradle plugin release that selects patched Mocha dependencies. The current pins select Mocha 11.7.6 in `tools` and 11.8.0 in the other builds. A lock refresh alone cannot cross their declared ranges. Account for the Gradle-embedded Kotlin constraint in `tools` when choosing an upgrade.
2. Patch serialization and diff first. Registry metadata for Mocha 12.0.3 lists `serialize-javascript ^7.1.1` and `diff ^9.0.0`. Test the compatible upstream upgrade first, or a narrowly scoped test-toolchain override if the Kotlin plugin still pins Mocha 11. Refresh the locks and verify serialization resolves to at least 7.1.3 and diff falls outside the advisory range. If Mocha 12 breaks Kotlin test execution or reporting, test whether a targeted serialization override can safely close the high alerts on Mocha 11. Apply each passing change in all compatible builds, with their regenerated locks in the same slice.
3. Address matching dependencies separately. Mocha 12.0.3 still requests `glob ^13.0.0` and `minimatch ^10.2.2`, so expect at least the newer glob advisory and both minimatch advisories to persist on that path. Prefer a parent release that accepts `glob` 14.0.6+ and `minimatch` 11.0.8+. If unavailable, evaluate scoped resolutions as a test-toolchain change, covering both Mocha's direct minimatch path and the path through glob. Keep whichever fixes pass the compatibility checks. Document upstream triggers for the rest.
4. If a resolution survives validation, make it an input of generated root package metadata so incremental builds pick up changes and removals. Record the upstream pin or range change that will let the contributor remove it. Verify CI and record the maintainer's post-merge alert check.

## Execution Log

- 2026-12-07 — Reviewed the live alert inventory, the three locks, registry metadata, the previous dependency review, and Coupling's CPL-83. This repo already uses the daily refresh pattern from CPL-83. Coupling's scoped resolution and generated-manifest invalidation are relevant if a resolution is needed here. Coupling also found that Mocha 12 leaves matching-library alerts, which supports landing the serialization and diff fixes independently.
