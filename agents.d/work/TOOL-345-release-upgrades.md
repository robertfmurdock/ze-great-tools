# TOOL-345 — Verify release tooling upgrades at the next major boundary

**Work card protocol: 8**

## Goal

Give maintainers a verified migration path for any approved changes to release defaults or removal of compatibility paths. No major release date or breaking change is approved by this card.

## Flow

Start with an unchanged 6.x caller, apply the documented migration on 6.x and run the same release decision with the major candidate. Compare observable results before adopting defaults.

## Constraints and acceptance evidence

Use migration examples from [comparison](../work_completed/TOOL-341-fingerprint-comparability.md), [archives](../work_completed/TOOL-342-release-archives.md), [GitHub evidence](../work_completed/TOOL-343-github-evidence.md) and [npm](../work_completed/TOOL-344-selective-npm.md) only where a transition is needed. Check published availability, older compiled consumers and recovery from existing evidence. An upgrade must never silently authorize an unsafe release.

### Tools dogfooding

For each approved transition, use Tools’ actual [root build](../../build.gradle.kts) and [Build workflow](../../.github/workflows/main.yml) as upgrade consumers. Record the resolved implementation so a local substitution cannot mask an unavailable API. Compare unchanged 6.x, migrated 6.x and candidate results on the same inputs, including recovery of an existing attempt. Link the caller diff, obsolete wiring removed, remaining settings and evidence that unsafe combinations stop before publication. If Tools needs undocumented ordering or private overrides, revisit the migration guidance and API before recommending the switch.

If Tools cannot use a transition, document the concrete mismatch, show equivalent evidence from another consumer and assess whether changing Tools or simplifying the public API would remove the mismatch safely.

## Plan

1. Await evidence of a concrete default switch or removal. Record RoB's decisions, affected callers and release evidence. Compatible additions can close independently.
2. Verify the candidate and final upgrade guidance. Remove obsolete paths and their dedicated checks only for approved transitions.
3. Obtain independent review of unchanged callers and recovery before release.

## Execution log

- [TOOL-347](../work_completed/TOOL-347-deliverer-plugin.md) supplies the [Fingerprint migration map](TOOL-348-deprecate-fingerprint-delivery.md). No removal is approved by the extraction.

- 2027-01-01 — Reserved for migration decisions under [major release guidance](../context/TOOL_DESIGN.md#designing-for-a-major-release).
- 2027-01-01 — Comparison replay and coordinated archive planning are opt-in. The existing comparator, explicit local plan and callback entry points remain available. Tools opted into the new decisions, including explicit clearance for an unconfirmed npm retry. RoB did not authorize a breaking default, removal or TestMints migration. No major transition is currently needed.
