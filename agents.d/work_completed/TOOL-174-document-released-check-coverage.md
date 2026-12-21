# TOOL-174 — Show which released GitHub Checks plugin reports included work

**Work card protocol: 6**

## Goal

Proposed by [TOOL-161](TOOL-161-assess-github-checks.md). Let a composite build owner get live paths without a source checkout.

## Flow and component map

[Install a release](../../tools/github-checks-plugin/README.md#install-a-release) pins `com.zegreatrob.tools.github-checks` 5.9.0 once at the root. When a root task depends on included work, the existing [plugin](../../tools/github-checks-plugin/src/main/kotlin/com/zegreatrob/tools/checks/GitHubChecksPlugin.kt) follows dependencies into other task graphs and qualifies starts by build path. [What observers see](../../tools/github-checks-plugin/README.md#what-observers-see) shows how to distinguish same-named tasks and explains why a disconnected command-line selection yields only completions.

## Outcome

RoB chose 5.9.0 for the example. Owners on 5.8.0 can change just the version or keep completion-only reporting for included builds. Documentation only. No change to [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Execution log and test walkthrough

- Compared tagged GitHubChecksPlugin.kt. Both releases subscribe to task finishes. 5.8.0 instruments only the root graph's allTasks. 5.9.0 visits graphs through task dependencies, so a disconnected included build still lacks start hooks.
- Reproduced [includedWorkSharesOneCheckWithSameNamedRootWorkOnFreshAndReusedGraphs](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) with the guide's Kotlin declaration resolved from Maven Central in a disposable composite. Ran `allWork --configuration-cache --parallel --max-workers=3` twice with dummy credentials against loopback. On store and reuse, each POST received three updates on its own ID. At 10s both task intervals contained the request and both `:work` and `:other:work` appeared. At 20s only `:work` remained active and `:other:work` appeared as executed. Both final updates cleared running paths, counted three finishes and concluded success. Root-only instrumentation would miss the included path at 10s. No hosted GitHub request.
- Reviewed the guide against the captured payloads and tagged traversal. No test or production changes needed. IDEA formatting and inspections were clean. The guide has no external links.
- Gradle 9.9.4 checkMarkdownLinks passed after the archive move and inbound link repair.
