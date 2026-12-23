---
load_when: adding, retaining, or removing tooling, scripts, harnesses, or dependencies
cost: ~250 tokens
brief: committed tooling is maintained code; probes stay untracked; remove with last use
---

# Tooling Purpose and Lifetime

Committed tooling is maintained code. Before adding or expanding it, name its recurring user, the gap existing tasks and tools leave, its owning module, and its contract. An investigation or a card's evidence need alone does not justify it.

- Extend the owner of the behavior rather than adding a parallel runner, config path, or fixture framework.
- Follow [tests and temporary experiments](TESTING.md#tests-and-temporary-experiments) before planning a probe. Keep requested one-off probes outside tracked source and record their findings on the card.
- Retained automation is a Gradle task in its owning module ([Gradle playbook](GRADLE_PLAYBOOK.md)).
- Remove a library, tool, or system in the slice that removes its last use, including its tests, catalog entries, CI wiring, and docs. Record on the card which use was last and how you checked. Passing tests or opt-in status are not ongoing value.
