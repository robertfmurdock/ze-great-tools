# TOOL-221 — Rehearse Fingerprint adoption from setup through release comparison

**Work card protocol: 7**

## Goal

How little code and release knowledge does a customer need to generate and compare fingerprints safely? Show a first-time user how to start with a digest and log, then add project and Maven inventories. Show existing users what they can delete. Record reproducible examples, actual consumer patches and unsupported paths in the [design notes](../selective-publication-ideas.md#customer-code-before-and-after). Treat the single-task proposal and [TOOL-152](../work_completed/TOOL-152-previous-release-assets.md) savings as hypotheses. The maintainer decides whether to support or distribute a feature.

## Flow

1. Start with a disposable Gradle build that produces a Maven publication and has no Tools conventions. Apply Fingerprint and generate a digest and log. Save a baseline outside the build directory and compare an unchanged checkout and a changed artifact at the same version and targets. Start locally without Tagger or GitHub.
2. Add both inventories. Show the incremental configuration to select the right publications, include them in the digest and explain a difference. Compare today's [generation and reporting APIs](../../tools/fingerprint-plugin/README.md#include-maven-files-in-the-aggregate-digest) with the smallest credible alternative. Identify which choices require customer knowledge.
3. In disposable copies of Tools and Jsmints as shipped, exercise a local prototype of the [proposed comparison](../selective-publication-ideas.md#proposed-comparison-contract) against saved files and simulated downloads. Trace previous-version lookup through the match flag, report requests, explanations and retained files. Repeat Jsmints with both inventories.
4. Stop at the caller's version decision. [TOOL-222](../work/TOOL-222-fingerprint-release-assets-trial.md) independently examines attaching candidate files to a release.

## Constraints and acceptance evidence

- Show the complete first-use configuration and before-and-after patches for existing consumers. Separate one-time setup, recurring workflow code and the incremental cost of both inventories. Count nonblank lines added, removed and retained at equivalent behavior. Include settings, catalogs, credentials setup, targets, included builds and any helper code. List filenames, flags, ordering and failure decisions the customer still owns. Identify work moved elsewhere.
- Check an ordinary edit and a Maven-only change against the expected files. Use the [coverage audit](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) to distinguish ease of setup from accurate coverage. Reuse the [Jsmints evidence](../fingerprint-dogfooding.md#jsmints-coverage-audit) where applicable. [TOOL-220](../work/TOOL-220-fingerprint-pipeline-coverage.md) investigates ongoing coverage feedback separately.
- Exercise the [six cases](../selective-publication-ideas.md#worked-consumer-flow) and a failed current producer. Only verified equality can force a snapshot. Skip report downloads on a match, preserve successful siblings on failure and keep credentials out of results. Check Tools can still read the staged Maven inventory and retry publication versions. Inspect Jsmints' retained best-effort upload wiring.
- Explain which customer responsibilities the prototype eliminates beyond what documented defaults and existing providers achieve. Record local versus simulated CI limits. No live releases, real tokens, client migration, permanent prototype or API commitment.

## Outcome

The [consumer trial](../selective-publication-ideas.md#consumer-trial-at-2294b47d) gives a complete local example, measured consumer patches and limits. Local helpers increased customer code. Sharing them would move 48 or 59 lines out of each trial build. The trial used two task names in one invocation. A single supported task, migration and distribution remain open.

## Execution log

- Rehearsed Tools at `2294b47d` and Jsmints at `afb9729d`. Kept the Jsmints two-file pin and repeated the four-file audit with a local Fingerprint JAR.
- Preserving diagnostics after failed generation required an independent action in the experiment. Retained a false default and separated successful generation from file existence. Counted the disposable helper and local resolution costs separately from a possible shared implementation.

## Component map and evidence walkthrough

1. **Fresh build.** [Saved digest](../selective-publication-ideas.md#start-with-a-saved-digest) traces plugin application through aggregate and file comparison. Resource edits changed the JAR. A POM edit matched until Maven inclusion.
2. **Inventory coverage.** The [audit](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) checked the three sample roles and 140 Jsmints files. The [patches](../selective-publication-ideas.md#consumer-patches) identify the selection and retained upload policy.
3. **Consumer comparison.** [Execution](../selective-publication-ideas.md#comparison-execution) follows previousVersion through staged files, reports, producer failure and the snapshot flag. Tools preview read the surviving Maven file. The separate versions retry promoted the second attempt.
4. **Caller decision.** [Counts](../selective-publication-ideas.md#what-the-customer-maintains) isolate equivalent helper ownership. Reviewed all three disposable diffs, provider wiring, task ordering, failure evidence and archive links. No maintained tests or build changes. Simulated transport and local environment files leave hosted behavior unverified. [TOOL-222](../work/TOOL-222-fingerprint-release-assets-trial.md) covers attachment separately.
