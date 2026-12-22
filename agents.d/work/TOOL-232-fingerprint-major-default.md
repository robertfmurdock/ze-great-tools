# TOOL-232 — Evaluate Maven inclusion by default for the January 2027 major

**Work card protocol: 7**

## Goal

Can Fingerprint make a selected POM change visible by default without imposing disproportionate work on production-only builds? Deliver a measured recommendation and migration examples in the [release design notes](../selective-publication-ideas.md#declarative-adoption). RoB requested design for the upcoming major and early incubation. The API, implementation and default switch remain undecided.

## Flow

1. Start with [TOOL-229](../work_completed/TOOL-229-fingerprint-declarative-adoption.md). Compare today's unwired aggregate, the existing explicit provider and a proposed default with a production-only opt-out. Include a root without Maven that publishes through an included build.
2. Trace the selected producer through aggregate generation, previous-version comparison, independent graph audit and next candidate generation. Keep production and publication selection independent. Include a custom manifest and a consumer with no Maven publications.
3. Show what callers can try on the current major, what happens when they upgrade without edits and how to retain production-only behavior. Feed the evidence and any proposed implementation into [TOOL-156](TOOL-156-january-major-removals.md).

## Constraints and acceptance evidence

- Reuse the [POM and omission controls](../selective-publication-ideas.md#reproduction-and-results). Demonstrate a selected POM difference, an unchanged match and an enabled omission caught by audit. Check intentional exclusions, explicit custom input precedence, missing producer failure and empty inventory digest behavior.
- Compare clean and repeat task graphs and timings for Java, a representative multiplatform composite and a nonpublisher. Identify extra artifact and metadata producers, duplicate work and any changes to ordinary assemble or check. Separate measured provider costs from assumptions about an unimplemented default.
- Show before and after consumer diffs, including an opt-out before upgrading. Distinguish an equivalent existing Maven baseline from a changed scope requiring a new trusted stable baseline. Verify that an incompatible baseline cannot justify a snapshot override in the proposed migration.
- Use disposable builds only. No client edits, publication or public API changes. Link any warranted implementation card to the January register with both paths and remaining shipping evidence.

## Plan

1. Measure the existing explicit provider against omitted wiring on the same revision, version and targets. Use that result to decide whether an additional incubation API would solve a migration gap.
2. Compare the proposed default and opt-out with retaining explicit wiring. Recommend a transition or deferral based on missed changes, producer cost and migration effort.

## Execution log

- 2026-12-21 — RoB highlighted the short window before the next major. TOOL-229 showed an audit could verify all three Java files while the digest missed a POM edit. [TOOL-160](../work_completed/TOOL-160-assess-fingerprint.md) identified producer cost and differing scopes as concerns.
