# TOOL-92 — Check local Markdown links in `check`

**Work card protocol: 5**

## Goal

Make `./gradlew check` fail on missing local link and image targets and on broken same-file and cross-file heading anchors in tracked Markdown, offline. External URL health stays out of scope. Today [DOCUMENTATION.md](../context/DOCUMENTATION.md#link-verification-protocol) requires manual link verification for user-facing docs only, and cards break links when they move between `agents.d/work/` and `agents.d/work_completed/`.

Coupling has delivered this as a precedent: [CPL-98](https://github.com/robertfmurdock/Coupling/blob/master/agents.d/work_completed/CPL-98-CHECK_MARKDOWN_LINKS.md) started with a pinned Lychee binary, and [CPL-102](https://github.com/robertfmurdock/Coupling/blob/master/agents.d/work_completed/CPL-102-REMARK_MARKDOWN_LINKS.md) replaced it with `remark-cli` and `remark-validate-links`. The reason for the switch was that Lychee ships only as GitHub release archives, so its version and checksums needed manual updates. npm packages follow the existing dependency update tooling.

## Flow

1. A developer or CI runs `./gradlew check`, or runs `checkMarkdownLinks` alone for focused feedback.
2. The task lists tracked Markdown with `git ls-files`, then runs the checker against the repository root with warnings treated as failures.
3. The checker resolves relative targets and anchors and reports each broken link with its source location. A nonzero exit fails the task.

## Open decisions

1. **Scope.** Should agent-facing Markdown be checked? [DOCUMENTATION.md](../context/DOCUMENTATION.md#agent-facing-documentation) currently exempts it because links "may reference future work". Coupling checks all tracked Markdown, including cards. Recommendation: check everything, and in guidance replace links to future work with plain text until the target exists. Changing this means updating DOCUMENTATION.md in the same slice.
2. **Owner and dependency path.** The root build has no Kotlin/JS project. `tools`, `command-line-tools`, and `tools-tests` each have their own `kotlin-js-store`. Choose where the checker's npm dependencies live so `versionCatalogUpdate` or the existing npm update path keeps them current, and so `check` still reaches the task. The candidates are a new small Kotlin/JS project in one of those builds, or the remark approach adapted to that build.
3. **Exclusions.** Find and record any intentional non-file targets, such as rendered routes or test fixtures. Each exclusion needs a reason.

## Constraints and acceptance evidence

- A baseline scan lists the current failures, and the final scan passes after they are repaired. Repair archived card links without changing what the cards say happened. Use historical revisions where a target was removed.
- With temporary edits to a tracked file, show that a missing relative target, a missing same-file anchor, and a missing cross-file anchor each fail `checkMarkdownLinks` with a usable diagnostic.
- Show that `check` includes the task, both in the root task graph and in the `main.yml` invocation, and that the checker needs no separate local install.
- Follow [tooling lifetime](../context/TOOLING_LIFETIME.md). This task's recurring users are every `check` run.

## Plan

1. Settle the open decisions with the maintainer.
2. Add the task and its dependencies, repair the baseline, wire it into `check`, and update the [Gradle playbook](../context/GRADLE_PLAYBOOK.md) and [DOCUMENTATION.md](../context/DOCUMENTATION.md).
