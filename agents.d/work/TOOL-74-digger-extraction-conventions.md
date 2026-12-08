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

1. **Owner: implementing contributor.** Audit CLI help, guide, Gradle documentation, defaults, and configuration paths. Exercise a representative override through both entry points and record the discovery and maintenance friction, including any evidence of duplication or drift.
2. Deliver and verify the smallest independently useful improvement to finding and applying conventions across affected entry points. Record whether the evidence supports a separate shared-configuration follow-up and why; keep existing behavior compatible.

## Execution log

- Planning: the guide already describes the named-group contract, and `MessageDigger` checks the story ID and ease groups. The issue's proposed settings-file design has not been established as necessary for the immediate discovery outcome.
- Scope refined: assess the practical cost of maintaining the same conventions across CLI and Gradle as well as discoverability, without presupposing a settings-file design.
- Design review: Digger treats Git history and tags as contribution evidence, leaves interpretation to consumers, and supports private, Git-based use without a service dependency. Any follow-up should preserve those boundaries and weigh maintenance cost against observed workflow friction.
