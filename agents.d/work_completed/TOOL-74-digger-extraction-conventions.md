# TOOL-74 — Make Digger extraction conventions discoverable

**Work card protocol: 4**

## Goal

Help someone using Digger understand and apply extraction conventions consistently in their workflow. Establish whether using the same overrides across CLI and Gradle creates a meaningful maintenance problem, and deliver the smallest useful improvement supported by the evidence. Preserve Digger's role as a non-judgmental extractor, its Git-based boundaries and downstream data shape, and existing CLI and Gradle behavior. Inspired by [issue #410](https://github.com/robertfmurdock/ze-great-tools/issues/410).

## Flow

A user consults Digger's guide or entry-point help, learns which commit and tag patterns drive extraction, then supplies conventions to a CLI command or Gradle extension and observes contribution data. A user employing both entry points may need the same conventions in each. Today the guide describes required named groups, while default patterns reside in code; establish what each entry point exposes and what a shared-conventions workflow requires before choosing an improvement.

## Constraints and acceptance evidence

- Explain defaults, relevant override entry points, and named-group requirements accurately enough to reproduce a representative extraction. Keep guidance aligned with the actual defaults, including regex options, tag handling, and entry-point-specific labels; avoid presenting extraction as enforcement of team policy.
- Exercise the documented example and check CLI and Gradle guidance against their actual behavior. Verify changed user-facing links and follow the documentation protocol in `CLAUDE.md`. If behavior changes become necessary, use boundary tests and the repository's behavior-change validation.
- Compare a representative non-default convention in CLI and Gradle: identify where it must be maintained, whether existing mechanisms can share it, and how a change could cause divergent extraction. Record observed friction separately from hypothetical risk and describe the workflow and evidence behind the decision.
- Evaluate whether clearer guidance or existing configuration mechanisms address the observed friction before adding a persistent settings file, merge semantics, cross-tool sharing, or precedence rules. If a new configuration capability is warranted and independently deliverable, give it a separate card with its own outcome and evidence; do not make it a prerequisite for this card's discoverability improvement.

## Plan

The shared guide documents and demonstrates extraction conventions. [TOOL-75](../work/TOOL-75-shared-tagger-digger-conventions.md) owns the separate shared-configuration investigation.

## Execution log

- Planning: the guide already describes the named-group contract, and `MessageDigger` checks the story ID and ease groups. The issue's proposed settings-file design has not been established as necessary for the immediate discovery outcome.
- Scope refined: assess the practical cost of maintaining the same conventions across CLI and Gradle as well as discoverability, without presupposing a settings-file design.
- Design review: Digger treats Git history and tags as contribution evidence, leaves interpretation to consumers, and supports private, Git-based use without a service dependency. Any follow-up should preserve those boundaries and weigh maintenance cost against observed workflow friction.
- Investigation: In a temporary Git repository containing `fix: repair login TICKET-42 -3-`, the CLI (`--patch-regex 'fix:' --story-id-regex '(?<storyId>TICKET-[0-9]+)'`) and Gradle extension (the same two patterns as `Regex` values) produced identical contribution objects with explicit label `example`: Patch, TICKET-42, and ease 3. Replacing only the CLI patch pattern with `bug:` omitted semver while the Gradle result remained Patch. This demonstrates divergence when the separately supplied values differ, not evidence that users have experienced drift. Both commands require their own options; both Gradle tasks use one extension. A script or shared Gradle build logic can supply common values, but requires user-maintained wiring; Digger does not consume Tagger's `.tagger` file, which Tagger's Gradle plugin and CLI can read. Whether this maintenance cost warrants a product capability remains open pending user workflow input; no settings format or precedence is assumed.
- Documentation slice: The shared guide now lists default patterns, options, matching behavior, labels, and the exercised override, and explains the Tagger boundary. Its existing CLI link returned HTTP 200; IDEA formatting and inspection completed without reported problems. The fixture exercised the JVM CLI and Gradle plugin; it does not establish JS regex compatibility or a real user's maintenance frequency.
- User direction: Consistency across release tags, commit signals, and the configuration experience for both tools is desirable. Compare extending `.tagger` against a tool-neutral shared file in [TOOL-75](../work/TOOL-75-shared-tagger-digger-conventions.md), independently of the guide improvement.

## Closeout review

**Component map:** The CLI `guide` command and Gradle `diggerGuide` task load the same [guide resource](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md). The guide describes overrides supplied to the contribution commands or the Gradle [extension](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt); both pass patterns into [MessageDigger](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt) and tag selection into [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt). This slice changes only guidance.

**Test walkthrough:** [guideCommandShowsFitAssessment](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/GuideTest.kt) checks that the CLI guide runs and includes its established sections, not the new details. The JVM CLI suite passed. The separately exercised CLI and Gradle fixture established the new example's fields; the shared [override scenarios](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) cover individual regex and tag overrides. The independent review caught aggregation wording and discarded Gradle message regex options; both were corrected. IDEA inspection reported no problems, and the guide's existing link returned HTTP 200.
