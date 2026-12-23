# TOOL-285 — Reduce Git process launches in shared repository fixtures

**Work card protocol: 7**

## Goal

Contributors running shared Tagger and Digger scenarios get faster feedback while retaining real Git behavior, independent working directories and the same adapter coverage.

## Flow

The [Tagger convention scenarios](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionConventionFileTestSpec.kt) arrange history through [GitHelper](../../tools/git-test/src/commonMain/kotlin/com/zegreatrob/tools/test/git/GitHelper.kt). Initialization reads back commits, checks branch state and normally sets up a remote. Each adapter then exercises the command against that repository. Reduce setup operations whose results the caller discards.

## Constraints and acceptance evidence

- Compare Git operations for identical fixture histories and repeat representative warm JVM and Node suites with the same filters and concurrency. Record timings and case counts. Separate setup savings from compiler and TestKit work.
- Preserve commit and tag identities visible to assertions, branch behavior under different Git defaults, upstream tracking, detached heads, explicit remote pushes and isolation from user configuration. Keep shared helper contracts for callers that use returned refs.

## Plan

1. Trace initialization for a multi-commit version case and a remote push case. Remove redundant commit lookups during setup and repeated branch queries where the state is known. Verify both paths.
2. For remaining costly remote setup, identify scenarios whose behavior is independent of an upstream. Use the existing no-remote option only where equivalent and remeasure across consumers.

## Execution log

- 2026-12-23 — The two CalculateVersion command classes took about 31 seconds on JVM and 27 seconds on Node during a concurrent rerun. These totals include exercising the CLI. The setup share remains unmeasured.
