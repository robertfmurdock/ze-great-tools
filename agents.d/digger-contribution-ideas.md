# Digger contribution reporting ideas

## Direction from RoB after [TOOL-158](work_completed/TOOL-158-assess-digger.md)

Anchor a rollup on each contribution. Describe the increment made in that contribution, who helped and how. A story can span contributions and one contribution can advance several stories. References may lead to Work Cards, an external tracker or nowhere accessible to the reader. Reporting must work independently of card state, location and lifecycle. Teams remain free to close, reopen and revise work whenever accurate.

For example, one contribution might document a migration for story A and add a preview for B. The next might withdraw the preview and fix a migration example. Reopening A later changes neither account. A reviewer who caught the migration issue deserves credit for that help without being credited for the preview. A report grouped by story could show both increments while counting each contribution once in the overall total.

[TOOL-168](work_completed/TOOL-168-digger-contribution-impact.md) asks what evidence can keep those accounts attached to the right work. The following possibilities are open. No capture mechanism, storage format, tracker integration or release gate has been chosen.

## Where could the account come from?

- **During the work** — authors record impact or thanks alongside a commit. Context is fresh, but squashes, reversals and several commits describing one change complicate the final account.
- **While reviewing a contribution** — Digger shows the pending changes and recorded addresses. A reviewer explains the combined effect and adds missing acknowledgements. What needs another look if more commits arrive?
- **After delivery** — a teammate corrects a missed credit without rewriting Git history. Can readers distinguish the original account from a later correction and see who supplied it?
- **Without new tooling** — try a shared document keyed to the contribution. A card or external discussion could supply supporting context when available. Avoid requiring a new field at card closure.

## What might a reader do?

- Ask what changed and who helped, then inspect evidence for a surprising claim. Keep Git identities, explicit acknowledgements and evidence of actual publication distinguishable. An address alone establishes neither a person's role nor permission to publish it.
- Rehearse a release explanation with a partner who flags unsupported claims and prompts for invisible work, such as testing or a design decision that avoided unnecessary changes.
- Pause a short release tour on a change to see its impact, demo and credits. This would need material beyond Git history.

The [dogfooding log](digger-dogfooding.md) includes related requests for commit lists and explicit ranges. Neither is assumed necessary to try these ideas.
