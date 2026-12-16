# TOOL-113 — Preserve parentheses in Work Cards link destinations

**Work card protocol: 5**

## Goal

Make the reference reports understand angle-bracket destinations with parentheses emitted by list. Preserve existing bare links, fragments and the documented limits on spaces and titles.

## Flow

Save the Markdown from `work-cards list` in README.md. Run `work-cards references ART-1` or `findWorkCardReferences --card=ART-1` before moving the card. Both should name the README line and complete target. Explain a referring card to see the complete outgoing target too.

## Constraints and acceptance evidence

Extend the incoming and explain shared specs with a parenthesized filename and anchor. Expect exact targets and line numbers across core, both packaged CLIs and TestKit. Retain current root-relative incoming and workspace-contained outgoing behavior.

## Defect escape

Listing tests check wrapping in isolation. The readers use the first closing parenthesis even inside angle brackets. Extend `findsLinksAcrossWorkspaceIncludingPreviousLocation` with the exact link shape list emits.

## Plan

1. Reproduce in shared specs and share destination recognition in core. Keep resolution decisions separate. Run scoped suites and repository check.

## Execution log

- [TOOL-112](../work_completed/TOOL-112-review-work-cards.md) reproduced missing incoming references on JVM and Node and truncated outgoing paths on JVM.
