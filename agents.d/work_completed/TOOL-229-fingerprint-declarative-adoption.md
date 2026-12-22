# TOOL-229 — Investigate declarative Fingerprint adoption

**Work card protocol: 7**

## Goal

Make the safest complete Fingerprint integration the easiest to adopt. How little configuration can a maintainer write to cover production inputs, project diagnostics and Maven files consistently across generation, comparison and audit? Deliver worked consumer diffs and a recommendation in the [release design notes](../selective-publication-ideas.md#release-cycle-review). The maintainer decides whether to change defaults, documentation or public APIs.

## Flow

1. Start with the [Java example](../../tools/fingerprint-plugin/README.md#work-through-a-java-release) and a [composite consumer](../selective-publication-ideas.md#consumer-patches). Trace plugin application, version pins, project and included build selection, Maven producer, publication filters and targets. Identify which choices describe different scopes intentionally.
2. Follow those choices through both manifests, the aggregate digest and the [independent audit](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) of the intended publish graph. Can a maintainer declare each shared choice once without losing independent detection of omissions?
3. Compare at the previous version with all reports, then generate the next candidate with the same scope. Show which edits require another audit or a new baseline. Stop at generated files.

## Constraints and acceptance evidence

- Compare the smallest working public configuration against plausible simplifications, including unchanged defaults. Show before and after snippets, nonblank customer lines by file, repeated decisions, commands, extra producer work and compatibility costs. Separate temporary resolution from permanent setup. Preserve intentional exclusions, aggregate-only users and differing production and publication scopes.
- Check unchanged inputs, a selected POM edit and an enabled publication omitted from both inventories. Show what comparison misses and what the audit catches. Probe a target or publication selection change in the composite. Distinguish labels from actual target selection and graph coverage from execution-time delivery.
- Reuse [prior coverage evidence](./TOOL-220-fingerprint-pipeline-coverage.md) where applicable. Use disposable local builds for gaps. Label proposals separately from runnable configurations. No client edits, publication, permanent prototypes or API changes.

## Outcome

The [worked diffs](../selective-publication-ideas.md#declarative-adoption) showed how to verify explicit Maven selection. [TOOL-231](../work/TOOL-231-fingerprint-composite-guide.md) awaits maintainer approval. At closeout the recommendation was to keep the default. The [subsequent January review](../work_completed/TOOL-232-fingerprint-major-default.md) reconsiders that advice after RoB clarified the incubation window. [TOOL-230](../work/TOOL-230-fingerprint-safe-handoff.md) covers subsequent handoff.

## Execution log

- 2026-12-21 — Requested after the release guide made the setup reproducible. The question is which configuration can safely disappear.

- 2026-12-21 — Replayed Java and a two-build composite at Tools `cbb3e709`. Reused the Jsmints graph measurements and TOOL-220 equality behavior. The audit can pass with the digest disconnected, and a connected digest can match despite a missing publication.

## Closeout review

- **Component map** — [Customer edits](../selective-publication-ideas.md#minimum-customer-edits) trace Java and composite selection into [generation, comparison and independent graph inspection](../selective-publication-ideas.md#what-the-declarations-control). Compared permanent edits and producer work at equal coverage. Automatic inclusion would also change aggregate-only baselines.
- **Evidence walkthrough** — [Reproduction and results](../selective-publication-ideas.md#reproduction-and-results) follow the unchanged and edited POM controls through comparison, the filtered and restored publication through audit and the label-only mismatch through both reports. Verified next-version headers. Dry runs leave actual delivery open.
- Reviewed the changes against the card, checked local links and separated runnable edits from proposals. No client, maintained build logic or test changes.
