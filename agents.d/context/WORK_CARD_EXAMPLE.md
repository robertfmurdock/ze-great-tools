# TOOL-123 — List unfinished reviews

**Work card protocol: 8**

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
2. Before archiving, answer who checked the change besides its author. The CLI maintainer expects a fresh review, because hiding a request that still needs attention would be easy to miss.

## Execution log

- 2026-12-10: The service already identifies completed reviews. Reuse that status so the CLI does not have to infer completion from comments.

---

## Closeout excerpt

The outcome answers the question from the plan. Either form works.

- **Independent review** — Reviewed. A read-only subagent checked the final diff and found that an unavailable service printed `No pending reviews.` The CLI now exits nonzero, with a test that failed first. Nothing changed after that fix except this card.
- **Independent review** — Not reviewed. The likeliest mistake was hiding a request that still needs attention. The fixture has one excluded request per filter, and removing each filter in turn failed the exact output check.

---

## Investigation variant

If the maintainer first asks whether the service provides enough information, the [investigation](WORK_CHECKLIST.md#investigations) could use these excerpts.

- **Goal** — Reviewers want to avoid reopening finished reviews. Can the CLI identify pending reviews using the service response alone? Update the review service design guide so the CLI maintainer can decide whether to ship a new command.
- **Evidence** — Require correct classification of assigned pending and completed reviews. When the service is unavailable, determine whether the CLI can distinguish that failure from an empty result.
- **Outcome** — Updated the [review service design guide](#review-service-design-guide-excerpt). The service exposes completion status and reports unavailability separately. The [delivery card above](#plan) gives the CLI contributor the filter, the failure behavior and packaged command checks. It leaves adoption with the maintainer.

### Review service design guide excerpt

This illustrates the separate guide the fictional card links at closeout.

For a signed-in reviewer, select open requests assigned to that reviewer and exclude completed reviews. The service returned a completion status for both pending and completed assignments, so the CLI can distinguish them without reading comments. An unavailable service returned no review data. That response cannot tell us whether the reviewer has pending work.
