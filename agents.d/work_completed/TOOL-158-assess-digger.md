# TOOL-158 — Assess Digger for the January major release

**Work card protocol: 6**

## Goal

A teammate wants to understand what work went into a software release and who contributed, so they can explain it and give credit accurately.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Pass 1 — Imagine

Start a fresh subagent with no inherited conversation (`fork_turns="none"`). Send only the quoted brief below. Omit the title, card, repository context and your own suggestions.

> A teammate wants to understand what work went into a software release and who contributed, so they can explain it and give credit accurately.
>
> Use only this brief. No tools, research or file access. Challenge the premise if you like. Dream up a few genuinely different experiences, including one where the job disappears or no dedicated tool exists. Show what the person does and sees. Which is most exciting? Which is simplest? Feel free to invent possibilities. Label assumptions about people and avoid claims about existing products. Keep it short.

Record the initial ideas in the execution log before evaluating them. Keep the original framing visible even if the investigation changes your mind.

## Pass 2 — Investigate

Use evidence already at hand, like repository examples, CI workflows, tests and documented commitments. No user testing needed. Where visibility ends, label your assumptions and keep going. A missing example here tells us little about outside users.

Compare the sketches with today’s experience. Where does work disappear, and where does it move to another person or into the implementation? Keep promising ideas that are impractical today with a note on what would have to change. Only recommendations go to implementation cards.

Treat these questions as optional leads. Can a release analyst recover the right stories and contributors without learning several data shapes? What if a release analyst could ask “Which stories shipped, and who helped?” without ever opening a contribution file? How would they check a surprising answer?

## Flow

Run `digger current-contribution-data . --format=json`. Extract `data`, parse with `ContributionParser.parseContribution` and inspect `storyIds`. Compare [Gradle](../../tools/digger-plugin/README.md) `currentContributionData` output and extension results. Follow all-history output through `parseContributions`, `Contribution` and both `toJsonString()` writers on Kotlin/JVM and JS.

## Constraints and acceptance evidence

Apply all [TOOL-155 assessment criteria](../work_completed/TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence) to this workflow. Treat these leads as questions.

- Compare a consumer filtering tagged contributions with a direct Git range query. Try HEAD at a tag, multiple IDs, an older `storyId` file and missing history. Where would removing the envelope or a conversion lose error information or silently change attribution? Show how a reader distinguishes no data from a bad range.
- Trace one boundary choice through `gitHead`, current and all-history tasks, [CLI commands](../../command-line-tools/digger-cli/README.md), generated settings and editor schema. Compare Tagger’s tag selection and the cost of Git subprocesses. Check whether either tool can spare the caller a second traversal without equating different ranges.
- Compare Gradle/JVM with JVM, npm/Node and Linux x64 CLI behavior. Include local macOS ARM64 where applicable and distinguish it from public downloads. Trace one decision and its scenarios through common Kotlin and platform adapters. Read a representative test and show how its setup and assertions expose or obscure the caller’s risk.

## Outcome

**Least certain** is whether analysts commonly work from shallow clones or need story-specific credit. CI fetches full history. No outside usage or tolerance for extra Git calls was measured. Frequent manual reconciliation would favor richer evidence. A silent-stderr dependency or negligible shallow use would favor guidance alone. RoB retains all decisions.

1. [Fix the release example](../work/TOOL-166-digger-release-example.md) — high immediate benefit, removes a reproducibly broken translation and reduces miscredit risk. Small documentation effort, no migration.
2. [Warn on shallow history](../work/TOOL-167-digger-shallow-history.md) — high consequence for affected teams, uncertain reach. Removes a manual shallow check but adds a probe and diagnostic across adapters. Moderate effort, unchanged payloads, potential log consumers affected.

Keep the formats and tag policies for January. No removal savings assumed. Reconsider the deprecated model getter only with shipped migration evidence and a decision in [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Execution log

### 2026-12-20 · Pass 1, independent sketches before investigation

The fresh agent assumed the speaker cares about invisible work as well as a credible story.

- **Release premiere** (most exciting) — pause a two-minute tour to see proposal, implementation, testing and decision credits with evidence.
- **Rehearsal partner** — name the audience, check a draft together, ask who caught the migration problem and produce speaker notes.
- **Credits happen as work happens** (simplest) — at completion, write impact and thanks in a shared document. The announcement assembles itself. Give teammates a correction pass or omissions persist.

### Pass 2 · What can I say about 5.11.2?

Local b204f148, JVM distribution. Current at HEAD reported **56 commits, 23 IDs, three addresses**, starting after 5.11.2. Calling this the release would credit later work. For example 03a7dd35 carries TOOL-137, 138 and 139 together. The [repository pattern](../../.digger) scans bodies too, excluding Markdown links. The default restricts matching to subjects. A mention alone cannot prove delivery.

Skip opening a file. After checking checkout depth and tags, capture successful stdout from `digger all-contribution-data . --format=json` and apply this filter with jq -e:

```jq
if .status != "success" then error(.error // "report failed")
else [.data[] | select(.tagName == "5.11.2")] |
  if length == 1 then .[0] | {firstCommit,lastCommit,commitCount,authors,storyIds:(.storyIds // [])}
  else error("check release tags and history") end
end
```

- Of 622 rows, the release had five commits (0487590e through 317a81c3), TOOL-134 then TOOL-136 and three email addresses. JVM and local npm package entry point on Node returned that same window with current at tagged HEAD in a full clone. The CLI README's contributors[].name query on that row failed with “Cannot iterate over null”.
- `git log 5.11.1..5.11.2 --format='%h %ae %ce %B'` lets a reviewer check inclusion and trailers directly. 317a81c3 has the GitHub noreply author and rob@continuousexcellence.io committer, no ID. 0487590e records Codex and RoB's co-author trailer for TOOL-134. The aggregate cannot assign every address to each story or collapse identities. One ID came from recording a quota issue. [Actual Linux delivery](TOOL-134-linux-native-clis.md) includes earlier work from a partial release. Choose the previous successful delivery for the artifact in question before claiming what shipped.
- Equal endpoints gave a valid empty Git log (exit 0). In a depth-one clone at the identical tip, the previous ref was missing (exit 128). Current still succeeded with count one, no IDs and no Codex. Fetch history and tags, confirm both endpoints, rerun. Missing rows may reflect filtering. An empty ID list only means no matches in visible messages. An invalid JVM `--tag-regex='['` exited 1 with a diagnostic, so check exit before parsing even with JSON requested.
- After the proposed changes a reader sees the correct addresses directly and, on shallow clones, a reason to distrust the result before sharing. Human review still matters. Credits at completion avoid retrospective inference but move maintenance to authors and require linking notes to delivered versions. A rehearsal partner could flag mismatched claims given trusted release records and reviewer time. A premiere needs demos, role evidence and consent. Git lacks those inputs. None warrants a new Digger interface on this evidence.

### Component map and evidence walkthrough

1. **Select the window.** [Gradle](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/DiggerPlugin.kt) runs untracked gitHead to write the SHA as input to both live tasks. It cannot freeze tags. The [extension](../../tools/digger-plugin/src/main/kotlin/com/zegreatrob/tools/digger/DiggerExtension.kt) returns models directly. Tasks serialize to build/digger/{current,all}.json or export to GITHUB_ENV when enabled and available. [CI](../../.github/workflows/main.yml) hands current.json to Coupling. Breaking raw files imposes a real integration cost. The [CLI](../../command-line-tools/digger-cli/src/commonMain/kotlin/com/zegreatrob/tools/digger/cli) writes currentContributionData.json or allContributionData.json by default. JSON mode parses the serialized payload into a JSON element for status/data. Dropping that wrapper loses the status contract. ErrorResponse defines code/error but the bad regex probe produced no such envelope.
2. **Resolve tags.** Both CLI commands accept --tag-regex and Gradle accepts tagRegex. Explicit values override [.digger then shared settings](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/DiggerConfig.kt). .tagger contributes commit conventions only. Generated defaults and [editor schema](../../schemas/digger.schema.json) agree on .* . [DiggerCore](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) matches whole names in descending tagger date. Current traced three commands (HEAD, tags, log). Latest at HEAD selects the preceding boundary. Otherwise the latest divides pending work. A newer unrelated tag can mislead current. Lightweight tags lack the peeled object ID used here.
3. **Reuse history carefully.** [All](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/AllContributionCommits.kt) deduplicates targets, ignores ones outside the log and drops empty ranges. Without usable tags it follows left parents while current reads the full log. Here tags plus full log plus one fallback range served all 622 rows. Use that result once for multiple named releases. [TOOL-133](TOOL-133-digger-full-history-git-calls.md) measured 619 calls before optimization and exposed changed merge ordering when filtering alone. [Tagger](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/ChangeType.kt) normally checks status, describes a reachable annotated tag and reads changes since it, empty at that tag. Reusing its result would erase the completed release. [TOOL-165](../work/TOOL-165-tagger-revision.md) addresses revision identity separately.
4. **Read and preserve credit.** [Aggregation](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/Contribution.kt) sorts distinct lowercased author, committer and co-author emails independently of IDs deduplicated in reversed log order. [Kotlin format](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt) maps one nullable object or an array to Contribution models. On JVM, parsed current data equaled the first all row and both writers round-tripped the respective results. Gradle current.json agreed on endpoints, count, IDs and addresses. Removing storyIds from current still parsed identically. Nonempty arrays win, otherwise the reader splits storyId on comma-space. An old custom ID containing that delimiter is ambiguous. Both writers omit empty IDs. Dropping the conversion could lose legacy credit.
5. **Test sensitivity.** [CurrentContributionTestSpec](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) currentContributionDataWillIncludeMostRecentTagRangeWhenHeadIsTagged puts distinct co-authors before and after earlier, tags now and compares exact addresses. Selecting an empty range loses Third and Fourth, including older work adds First and Second. Fixture addresses obscure which commit owns each. Before/inside addresses would express exclusion directly. [Parser tests](../../tools-tests/digger-json-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/json/ContributionParserTest.kt) passed on JVM and JS Node. outputWithoutStoryIdsReadsThemFromTheJoinedStoryId removes the array and checks both ordered IDs, catching lost fallback. A literal old file would isolate historical spelling from writer changes. The companion raw-field assertion independently pins the delimiter.
6. **Platform limits.** [NativeDistributionTest](../../command-line-tools/digger-cli/src/jvmTest/kotlin/com/zegreatrob/tools/digger/cli/NativeDistributionTest.kt) allContributionsKeepTheNewStorySeparateFromTheTaggedRelease compares JVM and native and explicitly checks TOOL-130 only in the untagged row. Keep selection and scenarios common. [Git execution](../../tools/git-adapter/src) varies by JVM ProcessBuilder, Node spawnSync and native process handling. Linux even needed distinct regex capture for a breaking footer after a co-author. [TOOL-134](TOOL-134-linux-native-clis.md) records public Linux x64 downloads and version checks, [TOOL-130](TOOL-130-native-cli-distributions.md) local macOS ARM64 archives. No native rerun or published npm verification here.

Whole-card review from fbb8db10 through the working diff retained the independent sketches, checked the simpler Git-only path (manual ID and credit normalization), and separated documentation from runtime advice. No production or test changes. No adoption decision.
