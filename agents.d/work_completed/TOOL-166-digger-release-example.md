# TOOL-166 — Give release analysts a working Digger credit example

**Work card protocol: 6**

## Goal

A reader can identify a tagged window and credit recorded addresses without inventing people or per-story roles. [Assessment](../work_completed/TOOL-158-assess-digger.md) identified the broken selector. Documentation only.

## Flow

1. From the [CLI README](../../command-line-tools/digger-cli/README.md), check full history and expected tags. Run current at the latest matching tag or filter all by exact tag. Check exit and status before selecting exactly one data row.
2. Use the [JSON reference](../../docs/cli-json-schemas.md#digger-cli) for the canonical example. Read authors and ordered storyIds (absent means no matches), count and endpoints. Show the Git range check including trailers and how to recover missing refs. Link the [raw Gradle and Kotlin path](../../tools/digger-plugin/README.md#read-and-write-contributions-in-kotlin).
3. Compare the selected addresses and IDs with Git. Keep text files, stdout, formats and defaults unchanged. Existing scripts using the joined ID can opt into the array.

## Constraints and acceptance evidence

- Reproduce the failing name selector on actual output. README checks cover structure and links to help but never run that query. Replay the documented commands against an annotated release with two IDs, a co-author and a newer untagged commit. Check both CLI modes against Git, exclude the newer credit and distinguish an absent tag, no IDs and a failed command.
- Use the same example for JVM, npm and Linux x64 with local macOS ARM64 where available. Compare raw Gradle output through the supported parser. Verify links and rendering per repository guidance.

## Outcome

The README and JSON reference now share one executable example on the current major. No CLI or schema changes.

## Execution log

- The old `.data.contributors[].name` on JVM current at 5.11.2 exited 5 with “Cannot iterate over null”. The README checks did not execute it. Replayed the replacement directly on local builds at ab84cd4c. No recurring test added for this documentation change.

## Closeout review

- **CLI README → JSON reference.** The [preflight](../../command-line-tools/digger-cli/README.md#credit-a-tagged-release) resolved both annotated release boundaries in a full clone. The [lookup](../../docs/cli-json-schemas.md#credit-a-tagged-release) checks exit, status and exact tag cardinality. JVM, npm package entry point, Linux x64 under Docker and local macOS ARM64 returned the displayed fields with current at 5.11.2 and all at d27a2742. These were local builds, not download checks.
- **JSON reference → Git.** The 5.11.1..5.11.2 log confirmed five commits from 0487590e through 317a81c3, TOOL-134 then TOOL-136 and three addresses including a co-author. JVM current at d27a2742 instead showed TOOL-135 and rob@zegreatrob.com, both absent from the selection. That current lookup and an absent tag in all failed selection. A missing repository failed the command. Tag 5.4.1 retained addresses with an empty ID projection.
- **Raw files → Kotlin.** Parsed Gradle allContributionData output with [ContributionParser.parseContributions](../../tools/digger-plugin/README.md#read-and-write-contributions-in-kotlin) and serialized it with toJsonString. The same six fields matched.
- **Implementation notes.** Reviewed the complete documentation diff and retained command anchors. Checked GFM rendering with Pandoc, IDEA formatting and inspections, and checkMarkdownLinks. No production or test changes.
