# TOOL-297 — Let repositories choose how to respond to missing card fields during check

**Work card protocol: 8**

## Goal

A team can ask for missing information during its normal check, explain why it matters and choose how strongly to respond. RoB approved optional, repository-configurable checks on 2026-12-26 after [TOOL-295](TOOL-295-explore-required-card-content.md). No Tools-specific fields, policy or default gate. Existing configurations and ordinary reports keep working.

## Flow

Both adapters reuse [field extraction](../../tools/work-cards-plugin/README.md#section-patterns). Only listings substitute the display fallback.

1. A team that tracks estimates can start with an informational report on active cards. Keep the existing field and add a rule by name. Example for Gradle:

   ```kotlin
   workCards {
       field("estimate") {
           frontmatterKey.set("estimate")
           missing.set("Unestimated")
       }
       checkField("estimate") {
           onMissing.set("report")
           status.set("active")
           reason.set("Estimate the work before starting.")
       }
   }
   ```

2. Run `./gradlew check` in a project with the verification lifecycle, or `./gradlew checkWorkCards` directly. Equivalent JVM and JS CLI invocation:

   ```sh
   work-cards check --field '{"name":"estimate","frontmatterKey":"estimate","missing":"Unestimated"}' \
       --rule '{"field":"estimate","onMissing":"report","status":"active","reason":"Estimate the work before starting."}'
   ```

3. For an empty estimate, report `CPL-5 — estimate missing. Estimate the work before starting.` Include the path in diagnostics and stable card ID, path, field, reason and response in machine-readable results. Let callers consume the report in their own automation.
4. A team that numbers new cards consecutively could check a section field named `review` with `{"field":"review","onMissing":"warn","status":"archived","fromId":"ART-30","reason":"Name the reviewer."}`. Include archived ART-30 and ART-100, exempt ART-9, APP-31 and active ART-31. Compare numbers within the exact prefix. This leaves older reopened IDs exempt and says nothing about when a move occurred. Omit the cutoff to cover the whole selected status.

## Constraints and acceptance evidence

- No rule means no extra traversal, diagnostics or change to the outcome of `check`. Opting in must not require teams to change unrelated warnings or adopt a repository-wide severity. Omitting or removing a rule disables it.
- Responses per field include report for information even under strict warnings, warn through [normal warning policy](../context/TOOL_DESIGN.md#warnings), or fail. Show all applicable findings before failing. Preserve actionable results for integrations on failure. Validate unknown options.
- Let teams choose field source, applicability, response and message. Avoid a new scripting language. A blank value or display fallback cannot satisfy a rule. Do not claim to assess prose quality.
- Prove normal check integration, disabled defaults, changed fields and card contents on repeat Gradle invocations, strict warnings, mixed responses and exempt archives. Share cases across JVM and JS, and exercise the Gradle lifecycle with TestKit. Keep listing and explaining cards usable while fixing omissions.

## Execution log

- 2026-12-26 — Source review at `82724c21`. The initial design separated rule settings from fields. [FieldOption](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/FieldOption.kt) rejects unknown keys. Putting policy inside `fields` would break older list commands reading the same settings. Prefer a separate `rules` array and repeatable `--rule`, with flags replacing the corresponding array. Keep the required `missing` and existing source choices. Add a concrete DSL method on [WorkCardsExtension](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsExtension.kt) with a new plugin-owned rule type. Preserve `field(name, action)`, `fields` and the existing abstract spec so callers need no new implementations.
- [ListingFields](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListingFields.kt) yields raw values. Share the read before [display substitution](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt). Check for null or blank there. Use each rule's explicit active, archived or all selection independently of list filters, sorting and settings. A disabled check should return before field conversion or directory access.
- An exact field filter would silently exempt a new card missing the selector. Tools also puts its protocol marker before the first section, outside both supported field sources. Use the proposed ID cutoff only where the team deliberately defines eligibility by number. A repository that needs to cover every reopened card would need a different policy.
- [WorkCardsPlugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) registers help tasks only. Register the verification task lazily and attach it to an existing lifecycle without applying another plugin. [WorkCardsTask.report](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsTask.kt) and [WorkCardsCommand.reportWarnings](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsCommand.kt) can suppress ordinary results on escalation. Emit the complete check result before escalating. Prefer check-specific JSON output on request, leaving existing Markdown formats alone. Verify that redirected JSON stays parseable on failure and warnings stay on stderr in quiet mode.

- 2026-12-26 — RoB requested delivery before the next major. Shared examples first exposed the difference between a listing and an omission report, then caught ART-9 and APP-31 being included without a cutoff. Parsing only the numeric suffix accepted `30` and `ART-+30`. Reused the lookup ID grammar. Both adapters initially lacked the command, then failed to escalate warnings or stop on explicit failure until those paths were wired.
- The root build has no configured rules and returns `[]` for `checkWorkCards --json`. A packaged JVM check with an active estimate rule from TOOL-297 reported only TOOL-297 and TOOL-298 before this move. The rule was supplied on the command line and left no repository policy.

## Outcome

Teams can [configure Gradle](../../tools/work-cards-plugin/README.md#check-for-missing-fields) or [run the CLI](../../command-line-tools/work-cards-cli/README.md#check-for-missing-fields). Removing the last rule leaves fields usable in reports and removes the verification dependency. [TOOL-156](../work/TOOL-156-january-major-removals.md#compatible-additions) records compatibility. No release or policy switch is required to complete this card.

### Component map and test walkthrough

1. **Gradle.** The extension adds a concrete `checkField` method with a plugin-owned rule spec. [CheckWorkCardsTask](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/CheckWorkCardsTask.kt) reads current files on each invocation. [TestKit](../../tools-tests/work-cards-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/workcards/CheckWorkCardsFunctionalTest.kt) covers both plugin orders. `lifecycleCheckSeesCorrectedEstimateWithCachedConfiguration` requires successful task execution on both runs and no second finding. `changingTheFieldThenRemovingTheLastRuleUpdatesAnExistingLifecycle` changes the key to match a real value, then removes both rule and directory and checks the graph. The standalone case uses no lifecycle plugin.
2. **CLI.** [CheckWorkCards](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/CheckWorkCards.kt) resolves flags and settings independently for fields and rules. [CLI tests](../../command-line-tools/work-cards-cli/src/commonTest/kotlin/com/zegreatrob/tools/workcards/cli/CheckWorkCardsCliTest.kt) reject bad settings before reading files. `failingRulesLeaveTheCardAvailableToListAndExplain` reads the same incomplete card after failure. `aFailedCheckReportsEveryFindingAndReplacesConfiguredRules` checks both output formats, with one active-only requirement and one covering both directories.
3. **Evaluation and output.** [CheckWorkCards](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CheckWorkCards.kt) reads raw field values once per card through the existing listing reader. [Shared scenarios](../../tools-tests/work-cards-test/src/commonMain/kotlin/com/zegreatrob/tools/workcards/CheckWorkCardsTestSpec.kt) distinguish quoted whitespace and absence from literal fallback text, then check blank captures against a complete review, exact prefix, numeric threshold and archive status. Core, CLI flags and settings run on JVM, Node and Apple silicon. TestKit exercises the same examples. The common reporter uses kotlinx.serialization JSON with the existing plugin BOM. Each adapter sends warnings through its own channel. `quietWarningsEscalateOnlyInStrictModeAndLeaveTheSameJsonReport` compares both task outcomes and separated streams. A mixed failure must still report later findings.

**Feedback time** — Eight TestKit cases took 8.6 s in a focused run and 20.6 s during a parallel full check, including 13.6 s in the first case. They exercise actual task selection, Kotlin DSL, cache reuse and streams. Kept one invalid-status build and moved other validation evidence to the CLI. Reduced packaged CLI starts from ten to three per target, keeping both examples and strict failure at the executable boundary. The focused JVM cases took 2.7 s after that change. Different loads preclude a speedup claim.

**Independent review** — A separate agent traced both README configurations through the adapters and shared examples. It caught missing task outcome assertions and ambiguous documentation about case, settings and disabled checks. Fixed those and reviewed the final diff. The reviewer did not run a separate build. The lead verified the CLI and Gradle examples through the permanent tests and subsequently reduced CLI process launches and strengthened mixed-status coverage. No disposable consumer or hosted publication. IDEA grammar and formatting tools were unavailable, so the guides received manual review and Gradle link checks.
