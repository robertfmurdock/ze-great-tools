# TOOL-297 — Let repositories choose how to respond to missing card fields during check

**Work card protocol: 8**

## Goal

A team can ask for missing information during its normal check, explain why it matters and choose how strongly to respond. RoB approved optional, repository-configurable checks on 2026-12-26 after [TOOL-295](TOOL-295-explore-required-card-content.md). No Tools-specific fields, policy or default gate. Existing configurations and ordinary reports keep working.

## Flow

Proposed caller examples, not shipped syntax. Reuse [field extraction](../../tools/work-cards-plugin/README.md#section-patterns). Keep the display fallback separate from the value being checked.

1. A team that tracks estimates can start with an informational report on active cards. Add the check to its existing field. Example for Gradle:

   ```kotlin
   workCards {
       field("estimate") {
           frontmatterKey.set("estimate")
           missing.set("Unestimated")
           onMissing.set("report")
           status.set("active")
           reason.set("Estimate the work before starting.")
       }
   }
   ```

2. Run `./gradlew check` in a project with the verification lifecycle, or `./gradlew checkWorkCards` directly. Equivalent JVM and JS CLI invocation:

   ```sh
   work-cards check --field '{"name":"estimate","frontmatterKey":"estimate","missing":"Unestimated","onMissing":"report","status":"active","reason":"Estimate the work before starting."}'
   ```

3. For an empty estimate, report `CPL-5 — estimate missing. Estimate the work before starting.` Include the path in diagnostics and stable card ID, path, field, reason and response in machine-readable results. Let callers consume the report in their own automation.
4. A second team may use a section and pattern for an independent review, target only cards subject to the new policy and choose a stronger response. Demonstrate a bounded way to introduce a rule without flagging older cards. Do not assume this repository's protocol or section names.

## Constraints and acceptance evidence

- No rule means no extra traversal, diagnostics or change to the outcome of `check`. Opting in must not require teams to change unrelated warnings or adopt a repository-wide severity. Omitting or removing a rule disables it.
- Proposed responses per field: report for information even under strict warnings, warn through [normal warning policy](../context/TOOL_DESIGN.md#warnings), or fail. Show all applicable findings before failing. Preserve actionable results for integrations on failure. Validate unknown options.
- Let teams choose field source, applicability, response and message. Avoid a new scripting language. A blank value or display fallback cannot satisfy a rule. Do not claim to assess prose quality.
- Prove normal check integration, disabled defaults, changed fields and card contents on repeat Gradle invocations, strict warnings, mixed responses and exempt archives. Share cases across JVM and JS, and exercise the Gradle lifecycle with TestKit. Keep listing and explaining cards usable while fixing omissions.

## Plan

1. Confirm field JSON, selection and report conventions against the existing CLI and Gradle surfaces. Write equivalent caller scenarios first, including the archive boundary from TOOL-295.
2. Implement the shared evaluation, adapters and opt-in verification wiring. Document adoption and removal. Verify an independent reviewer can configure both examples.
