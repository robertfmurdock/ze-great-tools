# TOOL-236 — Can Tagger identify the attempt that published a release?

**Work card protocol: 7**

## Goal

Let best-effort release owners reuse [a retained Fingerprint copy](../selective-publication-ideas.md#retained-copy-on-5200) without manually selecting a winner. What can Tagger prove about a new publication, and when must the caller leave comparison disabled? Add a worked result to the design notes so the maintainer can decide whether to expose publication evidence or keep selection outside Tagger.

## Flow

1. The caller captures the candidate and identifies the run attempt before invoking release. Today [Tagger creation](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/GithubReleaseCreateArguments.kt) can succeed after creation, an existing release or an ambiguous failure followed by a successful lookup.
2. Trace what survives each path to the caller. Check whether the publisher can associate a specific release ID and verified tag commit with this attempt and its capture. Distinguish creating a published release from publishing a pre-existing draft.
3. Replay the [TOOL-235](../work_completed/TOOL-235-fingerprint-retained-copy.md) lookup with that evidence. Only a verified winner can supply the previous directory. Preserve normal calculation when uncertain.

## Constraints and acceptance evidence

- Use disposable consumers and simulated gh responses. No credentials, live publication, client edits or permanent helper. Separate what the real interface guarantees from fixture assumptions.
- Compare direct creation, a successful same-tag no-op at the same commit, and a lost create response followed by a visible release. Include a competing creator with the same visible result. Show which observations distinguish the attempts. Never replace a valid binding on rerun.
- Preserve release success on optional evidence failure. Show what happens when no winner was recorded. Identify remaining caller trust, storage, commands and manual actions for each viable option. No API or workflow change approved.

## Plan

1. Replay direct creation and an existing release through the current Gradle task with a local gh stand-in. Compare caller-visible results, then replay the two ambiguous histories before proposing any new output.

## Execution log

- 2026-12-21 — TOOL-235 supplied the winner manually. The next experiment can run locally without waiting for a hosted release.
