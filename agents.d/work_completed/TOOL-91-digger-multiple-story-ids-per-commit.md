# TOOL-91 — Read every story ID in a Digger commit message

**Work card protocol: 5**

## Goal

A commit can legitimately work more than one story, for example a change that delivers one card and advances another, `[patch] … [TOOL-<a>] [TOOL-<b>]`. Make Digger report every story ID that matches in each commit message, not only the first, for both contribution commands and the Gradle plugin. Settle the open decisions below before changing behavior. Compatibility expectations for the library API and JSON output are part of those decisions.

## Flow

1. A caller runs `digger current-contribution-data` or `all-contribution-data`, or the Gradle `currentContributionData` or `allContributionData` task. Settings come from options, the extension, or convention files such as this repo's [`.digger`](../../.digger). An unset `storyIdRegex` resolves to `MessageDigger.Defaults.storyIdRegex`.
2. [`MessageDigger.digIntoMessage`](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt) collects every `StoryId` token, deduped in message order, into `MessageDigResult.storyIds`. The default pattern's `(?<!\n[^\n]{0,100000})` lookbehind confines it to the subject, while a replaced pattern scans the whole message.
3. [`contribution`](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/Contribution.kt) passes each commit's list through `CommitInspectionResult`. `mergedStoryIds` walks the newest-first commits in reverse and dedupes, which gives first-appearance order from the oldest commit.
4. The [model](../../tools/digger-model/src/commonMain/kotlin/com/zegreatrob/tools/digger/model/Contribution.kt) carries `storyIds`, with a deprecated joined `storyId` getter. [`ContributionDataJson`](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt) writes both `storyIds` and the joined `storyId`, and reads older output by splitting `storyId`. The CLI and the Gradle tasks emit that JSON.

## Open decisions

Resolve these with the maintainer and record each outcome in the Execution Log before writing tests.

1. **The default pattern scans the whole message.** The default `\[(?<storyId>.*?)\]` matches any bracketed text in the subject or body. With only the first match kept, a stray bracket rarely mattered. With every match kept, Markdown link text (`[docs](url)`), checklist markers (`[x]`), and bot tokens (`[create-pull-request]`) in bodies would all become story IDs. Options:
   - keep whole-message scanning for every pattern;
   - limit the default pattern to the subject;
   - add a scope setting, like `versionRegexScope`;
   - change only custom-pattern behavior.

   Maintainer's proposed direction: read story IDs only from the subject by default, because a body that mentions other cards is reasonable and should not tag the commit with them. Single-line messages make up the core story ID tests in `MessageDiggerTest`. Two adapter scenarios in `CurrentContributionTestSpec` deliberately make body story IDs a contract, though. `semverComesFromCommitSubjectWhileStoryIdMayComeFromBody` (added in `d998fe39`) expects `TICKET-80` from a default-settings body. `sharedConventionalConfigRecognizesBreakingFooterAndKeepsMetadata` (added in `fe4d54fb`) expects `TICKET-85` from a Conventional Commits body, where references normally live. The [Digger guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md) documents whole-message extraction. A subject-only default is therefore `[major]`. One candidate keeps those flows working: a story ID scope setting modelled on `versionRegexScope`, which the shared Conventional Commits configuration sets to the full message.

   Counterpoint, also from the maintainer: with a specific pattern such as this repo's `\[(?<storyId>TOOL-[0-9]+)\]`, writing a card's capture syntax in a body is user error. A plain mention, `TOOL-12`, does not match, so whole-message scanning can stay. That argument does not cover the permissive default, where ordinary body text such as `[docs](url)` or `[x]` matches. The remaining question is whether the default changes (stricter pattern or subject scope), or whether the docs steer users who want multiple IDs toward a specific pattern.

   The user-error argument has its own gap: a Markdown link to a card, `[TOOL-12](../work/TOOL-12-foo.md)`, contains the capture syntax. Cards in this repo link to each other that way, so commit bodies written in the same style are ordinary text, not misuse. A pattern-level guard handles it without changing Digger: `\[(?<storyId>TOOL-[0-9]+)\](?!\()`, which skips a bracket followed by a link target. Decide whether that guard belongs in this repo's `.digger`, in the documented examples, or in a stricter default. A subject-only scope would sidestep it entirely.

   **Decided:** only the built-in default pattern reads the subject. A custom `storyIdRegex` keeps scanning the whole message. Consequences to carry into implementation:
   - This is `[major]`: default-settings users with story IDs in bodies stop getting them.
   - Scenarios whose expectations change: `semverComesFromCommitSubjectWhileStoryIdMayComeFromBody` (default pattern, body `[TICKET-80]`) and `MessageDiggerTest.fullMessageVersionAnchorsUseTheSameFlagsForMetadata` (default pattern, body `[major]` read as a story). `sharedConventionalConfigRecognizesBreakingFooterAndKeepsMetadata` also uses the default pattern, through [`conventionalCommitConfig`](../../tools/git-test/src/commonMain/kotlin/com/zegreatrob/tools/test/git/ConventionalCommitFixture.kt), and expects `TICKET-85` from the body. **Decided:** that test fixture gains its own whole-message `storyIdRegex` (for example `\[(?<storyId>TICKET-[0-9]+)\]`), so the scenario keeps body references and also covers custom-pattern whole-message scanning.
   - **Decided:** the subject restriction lives in the default pattern, not in code. `MessageDigger` gets no special case, so the CLI, Gradle, and convention files all behave the same way automatically. A caller who explicitly sets the old pattern `\[(?<storyId>.*?)\]` keeps whole-message scanning. The default is `(?<!\n[^\n]{0,100000})\[(?<storyId>.*?)\]`. Traps: the unbounded form `(?<![\s\S]*\n[\s\S]*)` compiles on the JVM but still matches body brackets, while JS handles it correctly. The bounded form `(?<!\n[\s\S]{0,100000})` is correct but took 36 s on a 98 KB message on the JVM, while `[^\n]` took 57 ms there and 1 ms on Node. Default-pattern tests must run on both targets (digger-core `commonTest`). Document the lookbehind idiom so custom patterns can opt into subject-only.
   - This repo's `.digger` sets a custom pattern, so it keeps scanning bodies and still matches Markdown card links. Add the `(?!\()` guard to `.digger` separately; it does not depend on this card.
   - Update the [Digger guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md) line "story IDs, ease, and co-authors come from the whole message".
2. **The output shape for several IDs.** The contribution `storyId` is already a comma-joined string when several commits carry different IDs. Consumers following the [JSON schema docs](../../docs/cli-json-schemas.md) read it as a single value (`jq -r '.data.storyId'`). Options:
   - keep the joined string only;
   - add a `storyIds` array beside it;
   - replace it with an array, which breaks consumers.

   **Decided:** keep the joined `storyId` string and add a `storyIds` array beside it in the model and JSON.
3. **Order.** `mergedStoryIds` sorts lexically, so `TOOL-10` comes before `TOOL-9`, and the primary-card-first convention in [Git workflow](../context/GIT_WORKFLOW.md) is lost. Options:
   - lexical order;
   - natural (numeric-aware) order;
   - order of first appearance across the contribution.

   **Decided:** first appearance, deduped on first sighting. Within a commit, use message order. Across commits, use chronological order (oldest first), so the card a contribution started on leads. Commits reach `contribution` newest first, so the merge iterates them in reverse.
4. **One bracket holding several IDs.** For `[TOOL-1, TOOL-2]` or `[TOOL-1][TOOL-2]`, decide whether Digger should split a single capture on a separator or leave that to the configured pattern.

   **Decided:** leave it to the pattern. One match gives one ID. `[TOOL-1][TOOL-2]` works once every match is kept.
5. **Library API compatibility.** `MessageDigResult.storyId` and the model and JSON `storyId` fields are public in library modules. Decide whether to add a list beside each and deprecate the single value per the [code style playbook](../context/PLAYBOOK_CODE_STYLE.md), or to change the type. This decision sets the semver marker.

   **Decided:** add `storyIds: List<String>` beside each single-value field and deprecate the single value. The release is `[major]` anyway because of decision 1.
6. **Ease.** `ease` also keeps only the first match per commit. Keeping it out of scope is the default unless the maintainer wants the same treatment.

   **Decided:** out of scope. Ease stays first-match.

## Constraints and acceptance evidence

- `MessageDiggerTest.multipleStoryPrefersFirst` currently asserts that only the first of several story IDs is kept. Replace it with the new contract rather than leaving both.
- Core `MessageDigger` tests show every matching ID returned from a message with two or more IDs, deduped within the commit, in the decided order. Existing single-ID, no-ID, and semver-before-story-ID precedence cases still pass.
- Contribution-level tests show the merged result for a window where one commit carries two IDs and another commit repeats one of them. The test checks the decided output shape and order.
- CLI and Gradle plugin output agree for the same repository. Existing shared CLI and plugin test specs carry this if they cover story IDs; otherwise add one scenario to each.
- The outcome of decision 1 has a test. For example, under the default pattern, a commit body containing `[docs](url)` must produce the decided story IDs.
- Update the [Digger guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md), [JSON schema docs](../../docs/cli-json-schemas.md), [plugin README](../../tools/digger-plugin/README.md), and the published convention schemas if a setting is added.
- Dogfood on this repository: a contribution whose commit carries two story IDs reports both. Use a real multi-card commit if one exists by then, otherwise a throwaway probe commit. Then update the [dogfooding log](../digger-dogfooding.md#story-ids-in-a-contribution) entry and the "only the first ID" note in [Git workflow](../context/GIT_WORKFLOW.md).
- `./gradlew check -q --console=plain` validates the change.

## Outcome

Digger reports every story ID in each commit, for both contribution commands and both Gradle tasks. They appear as a `storyIds` array, in first-appearance order from the oldest commit, beside the joined `storyId`. The default pattern reads only the subject; replaced patterns read the whole message. Delivered as `[major]` in `2aec921e` and `3b113ced`. Follow-up: this repo's `.digger` matched Markdown card links in bodies. `4a91d0ef` resolved that with a `(?!\()` guard (see the [dogfooding log](../digger-dogfooding.md#story-ids-in-a-contribution)).

## Component map

- [`MessageDigger.Defaults.storyIdRegex`](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt) (changed): the subject-only default. It also feeds `diggerDefaultConfig`, the Gradle extension default, and the published [`schemas/digger.schema.json`](../../schemas/digger.schema.json) default through `updateConventionSchemas`.
- [`MessageDigResult`](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigResult.kt) (changed): `storyIds`, plus a deprecated `storyId` that returns the first one.
- `CommitInspectionResult` and `mergedStoryIds` in [`Contribution.kt`](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/Contribution.kt) (changed): carry the per-commit lists and merge them in first-appearance order.
- [model `Contribution`](../../tools/digger-model/src/commonMain/kotlin/com/zegreatrob/tools/digger/model/Contribution.kt) (changed): `storyIds`, plus a deprecated joined `storyId`.
- [`ContributionJson`](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt) (changed): writes `storyIds` and the joined `storyId`; the parser falls back to splitting `storyId`.
- [`conventionalCommitConfig`](../../tools/git-test/src/commonMain/kotlin/com/zegreatrob/tools/test/git/ConventionalCommitFixture.kt) (test fixture): its own whole-message `storyIdRegex`.
- The CLI and plugin adapters are reused unchanged; they pass the configured `Regex` through and serialize the model.

## Test walkthrough

- Ordinary use, through the CLI and the plugin: [`CurrentContributionTestSpec`](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) `storyIdsFromEveryCommitAreListedInOrderOfFirstAppearance`. Commits `[TICKET-2] [TICKET-1] start` and `[TICKET-1] [TICKET-3] follow up` produce a raw JSON `storyIds` of `TICKET-2, TICKET-1, TICKET-3`. Fault-checked by dropping the JSON field.
- Decision 1 at the adapters: `defaultSettingsReadSemverAndStoryIdsOnlyFromCommitSubject` gives `Patch`/`[TICKET-79]` and ignores the body's `[major]` and `[TICKET-80]`. `sharedConventionalConfigRecognizesBreakingFooterAndKeepsMetadata` reads body `TICKET-85` through the fixture's custom pattern.
- JSON boundary: [`ContributionParserTest`](../../tools-tests/digger-json-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/json/ContributionParserTest.kt). `storyIdsAreWrittenAsAnArrayBesideTheJoinedStoryId` checks the array and `"TOOL-10, TOOL-9"`. `outputWithoutStoryIdsReadsThemFromTheJoinedStoryId` covers older output. The round trip and missing-attribute cases now include `storyIds`.
- Contribution merge: [`ContributionTest`](../../tools-tests/digger-core-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/ContributionTest.kt) `storyIdsAreListedInOrderOfFirstAppearanceFromOldestCommit` gives `TOOL-10, TOOL-9, TOOL-2`, which differs from both lexical order and newest-first order. `deprecatedStoryIdJoinsTheStoryIds` covers the old model API.
- Message boundary: [`MessageDiggerTest`](../../tools-tests/digger-core-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/MessageDiggerTest.kt), run on the JVM and JS. `multipleStoryIdsAreAllReturnedInMessageOrderWithoutRepeats` replaces `multipleStoryPrefersFirst`. `defaultStoryIdPatternReadsOnlyTheSubject` drops `[docs](url)`, `[x]`, and a body `[TOOL-3]`. `customStoryIdPatternReadsTheWholeMessage` and `deprecatedStoryIdIsTheFirstStoryId` cover the rest. The semver-precedence and single-ID cases are unchanged apart from the list type.
- Evidence gap: nothing exercises the 100000-character bound on body lines; a longer body line could leak a body ID into the subject-only default.

## Closeout review

Whole-change review of `28fbbc1a~1..HEAD`. The code style, Testmints, and documentation checks ran. IntelliJ reported no problems in the guide, plugin README, or JSON schema docs. Nothing was changed. One cleanup was considered and declined: the `", "` join is duplicated between the model getter and the JSON writer, because routing the writer through the deprecated getter would tie it to an API slated for removal. No delegated review was used, because no question needed independent judgment. Departure from the card's Flow: `MessageDigResult` and the model `Contribution` changed their constructors instead of adding a parameter, which is a source break accepted under `[major]`.

## Execution Log

- Opened after adopting the `[TOOL-<n>]` story ID standard. A probe showed Digger drops every story ID after the first in a commit. The maintainer confirmed multiple story IDs on one commit are valid and asked for Digger to support them, with the open decisions worked out first.
- The maintainer clarified that opening a card does not put its ID on a commit; only meaningfully working it does. The examples here use placeholders instead of this repo's opening commits.
- The maintainer proposed limiting default story ID extraction to the subject. Review found two adapter scenarios and the Digger guide that make body extraction a recent, deliberate contract, and a core test that pins first-only behavior. Recorded both under decision 1 and in acceptance.
- Decision 1 settled: the maintainer chose to limit only the built-in default pattern to the subject, leaving custom patterns on the whole message. Recorded the consequences under decision 1. The maintainer asked to capture this without starting implementation.
- Decisions 2–6 and the decision 1 follow-ups settled with the maintainer: add a `storyIds` array beside the joined string; first-appearance order (chronological across commits); leave in-bracket splitting to the pattern; add lists beside the single values and deprecate those; ease out of scope. On the built-in rule, the maintainer chose to put the subject restriction in the default pattern rather than in code, which removes the need to define a built-in pattern. A JVM/Node probe found a bounded lookbehind that works on both targets, and an unbounded form that the JVM silently gets wrong. The conventional test fixture gets its own whole-message pattern.
- Slice 1 landed. `MessageDigger` returns every story ID (`MessageDigResult.storyIds`, deduped, in message order), and `storyId` is now a deprecated getter for the first one. The constructor now takes `storyIds`, which is a source break for anyone constructing the class. The default pattern reads only the subject. The contribution `storyId` string joins every ID in first-appearance order, oldest commit first. The published `schemas/digger.schema.json` default and the Digger guide were updated in the same commit, so the default change ships with its docs. Core tests are in `MessageDiggerTest` and the new `ContributionTest`. The adapter scenario was renamed to `defaultSettingsReadSemverAndStoryIdsOnlyFromCommitSubject`, and `conventionalCommitConfig` now carries `\[(?<storyId>TICKET-[0-9]+)\]`.
- Semver: the maintainer considered `[minor]` because the userbase is small. They kept `[major]` once it was confirmed that body story IDs predate 4.0: the archived TOOL-80 kept story IDs on the full message deliberately when it moved semver to the subject.
- Slice 2 landed. The model `Contribution` takes `storyIds`, and its `storyId` is a deprecated getter that joins them with `", "`. JSON writes `storyIds` beside the joined `storyId`; both are omitted when there are none. The parser falls back to splitting `storyId` when it reads older output that has no `storyIds`. Shared spec `storyIdsFromEveryCommitAreListedInOrderOfFirstAppearance` checks the raw `storyIds` array for both the CLI and the plugin. It was written after the JSON change, so it was fault-checked by dropping the field, which made the CLI run fail. Docs updated: JSON schema docs, plugin README, CLI README and help, Digger guide. The JSON schema docs still show `contributors`/`commits` shapes that the serializer does not emit; that gap was already logged in the dogfooding log, and this card left it alone.
