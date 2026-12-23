---
load_when: BEFORE implementing any behavior change, writing/modifying tests, before calling submit tool
cost: ~500 tokens
brief: TDD cycle (red-green-refactor), TestMints patterns, setup/exercise/verify, assertion style, test hierarchy
---

# Testing Guidelines

## Purpose
Enforce TDD discipline, TestMints patterns, and consistent test structure.

## When To Use
- **MANDATORY: BEFORE implementing any behavior change** (even if you think tests aren't needed)
- Before calling submit tool
- Writing or modifying tests

## Critical Facts

**Intermittent failures are evidence.** Investigate whether the subject under test behaves unpredictably before concluding that the test is unreliable. Prefer fixing production nondeterminism over accommodating it in tests. When relaxing a test constraint, establish why that constraint is incidental to the behavior being verified.

### Tests and temporary experiments

**Known behavior belongs in permanent automated tests.** Add or extend a test at the boundary that owns the behavior. Choose the smallest example that teaches the rule and consider its [recurring cost](GIT_WORKFLOW.md#feedback-time).

**Use existing tests, permanent automated tests and normal build verification.** Reuse prior evidence while its assumptions hold. Choose the least costly check that can catch the regression. Keep required build checks and permanent integration tests, including their temporary fixtures.

**Only run a rehearsal, create a disposable consumer build or build an experimental verification harness when the maintainer explicitly requests it.** This applies to investigations and optional rehearsal tasks too. A general request to work a card, an agent-written acceptance step or an open question does not grant permission. See [TOOL-278](../failure-log.md#tool-278).

If ordinary verification leaves a consequential uncertainty, report what remains unknown, why it matters and which decision it affects. Leave the rehearsal decision to the maintainer and continue independent work. For a requested rehearsal, stay within scope, stop once the question is answered and distinguish observed results from simulated steps.

**Verify handoffs in tests.** When a later invocation depends on state the first one delivers, give it only the inputs a fresh caller would have. Retrieve the state through the documented path and choose a change that exposes a missing handoff.

### TDD Cycle

Before a run overwrites relevant test reports, retain available timings for the [pre-commit feedback time review](GIT_WORKFLOW.md#feedback-time).
1. Load TESTING.md
2. Before building the fixture, sketch setup, exercise and verification as you want a maintainer to read them. Use the caller's words for the starting conditions, action and observable outcome. Let that sketch guide the names and values that flow through the test.
3. Write ONE failing test proving feature doesn't exist
4. Run test, verify fails with expected reason (not syntax error)
5. Implement simplest code to pass
6. Refactor production code and the test. Compare the passing test with one alternative that makes the behavior easier to see. What must a reader translate from fixture details or output parsing? Try naming a role, returning a meaningful result or expressing an assertion in the caller's words. Keep the clearest version that catches the same regressions. A direct assertion may already say it best.
7. Run `./gradlew check -q --console=plain`
8. Commit with semver annotation and co-authorship
9. Repeat

**Red-Green-Refactor is mandatory**. One test → fail → pass → repeat.

### Exception Documentation
If testing genuinely not applicable: Document in Implementation Notes what you attempted and why BEFORE making code changes. Legitimate exceptions: pure documentation, build config with no output impact, testing requires disproportionate infrastructure (with justification).

### TestMints Pattern
- Use [TestMints](https://github.com/robertfmurdock/testmints) with anonymous-object setup
- Reference: `tools/digger-plugin/src/test/kotlin/com/zegreatrob/tools/digger/DiggerPluginTest.kt`

#### Worked example — One warning per producer, advice once per build

In [KlibWarningFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/KlibWarningFunctionalTest.kt), the same archive reaches both project and Maven fingerprinting. A second build produces a different archive with the same filename. Sketch the expected output first. The first build reports `projectOnly`, `publicationOnly` and `shared` once each. The included build reports its own producer. Both builds give advice once.

Carry `shared` through both input lists and use it once in the expected producers. Compare counting lines that end in advice with `warnings.adviceCountByBuild().assertIsEqualTo(mapOf("sample%build" to 1, ":libraries" to 1))`. A total of two would also pass if one build gave advice twice and the other stayed silent. Keep the exact warning lines in the producer comparison so a missing archive member or duplicate finding still fails the test.

### Setup / Exercise / Verify
- **Setup object**: Stable data and constructed objects; inline short values if clearer
- **Setup callbacks**: Only for steps that cannot live in setup object (see `tools/tagger-plugin/src/test/kotlin/com/zegreatrob/tools/tagger/TaggerPluginTest.kt`)
- No SUT calls in setup; pre-req checks use `?: error(...)` in setup, not verify
- **Exercise**: Single call or tight cluster
- **Verify**: All lookups and validation
- **Cleanup**: Use `verifyAnd { ... } teardown { ... }` together (see `tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt`)
- Return result object when exercise produces multiple outputs

### Assertions
- Use minassert's `assertIsEqualTo`
- Prefer data objects for clearer diffs
- "Chop down" chains: break before `?.` and assertions
```kotlin
data["version"]
    ?.jsonPrimitive
    ?.content
    .assertIsEqualTo("1.2.4")
```
- Reserve `error(...)` for setup pre-reqs only
- Inline expectation data if used once; variable if reused
- Extract nullable values to variables instead of inline `assertNotNull`

### CLI Output Testing
Use regex for help text that may wrap: `result.output.contains(Regex("\\(default:\\s*text\\)"))` handles both inline and wrapped output.

### Test review

Review readability and assertion strength independently. Both must pass. For each new or changed scenario, including callers of changed test helpers, work in this order.

1. **Purpose** — Read the test name in its suite before reading the body. Predict the observable behavior it protects. Read the body and state the behavior again. If the two differ or the name only identifies a command, rename or refocus the test.
2. **Organization** — From the test body alone, identify the decisive starting conditions, the action under test and the expected result. If you need to open a helper to recover one of them, expose it through the helper's name, arguments or result, or move it into the test. Split independent behaviors when they obscure each other.
3. **Regression intent** — Name a plausible change that would break the behavior. Can a maintainer tell why the scenario needs its distinguishing input or sequence? Make that reason visible before simplifying the fixture.
4. **Assertion strength** — Trace the change through the implementation and helpers. At the boundary that owns the behavior, identify the observation that would differ and the assertion that would fail. If the test could still pass, strengthen the setup or assertion.
5. **Design feedback** — Even when the test reads clearly and catches regressions, ask what makes it hard to arrange, run or observe. Does the behavior require that complexity, or does the production design impose it? Name what each real wait proves. If a wait, elaborate fixture or extensive mocking only helps reach a decision or transition, consider separating it from orchestration so the test can [exercise it directly](../failure-log.md#tool-173). Keep integration checks for interactions that matter.

If a faster test makes the feature's value harder to see, question the narrower production interface. Can a caller express the same intent and recognize the outcome directly? If the test has to reconstruct a decision from implementation details, consider exposing that decision in the caller's vocabulary. Compare both tests and keep the distinct expectations just as clear.

Prefer an observable event with a bounded timeout or a controlled clock over sleeping to guess when work has finished. Check [measured cost](GIT_WORKFLOW.md#feedback-time) even when the test has no explicit wait. See the [GitHub Checks review](../failure-log.md#tool-173).

Recheck all five steps after fixes.

For example, in the [pending reviews scenario](WORK_CARD_EXAMPLE.md#constraints-and-acceptance-evidence), a completed request must still be assigned to the reviewer. Otherwise the assignment filter could hide a broken completion filter. Checking the exact output catches the extra request even when the pending title still appears.

#### Worked example — Git release boundaries

In [willExcludeTheTaggedBranchCommitFromTheNewestMergeWindow](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/AllContributionTestSpec.kt), tag the root `release1`, branch commit “second” `release1-5` and the merge of “second” into mainline “third” `release-2`. Predict the newest window before running the report. Excluding “second” and its ancestors leaves “third” and the merge.

[GitWriteClock](../../tools-tests/digger-test/src/commonMain/kotlin/com/zegreatrob/tools/digger/GitWriteClock.kt) starts at the root commit date. Each `writes.next()` advances one second and gives that Git operation its own `GIT_COMMITTER_DATE` and `GIT_AUTHOR_DATE`. Try tying the tag dates locally while keeping commits ordered. On commits, committer time can order parallel histories and author time supplies reported dates. On annotated tags, committer time sets tagger time. [Digger](../../tools/digger-core/src/commonMain/kotlin/com/zegreatrob/tools/digger/core/DiggerCore.kt) uses tag order to choose an alias per commit, then follows commit history. These tags point to distinct commits in one ancestry chain. Neither run should change window membership.

Now put `release1-5` on “third” instead. The newest window still has two commits and the same authors. The full list assertion must fail because its `firstCommit` is now “second” and the middle window contains “third”. Restore the boundary and rerun. Keep distinct tag and commit dates when checking which date is reported. Equal values would hide a substitution.

### Test Behavior, Not Structure
- Verify outcomes and effects, not presence
- Avoid symbolic tests (`assertNotNull`, type checks) without verifying actual behavior

### When to Suggest a New Test
- Suggest a scenario when an important property we intend to preserve is unclear from the existing tests, even if a regression seems unlikely.
- When a credible failure path motivates a test, explain how it could occur and what observable result would catch it. A coverage gap alone is insufficient.
- Strengthen an existing assertion when it would otherwise pass without demonstrating the behavior its test already claims.

### Test Spec Hierarchy
- Before choosing fixture types or a test runner, check [multiplatform tools](TOOL_DESIGN.md#multiplatform-tools).
- **Spec-level tests**: Feature behavior across implementations (CLI, config, DSL)
- **Implementation tests**: Format, output details, help text, mechanics unique to that layer
- Go straight to spec level for simple features; start implementation-level for complex, then refactor to spec
- Example: `CalculateVersionTestSpec` defines shared behavior; implementations ensure parity

### Form-Factor Abstraction
- Keep behavior assertion in spec (WHAT to verify)
- Push verification strategy to adapters (HOW to verify)
- Create micro-API methods each adapter implements
- Example: `assertHasDeprecationWarning()` in spec; adapters handle kebab-case vs camelCase

## Constraints
- Run `./gradlew check -q --console=plain` before calling submit tool
- Every work card checklist item = pushable state
- No failing tests committed
- Java Toolchain 21
- All tests via `./gradlew check -q --console=plain`
- Kotlin with TestMints, not shell scripts
- One test per scenario

## Key Files
- `tools/digger-plugin/src/test/kotlin/com/zegreatrob/tools/digger/DiggerPluginTest.kt` (setup pattern)
- `tools/tagger-plugin/src/test/kotlin/com/zegreatrob/tools/tagger/TaggerPluginTest.kt` (setup callbacks)
- `tools-tests/tagger-plugin-test/src/functionalTest/kotlin/com/zegreatrob/tools/tagger/AdditionalTasksFunctionalTest.kt` (cleanup)
- `CalculateVersionTestSpec` (shared specs)

## Decisions
- For multi-test refactors: batch edits, run targeted compile tasks (`:module:compileKotlinJvm -q --console=plain`), then `./gradlew :tools-tests:check -q --console=plain` per file or at end
- Default flags: `-q --console=plain` minimize token usage (errors only, no ANSI)
- Test both old and new APIs for backward compatibility

## Common Mistakes
- **Implementing code before writing test** (violates TDD)
- **Not invoking the `testmints` skill to review new or changed tests** (Claude Code: Skill tool; Codex: `$testmints`), including in delegated reviews
- **Pattern-matching work as "just metadata/configuration" and skipping test attempt** (attempt first, document exception if genuinely untestable)
- **Not loading TESTING.md before implementation** (mandatory before any behavior change)
- Multiple tests before implementing (write ONE, implement, repeat)
- Batched check without seeing individual failures
- Shell scripts instead of Kotlin tests
- Complex assertion chains without "chopping down"
- Testing structure/presence instead of behavior
- Committing failing tests
- Skipping `./gradlew check -q --console=plain` before submission
