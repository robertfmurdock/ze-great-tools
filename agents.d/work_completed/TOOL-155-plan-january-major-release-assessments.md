# TOOL-155 — Plan a simplification assessment for every tool ahead of the January major release

**Work card protocol: 6**

## Goal

Give RoB one independently playable assessment card per tool for the January 2027 major release.
Each should ask what we can ship incrementally now to make the user's job simpler, safer
and more reliable, and which compatibility burdens we could then shed at the major release.
RoB decides which recommendations to adopt and which breaks justify migration.

## Flow

1. A contributor starts from the tools people can use today. Reconcile the repository guides,
   build settings and shipped entry points to identify each tool, its users and its purpose.
2. RoB can pick any tool from a linked inventory on this card and open its assessment.
   Give each assessment a real starting example, from a command, Gradle task or supported API
   through to a result the caller cares about.
3. Playing that assessment produces ranked advice and linked implementation cards for the
   changes worth pursuing. Those cards deliver compatible improvements on the current major.
4. One shared next-major card collects the proposed removals as implementation proceeds.
   This planning card ends when the assessments and the shared card are ready for contributors.

## Constraints and acceptance evidence

Check the inventory against the entry points. Every tool has one assessment covering its
interfaces and platforms. Explain ambiguous groupings and exclusions. Account for shared
components through the tools that depend on them. Check that each link opens the intended card.

Give each assessment concrete leads for its tool and ask the contributor to investigate the following.

- **Start from the user's goal.** If we built this tool today, knowing how people actually
  use it, what would we never build? Sketch the simplest workflow that still delivers the
  outcome safely. Try removing a step, option or responsibility before redesigning it.
  Check who would be worse off. A finding that the current design earns its keep is useful.
- **Look beyond the tool.** Follow the user's work one step upstream and downstream.
  What does the caller have to translate, repeat or undo? Compare how another tool or
  workflow handles a similar need, especially one that avoids the problem entirely.
  Could a better handoff eliminate work on both sides? Explain where the comparison breaks
  down. Similar code alone doesn't justify a shared abstraction or another feature.
- **Question costly requirements.** Trace a disproportionate amount of code, runtime work,
  configuration or test setup back to the behavior it buys. Who would lose what if we dropped
  or narrowed it? Look for an LLM copying a local precedent into unrelated features. Repetition
  in code, tests and docs can all trace back to one assumption. Seek independent evidence of
  user need or a support commitment. Flag uncertain origins and unknown consumers.
- **Walk through ordinary use and mistakes.** Compare today's steps, defaults, output and
  recovery with a simpler workflow. Identify consequential failure modes and the safeguards
  that must survive simplification. Show what the user would see before and after.
- **Write a feature once.** Trace one behavior across supported interfaces and targets.
  Where could Kotlin Multiplatform share the decision and its scenarios so a change reaches
  every caller? Identify genuine platform constraints and what each adapter still needs to do.
  Use the [tool design guidance](../context/TOOL_DESIGN.md) to check the boundaries.
- **Make value visible in tests.** Read a representative test from the user's perspective.
  Can a reader see the situation, action and valuable result, including the risk a failure
  case protects against? Point to specific setup or assertions that obscure that story and
  show how a clearer scenario would tell it.

Require each assessment to rank recommendations by user benefit, risk reduced, complexity
removed, delivery effort and migration cost. Separate benefits available immediately from
those unlocked by removal. Highlight the least certain judgments prominently, the evidence
missing and what could reverse the advice. Preserve a supported conclusion to leave things alone.

For each recommended change, have the assessor create or link an independently deliverable
implementation card with the caller outcome, affected interfaces, migration path where needed,
acceptance evidence and any open decision for RoB. Keep advice distinct from approval.
When an improvement spans tools, search existing cards and link one outcome across the
affected assessments. Keep the end-to-end user benefit and its verification together.

- Keep every implementation slice safe to merge and release on the current major. When
  replacing supported behavior, deliver and test the replacement before deprecating the old
  path. Show how callers migrate and verify that both paths still work. Follow the
  [compatibility and deprecation rules](../context/PLAYBOOK_CODE_STYLE.md#backward-compatibility).
- Have each implementation card link its deprecations to the shared next-major card.
  Record the old contract, shipped migration path, evidence and compatibility code or tests
  that can go away. Internal simplifications that preserve supported behavior can ship directly.
- Reserve removal and breaking default changes for the shared card at the major boundary.
  Check each candidate against what actually shipped and RoB's decisions. Remove only approved,
  ready items, verify migrated callers still succeed and document the upgrade. Defer the rest.

## Outcome

Seven assessments can proceed independently. [TOOL-156](../work/TOOL-156-january-major-removals.md) owns the January boundary. The assessment criteria above apply to every row.

## Inventory

| Assessment | Caller and result | Entry point evidence |
| --- | --- | --- |
| [TOOL-157 — Tagger](../work/TOOL-157-assess-tagger.md) | Release owner calculates a version and tags a revision | [Gradle](../../tools/tagger-plugin/README.md), [CLI](../../command-line-tools/tagger-cli/README.md), [Action](../../action.yml) |
| [TOOL-158 — Digger](../work/TOOL-158-assess-digger.md) | Analyst reads contribution history and story IDs | [Gradle and Kotlin formats](../../tools/digger-plugin/README.md), [CLI](../../command-line-tools/digger-cli/README.md) |
| [TOOL-159 — Work Cards](../work/TOOL-159-assess-work-cards.md) | Contributor finds and follows tracked work | [Gradle](../../tools/work-cards-plugin/README.md), [CLI and skill](../../command-line-tools/work-cards-cli/README.md) |
| [TOOL-160 — Fingerprint](../work/TOOL-160-assess-fingerprint.md) | Release engineer checks what changed | [Fingerprint plugin](../../tools/fingerprint-plugin/README.md) |
| [TOOL-161 — GitHub Checks](../work/TOOL-161-assess-github-checks.md) | CI observer follows a Gradle invocation | [Checks plugin](../../tools/github-checks-plugin/README.md) |
| [TOOL-162 — Dashboard Test Summary](../work/TOOL-162-assess-dashboard-test-summary.md) | Dashboard owner collects test totals | [Summary plugin](../../tools-plugins/dashboard-test-summary/README.md) |
| [TOOL-163 — Certifier](../work/TOOL-163-assess-certifier.md) | Developer installs a certificate in a selected JDK | [installCert registration](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/CertifierPlugin.kt) |

## Coverage review

- Starting at the [root guide](../../README.md), [tools](../../tools/settings.gradle.kts) adds Certifier, Fingerprint and GitHub Checks to the named plugins. [Tools Plugins](../../tools-plugins/settings.gradle.kts) supplies Dashboard Test Summary. Each Gradle/JVM assessment includes the exposed task, extension and DSL types. Certifier has a registered task despite lacking a guide.
- The [CLI build](../../command-line-tools/settings.gradle.kts) maps three commands to existing outcomes. Include JVM, npm/Node and [released Linux x64 archives](../work/TOOL-134-linux-native-clis.md). [macOS ARM64](../work/TOOL-132-publish-native-macos-clis.md) is locally exercisable. Tagger’s Action wraps its CLI. Digger’s supported Kotlin/JVM and JS formats serve the same contribution readers. Work Cards skill installation serves report users.
- Follow Git, [convention schemas](../../docs/convention-file-schemas.md), guides, models, CLI settings and [JSON](../../docs/cli-json-schemas.md) through their consumers. The Tools BOM and release version records help consumers select dependencies. Check them with affected APIs. Other BOMs, annotations, packaging conventions, bootstrap, verification and [test modules](../../tools-tests/settings.gradle.kts) support delivery. They add no separate user operation here.
- Walkthrough at `2acc8317` — matched the settings and plugin registrations to the inventory, then followed each card from an ordinary entry point through a contrasting workflow and failure probe to implementation and removal decisions. A module-by-module split would separate the same decision across adapters. This review establishes planning coverage only. No behavior or tests changed.

## Execution log

- 2026-12-20 — RoB confirmed the scope of this first card. Assessment and implementation
  are separate follow-up work.
- 2026-12-20 — RoB confirmed that normal iterative delivery continues through the current
  major. A single follow-up card owns removal at the next major boundary.
- 2026-12-20 — Reconciled the seven tools and three CLI distributions by tool family. Two source deprecations seed TOOL-156 pending evidence and RoB’s decision.
