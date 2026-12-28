# TOOL-324 — Identify what slows down short Work Cards queries

**Work card protocol: 8**

## Goal

Help agents choose a fast, reliable launcher for short Work Cards queries. Determine whether process startup, repository work or sandbox diagnostics account for enough cost to change launcher guidance or warrant a targeted fix. RoB owns the decision to invest in a change.

## Flow

1. From an existing checkout, use [Work Cards](../../command-line-tools/work-cards-cli/README.md) to read a known archived goal with `work-cards explain TOOL-308 --section Goal`, then find incoming links with `work-cards references TOOL-308`.
2. Compare installed JVM, Node and available native commands on the same revision and workspace. Include a bounded archive list as a probe for work that scales with history. Record the exact commands, launcher versions and expected answers.
3. Report which path, if any, reduces time to a correct answer, how much setup it costs and whether the recommendation changes in a read-only environment.

## Constraints and acceptance evidence

- Start with the [existing lookup comparison](../work-cards-dogfooding.md#reading-a-card) and ordinary CLI use. Separate one-time installation, first invocation and repeated fresh processes. Record host, cache conditions, elapsed time, output sizes, exit status and stderr separately. Compare a cheap command such as `--version` to estimate launch overhead. It also performs command work.
- Check matching answers, including paths and line numbers. Investigate the JNA warning independently of latency. Identify which command and temporary-directory permissions trigger it where reproducible. Preserve useful diagnostics and sandbox protections.
- Report variation and unavailable comparisons. A single agent session cannot isolate startup cost. A short list may still traverse the entire archive. Keep timing assertions out of routine tests.
- [TOOL-132](TOOL-132-publish-native-macos-clis.md) owns macOS distribution. Distinguish a locally built executable from an installable release. The earlier spike approval covered that trial only. Follow [experiment rules](../context/TESTING.md#tests-and-temporary-experiments) for any proposed harness or rehearsal.

## Plan

1. Identify available equivalent launchers and compare existing evidence with representative command timings. Determine whether an observed difference survives repeat use and outweighs setup cost.
2. Recommend a launcher, a focused implementation change or leaving current guidance alone. Give the evidence, uncertainty and decision to RoB. Any retained behavior change needs a focused TestMints regression example.
3. Ask a second reviewer to check answer equivalence and whether the comparison confounds launcher cost with installation, history traversal or agent reasoning.

## Execution log

- 2026-12-28 — In the [cold-agent spike](../work_completed/TOOL-308-cold-agent-study.md), the ticket task took 17.4 seconds with the CLI available and 17.5 seconds with the skill available. The latter used the JVM CLI, emitted JNA warnings and checked files again. Those totals do not explain where the time went.
