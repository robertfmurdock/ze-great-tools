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
- [TOOL-132](../work/TOOL-132-publish-native-macos-clis.md) owns macOS distribution. Distinguish a locally built executable from an installable release. The earlier spike approval covered that trial only. Follow [experiment rules](../context/TESTING.md#tests-and-temporary-experiments) for any proposed harness or rehearsal.

## Outcome

RoB chose to keep the current guidance and close the investigation on 2026-12-28 after reviewing the paired results. No launcher change or timing gate. Revisit if normal use reproduces the warning or installation dominates repeated queries.

**Recommendation** — Keep the [existing guidance](../../command-line-tools/work-cards-cli/README.md). Where the project allows either installed launcher, use Node for repeated short queries. Keep using the JVM where it is already configured. For a goal plus incoming links, Node saved about 0.53 s per pair in repeats and 0.84 s on the first observation. A switch for one lookup pair would have to cost less than that saving. This does not establish an agent-level speedup. The [portable skill](../../skills/work-cards/SKILL.md) respects project choices.

## Evidence walkthrough

With workspace `b4cc7ed3` on macOS 27.3.1 arm64, each [local distribution](../../command-line-tools/work-cards-cli/build.gradle.kts) reported `work-cards version unspecified`. The installed JVM CLI and core JARs, Node entry module and native binary matched their local build outputs by SHA-256. Gradle confirmed `installJvmDist`, `installNodeCli`, `linkReleaseExecutableMacosArm64` and `nativeZip` up to date for this checkout. The binaries do not identify their Git revision. No download, installation, Gradle or npx invocation was needed during timing. Installation cost was unmeasured. Paths below are relative to `command-line-tools/work-cards-cli/build/`.

- JVM — `install/work-cards/bin/work-cards` with `JAVA_HOME` set to Corretto 21.0.1.
- Node — `node-consumer/node_modules/.bin/work-cards` with Node 26.15.1.
- Native — `installed native é/work-cards` extracted from a local arm64 release build. [TOOL-132](../work/TOOL-132-publish-native-macos-clis.md) covers making this available to macOS consumers.

Each cell gives first observation / range of three repeats in seconds from `/usr/bin/time -p` at the repository root. Each invocation started a new process. First pass ran goal, references, list and version in that order. Repeats ran version first with stdout piped to `wc -c`. Shared host and filesystem caches, no cache reset. A displayed 0.00 is below the reporting precision.

| Arguments | JVM | Node | Native | stdout bytes |
| --- | ---: | ---: | ---: | ---: |
| `explain TOOL-308 --section Goal` | 0.60 / 0.32–0.34 | 0.12 / 0.10–0.11 | 0.02 / 0.01 | 363 |
| `references TOOL-308` | 0.54 / 0.48–0.50 | 0.18 / 0.18–0.19 | 0.14 / 0.14–0.15 | 543 |
| `list --status=archived --sort=entered --limit=2` | 0.52 / 0.42–0.46 | 0.19 / 0.19–0.20 | 0.09 / 0.09 | 444 |
| `--version` | 0.28 / 0.27–0.29 | 0.10 / 0.09–0.10 | 0.00 / 0.00 | 31 |

Summing goal and reference times in corresponding repeat order gave JVM 0.82, 0.83, 0.82 s, Node 0.30, 0.29, 0.29 s and native 0.15, 0.15, 0.16 s. First observations totaled 1.14, 0.30 and 0.16 s respectively. The prior 3.32 s Gradle observation used a different card and launcher.

All launchers exited 0 without CLI stderr. SHA-256 matched across launchers for each report. The goal quoted lines 5–8 of the archived card. Incoming links matched five source locations at that revision, including the original line 30 here, lines 50 and 72 in the dogfooding log and line 24 in each of TOOL-310 and TOOL-311. The list showed TOOL-308 and TOOL-309 out of 314 archived cards.

**Interpretation** — The JVM and Node goal timings are close to their respective version timings, consistent with a substantial fixed cost. Version includes command work. References took longer even on native and limiting history output did not make a list as cheap as reading one goal. These totals cannot apportion time between initialization, files, Git and report generation.

**Sandbox** — The earlier JNA diagnostic did not recur. The JVM distribution includes Mordant 3.1.1 and JNA 5.19.1. Here `/var/tmp` and `~/Library/Caches/JNA/temp` failed the writable check, while `java.io.tmpdir` pointed at writable `$TMPDIR`. The installed JNA's `Native.getTempDir` can fall back to that directory. No fully read-only run or evidence isolated a triggering command. Preserve diagnostics and permissions. Prefer an already configured Node launcher if a JVM warning gets in the way.

## Review

**Independent review** — The review agent checked the goal, all five references, archive count and guidance. It flagged cost attribution and build provenance. We separated first observations from paired repeats and checked Gradle outputs. The reviewer did not repeat the measurements. Exact duration and token usage were unavailable.

## Execution log

- 2026-12-28 — In the [cold-agent spike](../work_completed/TOOL-308-cold-agent-study.md), the ticket task took 17.4 seconds using search and files despite CLI availability and 17.5 seconds with the skill available. The latter used the JVM CLI, emitted JNA warnings and checked files again. Those totals do not explain where the time went.
