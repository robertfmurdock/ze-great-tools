# TOOL-99 — Show a repository's example work card

**Work card protocol: 5**

## Goal

Let a caller request an example of the current repository's work card structure, including how to find its governing process. Keep the mechanism useful for repositories with different processes and avoid treating this repository's process as a universal schema.

## Flow

1. A caller asks the core, CLI, or Gradle plugin for an example in a workspace. Today there is no example-card command; this repository's process is described in the [work card protocol](../context/WORK_CHECKLIST.md).
2. Shared behavior finds a repository-owned example or other deliberately chosen source and returns useful example content through either adapter. A repository without an example receives a clear, documented outcome.

## Constraints and acceptance evidence

- Before implementation, compare simple repository-owned sources and configuration, including how another repository supplies its own example and how the example stays aligned with its guidance. Record the chosen design and maintenance tradeoff; avoid duplicating process rules or introducing a mandatory schema.
- Demonstrate this repository's example and a different repository's configuration, plus the unconfigured case. Distinguish the tool's known structure from the repository's process and avoid presenting inference as a universal requirement.
- Demonstrate equivalent caller behavior and consequential failures through shared tests and both adapters. Document the interfaces and run the repository check. Apply [tool design](../context/TOOL_DESIGN.md).
- This card can proceed independently of the [cross-feature design review](../work_completed/TOOL-94-work-card-design-review.md) and other feature cards. Use decisions or code already landed when playing it.

Design review: Prefer an explicitly configured workspace-relative repository-owned file over inferring a template from an arbitrary existing card or embedding this repository’s protocol in the tool. The file can link to its governing process and be maintained alongside it; define missing configuration versus a configured missing file separately. Compare this with a conventional default path before choosing. Expose equivalent configuration via Gradle extension and CLI flag/settings file, with the CLI flag overriding settings; do not require field filters or section reads to show the example.

## Plan

1. Current owner: the agent picking up this card. Examine sources and configuration, choose the smallest approach, and record the reasoning.
2. Deliver and verify the independently useful example command through core and both adapters, including repository-specific and unconfigured behavior.

## Execution log

- 2026-12-11: Split from TOOL-94 to make repository examples independently deliverable. The maintainer requested a simple example of the known card structure while keeping tool and repository process distinct.
