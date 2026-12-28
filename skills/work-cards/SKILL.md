---
name: work-cards
description: Find a Markdown ticket or work card by ID, read an archived goal, find incoming links before a move, check missing estimates or reviews, or trace recent work. Skip general Markdown edits.
---

Use the project's configured Work Cards launcher from the project root.
Follow repository instructions when both interfaces are present.

- With the Work Cards Gradle plugin, read `./gradlew showWorkCardsSkill -q --console=plain`.
- With the project's installed CLI, read `work-cards skill --format=markdown`
  through its configured launcher in place of `work-cards`.
- If neither is available, report the missing prerequisite. Do not guess
  a global command, install software or change settings.

Follow the installed version’s examples. For a known ID and heading,
request just that section. For links to a card, use the incoming references
report. Cite paths and lines. If skill export is unavailable, check the
installed command or task help for a supported report.
