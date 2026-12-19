# TOOL-123 — List unfinished reviews

**Work card protocol: 5**

This fictional card illustrates the [work card protocol](WORK_CHECKLIST.md) in
`agents.d/context/WORK_CHECKLIST.md`.

## Goal

Let a reviewer see which pull requests still need their attention without opening each one.

## Flow

1. The reviewer runs `reviews pending`. Today, `reviews list` shows all requests.
2. The CLI asks the review service for open requests assigned to the signed-in reviewer.
3. The service excludes requests already reviewed and returns the remaining titles and URLs.
4. The CLI prints one title and URL per line, or `No pending reviews.` when the list is empty.

## Constraints and acceptance evidence

- Run the packaged command with three open requests. Assign a pending and a completed request to the reviewer and leave another pending request unassigned. Expect exactly the assigned pending request's title and URL. Each excluded request exercises one filter independently.
- Verify that an empty result succeeds and an unavailable service produces a nonzero exit with a diagnostic.
- Keep the existing `reviews list` output unchanged.

## Plan

1. The CLI maintainer will add the query and command together, then verify the packaged output against the fixture.

## Execution log

- 2026-12-10: The service already identifies completed reviews. Reuse that status so the CLI does not have to infer completion from comments.
