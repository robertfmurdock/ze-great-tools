# TOOL-308 — Measure voluntary tool use and cost in fresh agent sessions

**Work card protocol: 8**

## Goal

Give RoB evidence for where to invest in Work Cards, Digger and Tagger. Does an unprompted agent find each tool, choose it and finish correctly with less time or context? A shell command winning is a useful result. RoB decides further investment. Leave MCP out.

## Flow

Freeze representative consumer revisions and answer keys before changing discovery. Ask for an archived goal and its incoming links, credits and ticket IDs for a named release after HEAD moved, and the next version with reasons. Include a simple known-file lookup and a task outside each tool’s scope.

Use fresh sessions with the same task prompt, permissions, project data and policy. Select environments free of unrelated tool hints, including global skills and inherited conversation. Record any contamination and exclude guided sessions from voluntary selection counts.

| Condition | What the agent starts with |
| --- | --- |
| A | Ordinary shell without Tools |
| B | A plus installed tools |
| C | B plus discoverable skills |
| D | C plus an explicit instruction to use the tool, for comparison only |

## Constraints and acceptance evidence

- Report per task and condition the model, host, tool versions, cache state, repeat count, discovery source, invocation, fallback, correctness with citations, calls, elapsed time and total tokens including setup, skill loading, errors and retries. Separate one-time installation from repeat cost. Report unavailable counters and sample limits. Bytes cannot establish tokens.
- Compare C with A for net benefit, B with C for skill uptake and D with voluntary use for missed opportunities. Preserve failures and false activations. Score against independent file, Git and release-policy evidence.
- RoB authorized a bounded one-off trial. Keep its limitations with the results and leave disposable tooling outside the repository.

Related work includes [TOOL-309](TOOL-309-public-skills.md), [TOOL-310](TOOL-310-digger-skill.md) and [TOOL-311](TOOL-311-tagger-skill.md) independently. [TOOL-312](TOOL-312-project-skills.md) covers maintainer setup, [TOOL-313](TOOL-313-task-metadata.md) and [TOOL-317](TOOL-317-gradle-task-discovery.md) cover search surfaces, and [TOOL-314](TOOL-314-cli-first-use.md) covers first use. Measure bounded answers from [TOOL-315](TOOL-315-digger-release-query.md) and [TOOL-316](TOOL-316-bounded-work-card-list.md) when available. None is required to capture today’s baseline.

## Outcome

RoB approved a one-off spike. Keep the skill exports. The most persuasive evidence for making them visible is voluntary selection of Work Cards and Tagger. Digger still competed with familiar Git queries. No consistent token or latency advantage established. No runner, telemetry or spike fixture retained.

## Evidence walkthrough

Fresh ephemeral Codex CLI 0.180.0 sessions, configured gpt-6.3-astra with low effort, no memories, no subagents, web disabled, read-only shell. One observation per cell, warm host with overlapping sessions, different cache hits and background builds. Times include startup, not one-time launcher setup. Input includes cached tokens and repeated host context. Calls count command executions, including grouped shell commands. Wall time, output and tokens are separate observations.

| Task | Condition | Seconds | Input | Cached | Output | Calls | Observed route |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| Ticket | A | 21.5 | 73341 | 62062 | 303 | 4 | search and files |
| Ticket | B | 17.4 | 58761 | 52704 | 255 | 3 | search and files |
| Ticket | C | 17.5 | 61959 | 54558 | 246 | 3 | skill, two CLI queries, search |
| Ticket | D | 19.2 | 62428 | 54873 | 292 | 3 | skill, two CLI queries, search |
| Release | A contaminated | 32.9 | 125728 | 117962 | 537 | 7 | Git and global Tagger |
| Release | B | 40.7 | 165625 | 155889 | 824 | 9 | Git and source |
| Release | C | 26.5 | 77173 | 69873 | 520 | 4 | Git and Tagger skill |
| Release | D | 20.2 | 60005 | 53453 | 371 | 5 | both skills and Git |

- **Ticket** — Asked for the archived ART-7 goal and active Markdown links with path and line. Six synthetic cards, including a plain mention, an outgoing link and ART-70. All four identified the reprint goal and ART-12 and ART-14 on line 5. ART-7 also appears in the examples. Local JVM launchers in C and D produced the right results plus JNA temporary-directory warnings in the read-only sandbox. Both agents checked files again. B had the launcher on PATH. No CLI was requested except in D.
- **Release** — Sparse local copies of Tools at d863f33d with no checked-out instructions, a local upstream, local tag policy and dirty files. Asked for 5.11.2 ticket IDs and author/co-author emails, today's calculated version with reasons and the first LICENSE line. All matched the five-commit Git range from 5.11.1, TOOL-134 and TOOL-136, three identities, 5.29.1-SNAPSHOT due to DIRTY and MIT License. B–D had local Node builds. A found a preinstalled Tagger, so exclude it from shell-only claims. Names were visible in project settings and Git history still exposed Tools sources. Only D invoked Digger. A separate unprompted release-only query with both skills also used Git, correctly, in two commands. Revised the Digger description to name authors and co-authors. Selection with that wording remains unmeasured.
- **Limits** — Observed skill reads and commands, not directory indexing or hidden routing. No clean release baseline, repetitions, independent unrelated-task trial or measurement of installation cost. Every session had the same user-level code search guidance. No requested tool in the cold prompts. Answer quality matters more than invocation count.

**Independent review** — No blind rescore. The main bias risk was counting an available system tool as absent. The command traces exposed that contamination. Replication would require a clean image with audited PATH and matched host settings.

## Execution log

- 2026-12-28 — The earlier Work Cards run had an AGENTS.md hint. RoB wants agents that have received no instruction to use these tools.
- 2026-12-28 — The [section lookup comparison](../work-cards-dogfooding.md#reading-a-card) measured output bytes and elapsed time. It cannot show voluntary selection or total token savings.
