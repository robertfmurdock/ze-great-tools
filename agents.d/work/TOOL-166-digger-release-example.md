# TOOL-166 — Give release analysts a working Digger credit example

**Work card protocol: 6**

## Goal

A reader can identify a tagged window and credit recorded addresses without inventing people or per-story roles. [Assessment](../work_completed/TOOL-158-assess-digger.md) advice pending RoB's priority decision. Documentation only.

## Flow

1. From the [CLI README](../../command-line-tools/digger-cli/README.md), check full history and expected tags. Run current at the latest matching tag or filter all by exact tag. Check exit and status before selecting exactly one data row.
2. Use the [JSON reference](../../docs/cli-json-schemas.md#digger-cli) for the canonical example. Read authors and ordered storyIds (absent means no matches), count and endpoints. Show the Git range check including trailers and how to recover missing refs. Link the [raw Gradle and Kotlin path](../../tools/digger-plugin/README.md#read-and-write-contributions-in-kotlin).
3. Replace fictitious contributors/commits and name selectors. Keep text files, stdout, formats and defaults unchanged. Existing scripts using the joined ID can opt into the array.

## Constraints and acceptance evidence

- Reproduce the failing name selector on actual output. README checks cover structure and links to help but never run that query. Replay the documented commands against an annotated release with two IDs, a co-author and a newer untagged commit. Check both CLI modes against Git, exclude the newer credit and distinguish an absent tag, no IDs and a failed command.
- Use the same example for JVM, npm and Linux x64 with local macOS ARM64 where available. Compare raw Gradle output through the supported parser. Verify links and rendering per repository guidance.

## Plan

1. Deliver the corrected example and reference together on the current major. No deprecations.
