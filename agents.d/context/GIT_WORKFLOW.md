---
load_when: planning a commit-sized slice, creating commits, pull requests, or analyzing git history
cost: ~1500 tokens
brief: git workflow practices, commit standards
---

# Git Workflow

## Purpose
Standards for git operations: commits, history analysis.

## When To Use
- Planning the next commit
- Creating commits
- Analyzing git history
- resolving conflicts

## Critical Facts

### Commit Creation
- **Every commit must be safe to push to main** — this is the basic test of commit quality
- If you cannot safely push a commit to main, break the work down differently
- Commit exactly the tree that passed `./gradlew check`; never split or backdate work into commits whose state was never checked. When slices pile up uncommitted, commit them together once green, then continue on top
- Don't edit tracked files while a check runs, or the commit won't match what was tested
- NEVER skip hooks, update git config, or force push to main/master
- Always create NEW commits (never amend unless explicitly requested)
- When pre-commit hook fails, commit did NOT happen — fix and create NEW commit
- Stage specific files by name (avoid `git add -A` or `git add .`)
- Local commits for completed, validated changes within the requested scope are authorized by default. Honor any instruction to leave changes uncommitted.
- Exclude secrets: `.env`, `credentials.json`, etc.

### Codex instance name

Use the agent path from the runtime role as the commit attribution instance. When the role says `You are /root, the primary agent`, the instance is `/root`. This matches the repository's signed commit history. Use it without asking the maintainer, even if no separate instance variable is set. A different explicit runtime path takes precedence.

Pair the path with the exact active model identifier for both author and committer. For example, `Codex /root (gpt-6.3-astra)` applies when that model is active. The client name (`codex-tui`) identifies the application. Never infer the active model from previous commits or saved approvals.

### Commit Message Format
**MANDATORY TEMPLATE** — Fill in, do not skip semver marker:
```
[<semver>] <one-line summary> [TOOL-<n>]

<optional 1-2 sentence details>

<Co-author trailers when applicable>
```

Story ID: end the subject with the ID of the work card the commit meaningfully works, for example `[patch] Emit Markdown work card listings [TOOL-90]`. Opening, splitting out, or linking a card does not count, so a commit that only creates a card carries no ID for it. When a commit meaningfully works more than one card, list the primary card first, `[TOOL-<a>] [TOOL-<b>]`; Digger reports every ID, in order of first appearance. Omit the ID when no card covers the work. Digger reads it with the `storyIdRegex` in [`.digger`](../../.digger), which accepts only `TOOL-<n>` so other bracketed tokens, such as `[create-pull-request]`, are not story IDs. It reads the whole message but skips Markdown links such as `[TOOL-12](../work/TOOL-12-foo.md)`, so a body can link cards without tagging the commit.

Semver marker (REQUIRED first character):
- `[major]`: breaking change
- `[minor]`: new backward-compatible functionality
- `[patch]`: bug fix, refactor, build output changes
- `[none]`: docs, work cards, build config (no output impact)

Unpublished modules: a change confined to modules that have never been published is `[none]`, even when it adds a feature, and never more than `[patch]`. Nothing ships, so a higher marker would only wait and inflate the next real release. The commit that first publishes a module carries its bump.

Guidelines:
- Check work card for semver intent and its ID BEFORE drafting message
- Concise summary (why, not what)
- Accurate verbs: `add` = new feature, `update` = enhancement, `fix` = bug fix
- Check `git log` for repository style
- Follow the active attribution and signing instructions. Add a co-author trailer for a collaborator when those instructions call for it. An agent recorded as the author needs no co-author trailer for itself.
- Write the full message to a temporary file, then pass it to `git commit -F` in a separate command call. This preserves message formatting and lets command-prefix approvals match the commit invocation.

### Feedback time

When planning each commit, ask what extra work every contributor and CI will run on each push. If the slice can affect feedback time, carry that question through validation.

- **Plan** — Before choosing a design, estimate the recurring cost of the proposed checks, including waits and repeated setup across scenarios, builds and targets. Compare ways to catch the same regression. Keep expensive integration coverage focused on interactions that require it. If the cost could be substantial, state the tradeoff and how you'll measure it in the slice plan. Change the design or scope now if a cheaper approach gives the same evidence.
- **Measure** — Keep comparable timings from before the change when available. After validation, inspect the affected suite and its slowest, new and changed cases (`time` in Gradle's `build/test-results/<task>/TEST-*.xml`). Include callers of shared fixtures and repeated work across targets. For build changes, check which tasks now run on each push.
- **Compare** — With no baseline, report the new work's absolute cost and compare with nearby cases. Account for startup, parallelism and cache hits. A cached result gives no fresh timing. Repeat a focused measurement if noise could change the decision.
- **Investigate** — Review any test approaching or exceeding one second and groups of faster tests that add comparable delay. One second is a review trigger, with no hard limit. Consider sharing setup, reducing build invocations or testing a decision directly. If a cheaper approach might catch the same regression and is inexpensive to try, measure it and compare coverage. Before committing, explain what the retained cost buys and why the cheaper approach falls short.
- **Act** — Resolve a material slowdown before committing, even when all tests pass. Preserve the regression check while removing avoidable work. If a substantial cost remains necessary, surface the measured impact, what it proves and the cheaper options considered for a maintainer decision before committing. Don't defer the fix to a later push.

### Commit Workflow
1. Parallel: `git status` (never `-uall`), `git diff`, `git log`
2. Check that the diff matches the intended scope and validated tree. Review [feedback time](#feedback-time).
3. Draft message
4. Stage files, commit, verify with `git status`
5. If hook fails: fix and create NEW commit

### History Analysis
- Summaries, contributors, story IDs, version markers: Digger first ([Digger usage](DIGGER_USAGE.md))
- Exact commits: `git log --oneline <range>`
- Modified files: `git diff <range> --name-only`
- Use exact SHAs

## Constraints
- Obtain explicit user permission for each push, including retries. Commit authorization does not authorize a push.
- No `-i` flag (interactive not supported)
- No `--no-edit` with `git rebase`
- No empty commits
- Quote paths with spaces
- Avoid prepending `cd` to git commands

## Key Files
- `.github/workflows/*.yml` — CI/CD workflows
- `agents.d/work/` — work cards defining commit scope

## Decisions
- NEW commits over amending (preserves work)
- Specific file staging over bulk add (avoids secrets)
- `gh` CLI for GitHub operations

## Common Mistakes
- **Forgetting semver marker at start of commit message**
- Forgetting the `[TOOL-<n>]` story ID when a card covers the work
- **Pushing without explicit permission for that push**
- `git add -A` committing sensitive files
- Amending after failed hook (destroys previous commit)
- Skipping hooks without permission
- Forgetting co-author line
- Using `-uall` with `git status`
