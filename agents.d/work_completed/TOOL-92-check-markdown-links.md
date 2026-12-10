# TOOL-92 — Check local Markdown links in `check`

**Work card protocol: 5**

## Goal

Make `./gradlew check` fail on missing local link and image targets and on broken same-file and cross-file heading anchors in tracked Markdown, offline. External URL health stays out of scope. Today [DOCUMENTATION.md](../context/DOCUMENTATION.md#link-verification-protocol) requires manual link verification for user-facing docs only, and cards break links when they move between `agents.d/work/` and `agents.d/work_completed/`.

Coupling has delivered this as a precedent: [CPL-98](https://github.com/robertfmurdock/Coupling/blob/master/agents.d/work_completed/CPL-98-CHECK_MARKDOWN_LINKS.md) started with a pinned Lychee binary, and [CPL-102](https://github.com/robertfmurdock/Coupling/blob/master/agents.d/work_completed/CPL-102-REMARK_MARKDOWN_LINKS.md) replaced it with `remark-cli` and `remark-validate-links`. The reason for the switch was that Lychee ships only as GitHub release archives, so its version and checksums needed manual updates. npm packages follow the existing dependency update tooling.

## Flow

1. A developer or CI ([`main.yml`](../../.github/workflows/main.yml) runs `./gradlew check`) reaches the root `checkMarkdownLinks` task, or runs it alone for focused feedback.
2. The task lists tracked Markdown with `git ls-files -z -- '*.md'` and passes the paths to `MarkdownLinkChecker`.
3. The checker parses each file with commonmark-java, resolves every non-external link and image destination (relative to the file, or to the repository root for a leading `/`), and checks fragments on Markdown targets against GitHub heading slugs.
4. The task logs each broken link as `path:line: problem `target`` and fails.

## Decisions

1. **Scope** — all tracked Markdown, including `agents.d/` and archived cards. DOCUMENTATION.md drops the agent-facing exemption; future work is named in plain text until its target exists.
2. **Owner and dependency path** — a JVM checker, not Node. This repository has no npm update tool comparable to Coupling's `ncuUpgrade`: direct npm dependencies are hand-pinned and Dependabot npm updates are disabled, so remark would need manual major bumps. commonmark-java lives in the `tools-verification` catalog, which root `versionCatalogUpdate` reaches. The tradeoff is owning link resolution and GitHub slug rules.
3. **Exclusions** — none in the checker. TOOL-90's unfenced rendered sample, whose root-relative links and TOOL-99 fixture never resolved from the card's directory, was replaced by a note; its fenced literal output stays.

## Constraints and acceptance evidence

- A baseline scan lists the current failures, and the final scan passes after they are repaired. Repair archived card links without changing what the cards say happened.
- With temporary edits to a tracked file, show that a missing relative target, a missing same-file anchor, and a missing cross-file anchor each fail `checkMarkdownLinks` with a usable diagnostic.
- Show that `check` includes the task, both in the root task graph and in the `main.yml` invocation, and that the checker needs no separate local install.
- Follow [tooling lifetime](../context/TOOLING_LIFETIME.md). This task's recurring users are every `check` run.

## Outcome

Root `check` gates on local Markdown links and heading anchors through `checkMarkdownLinks`. See [Markdown link verification](../context/GRADLE_PLAYBOOK.md#markdown-link-verification).

## Execution log

- **Scratch remark trial (outside the repository).** `remark-validate-links` 13.1.0 with Coupling's settings reported 19 warnings in 5 files: 11 HTML `<a id>` footnote anchors in `docs/why-tagger.md`, 4 links stale after card moves or with a `:27` line suffix (TOOL-72, TOOL-88, TOOL-89), and 4 in TOOL-90's rendered sample. The maintainer then chose the JVM path (Decision 2).
- **Checker parity.** The first root run of the JVM checker reported the same 19 failures. Repairs: footnotes point at heading slugs and the referenced HTML anchors are removed (the unreferenced `support-author` anchor stays for possible external links); TOOL-88 and TOOL-89 point at the cards' current directories; TOOL-72's `:27` became `#L27` (line 27 is still the cited test); TOOL-90 per Decision 3. The final scan passes.
- **Failure probes.** Appending each of `[probe](docs/nope.md)`, `[probe](#no-such-heading)`, `[probe](docs/why-tagger.md#no-such-heading)` and `![probe](docs/nope.png)` to `README.md` failed `checkMarkdownLinks` with `README.md:84: missing file|missing heading `<target>`` and `Found 1 broken Markdown links.`; README was restored after each.
- **Task graph.** `./gradlew check --dry-run` lists `:checkMarkdownLinks` and the `:tools-verification:markdown-links` lint and test tasks. `main.yml` runs `./gradlew check`. The checker is a JVM dependency resolved by Gradle, so no local install is needed. `versionCatalogUpdate --dry-run` includes `:tools-verification:versionCatalogUpdate`.
- **Tooling lifetime.** Recurring user: every `check`. Gap: no existing task checked links. Owner: `tools-verification`, which already hosts the root lint convention plugin. Contract: the task and failure format above.
- **Known gaps.** Fragments are matched exactly against generated slugs; HTML `id`/`name` anchors and external URLs are not checked. A target that exists locally but is untracked, or that resolves outside the repository, passes locally; CI's checkout lacks it, so CI still fails.

## Closeout review

Stages: trigger → build task → verification → gate result.

- **Trigger.** Root [`build.gradle.kts`](../../build.gradle.kts) applies `com.zegreatrob.tools.plugins.markdown-links`; [`markdown-links.gradle.kts`](../../tools-verification/markdown-links/src/main/kotlin/com/zegreatrob/tools/plugins/markdown-links.gradle.kts) registers `checkMarkdownLinks` on the applying project's directory and makes `check` depend on it. [`tools-verification/build.gradle.kts`](../../tools-verification/build.gradle.kts) wires the new project's `check`, `assemble`, `clean`, and `formatKotlin` into the build-level tasks that root aggregates reach.
- **Build task.** [`CheckMarkdownLinks`](../../tools-verification/markdown-links/src/main/kotlin/com/zegreatrob/tools/plugins/markdownlinks/CheckMarkdownLinks.kt) lists tracked Markdown through Git, runs the checker, logs diagnostics, and fails. It declares no inputs or outputs and disables caching, since results depend on the working tree; it runs on every `check` in about a second.
- **Verification.** [`MarkdownLinkChecker`](../../tools-verification/markdown-links/src/main/kotlin/com/zegreatrob/tools/plugins/markdownlinks/MarkdownLinkChecker.kt) skips destinations with a URL scheme or `//`, percent-decodes paths (keeping `+`), resolves file and root-relative targets, and caches each target's heading slugs, with `-1`, `-2` suffixes for duplicate headings.
- **Test walkthrough.** Outermost, [`MarkdownLinksPluginTest.checkFailsOnBrokenLinksInTrackedMarkdownOnly`](../../tools-verification/markdown-links/src/test/kotlin/com/zegreatrob/tools/plugins/markdownlinks/MarkdownLinksPluginTest.kt) runs `check` in a fixture Git repository and asserts that the only diagnostic is the tracked file's, so wiring, Git listing, and the failure format are covered together. Inward, [`MarkdownLinkCheckerTest`](../../tools-verification/markdown-links/src/test/kotlin/com/zegreatrob/tools/plugins/markdownlinks/MarkdownLinkCheckerTest.kt) covers a missing relative file with its line; a resolvable set (relative, directory, root-relative, percent-encoded, image, non-Markdown line anchor, external) reported apart from one broken control; a missing same-file anchor beside a valid one; and cross-file anchors against GitHub slugs (code spans, punctuation, duplicate headings). Mutations that dropped duplicate suffixes, code-span text, or the non-Markdown anchor skip each failed a test.
- **Whole-change pass.** Testmints review strengthened the resolvable-targets scenario with a broken control and the non-Markdown anchor case. Code style review moved the checker from top-level functions with visitor accumulators to a class over a node-descendant sequence, and kotlinter's generated-source exclusion was copied from the `lint` project. No tooling was removed, so there is no last-use record.
