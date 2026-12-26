# TOOL-297 — Let repositories choose how to respond to missing card fields during check

**Work card protocol: 8**

## Goal

A team can ask for missing information during its normal check, explain why it matters and choose how strongly to respond. RoB approved optional, repository-configurable checks on 2026-12-26 after [TOOL-295](../work_completed/TOOL-295-explore-required-card-content.md). No Tools-specific fields, policy or default gate. Existing configurations and ordinary reports keep working.

## Flow

Proposed caller examples, not shipped syntax. Reuse [field extraction](../../tools/work-cards-plugin/README.md#section-patterns). Keep the display fallback separate from the value being checked.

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
- Proposed responses per field: report for information even under strict warnings, warn through [normal warning policy](../context/TOOL_DESIGN.md#warnings), or fail. Show all applicable findings before failing. Preserve actionable results for integrations on failure. Validate unknown options.
- Let teams choose field source, applicability, response and message. Avoid a new scripting language. A blank value or display fallback cannot satisfy a rule. Do not claim to assess prose quality.
- Prove normal check integration, disabled defaults, changed fields and card contents on repeat Gradle invocations, strict warnings, mixed responses and exempt archives. Share cases across JVM and JS, and exercise the Gradle lifecycle with TestKit. Keep listing and explaining cards usable while fixing omissions.

## Plan

1. Start with a shared scenario for CPL-5 with a quoted whitespace estimate under strict warnings. Expect one informational finding with the correct path and a successful check. A real value of `Unestimated` must pass without a finding even though the fallback is identical. Exercise the archive example with a blank capture, then a complete answer.
2. Deliver evaluation, adapters and lifecycle together. Compare flags with settings, reject unknown fields and rule options, and exercise mixed responses including escalated warnings. In TestKit vary plugin order, run twice with the configuration cache, fix a card, then remove the rule and its directory. Prove that a standalone project can still invoke the task and a project with no rules never reads missing directories.
3. Document adoption and removal. Have an independent reviewer configure both examples and check existing list and explain behavior on a workspace with failures.

## Execution log

- 2026-12-26 — Source review at `82724c21`. The proposed syntax above is design advice. No check shipped. [FieldOption](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/FieldOption.kt) rejects unknown keys. Putting policy inside `fields` would break older list commands reading the same settings. Prefer a separate `rules` array and repeatable `--rule`, with flags replacing the corresponding array. Keep the required `missing` and existing source choices. Add a concrete DSL method on [WorkCardsExtension](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsExtension.kt) with a new plugin-owned rule type. Preserve `field(name, action)`, `fields` and the existing abstract spec so callers need no new implementations.
- [ListingFields](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListingFields.kt) yields raw values. Share the read before [display substitution](../../tools/work-cards-core/src/commonMain/kotlin/com/zegreatrob/tools/workcards/ListWorkCards.kt). Check for null or blank there. Use each rule's explicit active, archived or all selection independently of list filters, sorting and settings. A disabled check should return before field conversion or directory access.
- An exact field filter would silently exempt a new card missing the selector. Tools also puts its protocol marker before the first section, outside both supported field sources. Use the proposed ID cutoff only where the team deliberately defines eligibility by number. A repository that needs to cover every reopened card would need a different policy.
- [WorkCardsPlugin](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsPlugin.kt) registers help tasks only. Register the verification task lazily and attach it to an existing lifecycle without applying another plugin. [WorkCardsTask.report](../../tools/work-cards-plugin/src/main/kotlin/com/zegreatrob/tools/workcards/WorkCardsTask.kt) and [WorkCardsCommand.reportWarnings](../../command-line-tools/work-cards-cli/src/commonMain/kotlin/com/zegreatrob/tools/workcards/cli/WorkCardsCommand.kt) can suppress ordinary results on escalation. Emit the complete check result before escalating. Prefer check-specific JSON output on request, leaving existing Markdown formats alone. Verify that redirected JSON stays parseable on failure and warnings stay on stderr in quiet mode.
