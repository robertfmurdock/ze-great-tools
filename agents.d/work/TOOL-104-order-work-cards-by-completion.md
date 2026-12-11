# TOOL-104 — Order work cards by completion

**Work card protocol: 5**

## Goal

Let callers list completed work in completion order using an efficient source appropriate to their repository, including this repository's archived cards. Support more than one practical definition of completion without requiring repositories to change their process. Preserve the existing numeric-ID order unless an ordering is requested.

## Flow

1. A caller selects archived cards with `listWorkCards` or `work-cards list` and requests completion ordering and its source; the core API accepts the same choice. The CLI also supports its settings file. Today both adapters list by numeric card ID, and configured fields can already extract frontmatter or section values.
2. Shared listing behavior selects and filters cards, obtains a completion key from the chosen source, and sorts the results. The report retains its existing titles, paths, status, and configured fields. Both adapters expose the same behavior and explain the source's meaning and limitations.

## Constraints and acceptance evidence

- Deliver these efficient sources first: **configured date field**, using an existing frontmatter or section-pattern field as the explicit completion date; and **Git archive history**, using the most recent committed transition into the configured archive location as a completion proxy. A date field requires no history scan; Git history supports existing cards without adding metadata. Do not silently substitute one source for another or treat file modification time or card ID as completion time.
- Define a strict, documented date and time syntax, timezone interpretation, and newest-first default with an option for oldest-first. For Git, define the commit ordering and timestamp used, and account for archive additions as well as renames, later edits, reopening and re-archiving. Document the limitations of rewritten, shallow, missing, or uncommitted history and how unavailable keys are reported. A Git timestamp is an archive-commit proxy, not necessarily the actual completion date.
- Missing or invalid dates, uncommitted archived cards, active cards in an `all` selection, and unavailable Git history must have explicit, deterministic behavior; do not silently place them as if their completion time were known. Define ties with the existing ID/status ordering and preserve current default output and filtering. Invalid configuration should give an actionable error. Support active and all selections consistently, documenting how cards with no completion key appear.
- Avoid one Git process or full history traversal per card. Evaluate a bounded set-based history approach against representative repositories, including the current archive; record the command or approach, history and card counts, elapsed time, and any correctness tradeoffs. Check that listing does not require network access or mutate the workspace. Choose the simplest approach that gives useful performance and correct documented semantics; do not add a persistent index or dependency without evidence it is needed.
- Exercise both sources, chronological order independent of IDs, ties, missing and malformed keys, filtering and each status selection, archive edits and re-archival, unavailable or incomplete history, and unchanged default ordering at the owning boundaries. Use shared behavior tests across core, Gradle plugin, and CLI, with adapter checks for flags and CLI settings precedence. Document usage and run the repository check. A local Git fixture establishes the chosen history semantics; the performance comparison establishes cost only for its recorded inputs.

## Plan

1. Current owner: the agent picking up this card. Compare the field and set-based Git approaches on representative data, settle and document their exact ordering and unknown-key behavior, and identify any history limitations before implementation.
2. Deliver both completion sources and direction through core, Gradle, and CLI together, with shared acceptance coverage and user-facing documentation. Keep changes compatible with existing listings.

## Execution log

- 2026-12-11: Created after `listWorkCards` showed active cards in numeric ID order. Existing configurable fields provide a low-cost explicit date source; Git archive history offers a separate proxy for repositories that do not record dates.
