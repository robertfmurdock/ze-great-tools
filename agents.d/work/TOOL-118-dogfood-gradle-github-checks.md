# TOOL-118 — Dogfood Gradle GitHub Checks in the Build workflow

**Work card protocol: 5**

## Goal

Let contributors follow this repository's Gradle verification on the commit's Checks page and see how it finished. Use the plugin from the checkout so changes get exercised before [public release](TOOL-102-publish-gradle-github-checks-plugin.md).

## Flow

1. A branch push or manual dispatch starts the [Build job](../../.github/workflows/main.yml).
2. The job has `checks: write` and passes `GRADLE_CHECKS_TOKEN` from `github.token` only to the existing `./gradlew check dashboardTestSummary` step. Actions supplies the repository and SHA defaults.
3. The [root build](../../build.gradle.kts) applies `com.zegreatrob.tools.github-checks` once from the [included tools build](../../settings.gradle.kts). The [plugin](../../tools/github-checks-plugin/README.md) opens one **Gradle** check and updates that same run with progress and the verification result.

## Constraints and acceptance evidence

- Preserve existing job permissions, verification arguments, dashboard output and release behavior. Reporting remains advisory. Other Gradle steps and local builds without the dedicated token stay silent.
- Run `./gradlew check -q --console=plain` without the token to verify local plugin resolution and normal verification. Included builds contribute completed tasks only, so their active tasks need not appear.
- A contributor with Actions and Checks access should inspect one trusted Build run and record the workflow and check links. Confirm one new **Gradle** check for that invocation on the triggering SHA, progress during a long run and a conclusion matching the Gradle step. A green job alone cannot establish that GitHub accepted the updates.

## Plan

1. Observe the next trusted Build run containing this change and record the live evidence before closeout.

## Execution log

- [TOOL-101](../work_completed/TOOL-101-gradle-github-checks-plugin.md) established GitHub reporting. The repository already includes the plugin source in its composite build, so this integration can proceed independently of publication.
- Applied the checkout plugin at the root and scoped its opt-in variable to verification. The job's existing tokens and release steps remain unchanged.
