# TOOL-95 — Suggest the next work card ID

**Work card protocol: 5**

## Goal

Let a caller find a suggested next work card ID for a prefix across configured active and archived cards, without manually extracting and sorting IDs. The suggestion does not reserve an ID or prevent concurrent collisions.

## Flow

1. A caller supplies a workspace, configured card locations, and prefix through the core, CLI, or Gradle plugin.
2. Shared behavior examines matching card IDs in both locations and returns the next suggested ID; each adapter reports the same result. Today `listWorkCards --card-status=all` lists IDs but does not report the next one.

## Constraints and acceptance evidence

- Cover empty locations, other prefixes, duplicate numbers, and configured directories. Decide and document prefix matching and invalid input; make concurrency limitations clear. The [dogfooding log](../work-cards-dogfooding.md#allocating-the-next-card-id) records the need.
- Demonstrate equivalent caller behavior and consequential failures through shared tests and both adapters. Document the interfaces and run the repository check. Apply [tool design](../context/TOOL_DESIGN.md); preserve existing commands.
- This card can proceed independently of the [cross-feature design review](../work_completed/TOOL-94-work-card-design-review.md) and other feature cards. Use decisions or code already landed when playing it.

Design review: Reuse the filename ID grammar and case-insensitive prefix behavior of `findWorkCard`; select by prefix before computing the maximum (listing sorts numbers across prefixes). Decide whether absent configured directories fail as `listWorkCards` does or count as empty; do not silently claim an incomplete scan is safe. Handle numeric overflow and leading zeroes explicitly. The output is a suggestion, not a reservation; duplicates do not raise the maximum.

## Plan

1. Current owner: the agent picking up this card. Choose the caller interface and edge-case behavior, then implement and verify the independently useful suggestion through core and both adapters.

## Execution log

- 2026-12-11: Split from TOOL-94 to make next-ID discovery independently deliverable.
