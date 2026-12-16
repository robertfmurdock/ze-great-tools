# TOOL-115 — Reduce Work Cards CLI test turnaround

**Work card protocol: 5**

## Goal

Shorten the JVM CLI test path while keeping shared behavior coverage and real distribution checks on JVM and Node.

## Flow

Gradle prepares each distribution and runs shared scenarios through the CLI. Measure how much time repeated process launches add. Keep installed launchers for process, stream, working directory, package metadata and argument handling contracts.

## Constraints and acceptance evidence

Compare repeated warm Gradle profiles with the same tasks, machine and test selection before and after. Report elapsed task and build times, discovery and any change in isolation. Verify that broken launchers and ignored settings still fail checks. Avoid timing assertions.

## Plan

1. Compare bounded JVM test forks with the baseline. Check resource cost and fixture isolation. If insufficient, assess exercising ordinary parsing in-process while preserving platform parity and explicit packaged coverage.
2. Keep only a repeatable improvement that passes repository check. Otherwise record the tradeoff.

## Execution log

- [TOOL-112](../work_completed/TOOL-112-review-work-cards.md) measured 53.65 seconds in JVM CLI tests during a 54.38 second parallel run.
