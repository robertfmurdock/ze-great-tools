# TOOL-85 — Configure Conventional Commits in Tagger and Digger

**Work card protocol: 4**

## Goal

Establish one tested shared configuration that lets Tagger and Digger classify as many [Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/) forms as possible. Cover every release-significant form in the specification, including breaking footers. If an existing settings boundary prevents a form from working, add the smallest opt-in capability that makes it expressible and record any remaining limits. Presets, generators, and a cookbook follow once the settings contract is established.

## Flow

1. A repository puts `versionRegex` and `versionRegexScope: fullMessage` in its shared convention file. The [tested fixture](../../tools/git-test/src/commonMain/kotlin/com/zegreatrob/tools/test/git/ConventionalCommitFixture.kt) defines the header and breaking-footer rules in one expression. Tagger and Digger resolve the settings through their existing CLI and Gradle paths.
2. The [shared classifier](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/CommitSubjectClassifier.kt) matches the unified expression against the full commit message and chooses the highest-priority named group. The default scope is the trimmed subject. Full-message scope requires a unified pattern.
3. Tagger maps the classification to its version increment. [Digger](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/MessageDigger.kt) reports it with contribution metadata and uses the same unified regex flags for version group spans in full-message mode.

## Outcome

One tested expression handles scoped and unscoped headers, header `!`, and either uppercase breaking-footer spelling. The scope setting applies to all four version groups. A later footer can supply major even after the same expression finds a minor or patch header.

The [Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/) fixture treats a breaking label as a footer when it begins a paragraph after the subject or follows a footer entry that begins such a paragraph. A footer-shaped paragraph in prose is inherently ambiguous under that rule. The recipe supports continuation text, including blank lines after the breaking label, because it only needs to capture the label and first value line. The tests cover multiline values before and after the breaking label. Repository-specific types and scope extensions are configurable. Presets, cookbook material, and updating the earlier comparison recipe remain follow-ups.

## Test walkthrough

- At the user boundary, the [Tagger shared spec](../../tools-tests/tagger-test/src/commonMain/kotlin/com/zegreatrob/tools/tagger/CalculateVersionConventionFileTestSpec.kt) verifies a breaking header, a breaking footer, and an unchanged version for a docs-only commit. The [Digger shared spec](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/CurrentContributionTestSpec.kt) verifies a major contribution with the story ID and preceding co-author trailer retained. Both use the same configuration fixture.
- The [classifier matrix](../../tools-tests/digger-core-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/ConventionalCommitTest.kt) covers both footer spellings, CRLF, multiline values, markers in descriptions, lowercase breaking labels, and quoted or embedded examples. The same expression returns patch for the footer case under the default subject scope.
- [MessageDiggerTest](../../tools-tests/digger-core-test/src/commonTest/kotlin/com/zegreatrob/tools/digger/MessageDiggerTest.kt) checks that full-message subject anchors also govern metadata overlap. Before the fix, the metadata scan gave an anchor implicit multiline behavior, so a body story ID disappeared even though no version rule matched.

## Execution log

- The initial header configuration classified a scoped breaking feature as major. The CLI test for a breaking footer returned `1.2.4-SNAPSHOT` from `1.2.3`, reproducing the subject-only gap.
- Compared a major-specific footer matcher, a separate unified footer matcher, and a scope for the existing unified matcher. The maintainer favored one complete expression and one scope setting, with the same behavior across all four version groups. The selected design leaves footer syntax to the expression and avoids tool-level precedence between independently configured subject and footer matchers.
- [TOOL-84](TOOL-84-simplify-commit-regex-extraction.md) established one classifier and retained independent matching for separately configured regexes. The new fixture is a realistic reference for future composition experiments. The [earlier comparison recipe](../../docs/tagger-vs-axion-release.md#6-flexible-commit-message-patterns) relied on bare type strings and a footer rule in a subject-only configuration.
- Independent Testmints and implementation review traced settings through both CLIs and Gradle plugins. The review led to coverage for malformed multiline scopes, a breaking footer after a multiline trailer, and validation when Tagger has no commits to classify. The full Gradle check passed.
