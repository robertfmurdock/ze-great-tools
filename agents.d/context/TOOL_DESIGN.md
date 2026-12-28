---
load_when: planning a tool, choosing modules or targets, or changing tool behavior, adapters, or shared specs
cost: ~600 tokens
brief: Kotlin Multiplatform defaults, adapter parity, CLI configuration, warnings as errors, outside users' conventions
---

# Tool Design

## Optimize the whole agent task
- Trace how an agent discovers a tool, chooses a command, interprets the result and verifies the answer. Compare time and token use for the same correct outcome. Separate one-time setup from repeated work.
- When an avoidable decision or follow-up query costs more than a faster launch would save, address it first. For example, including the previous release tag and commit in a Digger report lets an agent check the boundary without reconstructing it from Git.

## Multiplatform tools
- Before choosing modules or writing the first fixture, follow the [core](../../tools/work-cards-core/build.gradle.kts), [shared specs](../../tools-tests/work-cards-test/build.gradle.kts) and [CLI](../../command-line-tools/work-cards-cli/build.gradle.kts) pattern. Default these modules to Kotlin Multiplatform with JVM and JS (Node.js) from the first slice. Gradle plugins and TestKit stay on the JVM.
- Choose build targets independently of distribution and publication. A JVM-first release or deferred npm package still allows both targets to compile and run tests. If a concrete constraint calls for a single target, flag it during planning and record why and when to revisit it.
- When planning changes to Tools Maven coordinates, decide [Tools BOM coverage](GRADLE_PLAYBOOK.md#tools-bom-maintenance) alongside the module and target choices.
- Before adding compatibility aliases or overriding standard publication coordinates, identify the consumer or documented commitment that requires them. Check repository release wiring as well as external use.
- Put shared logic in `commonMain`. Consume other modules through multiplatform dependencies. Isolate platform operations, including test fixture I/O, behind small `expect`/`actual` boundaries. Avoid importing another module's source directories.
- Share scenarios across both adapters and platforms. Put reusable specs in `tools-tests/<tool>-test/src/commonMain` and their core and CLI implementations in `commonTest`. Verify that `jvmTest` and `jsNodeTest` each discover and run the shared scenarios, including direct core tests. A JVM harness launching Node checks the executable but cannot establish that the specs run on JS.

## Designing for a major release

**Design first.** What would we build for these callers today? When a default lets an ordinary caller silently miss the intended outcome, compare a design that prevents the mistake with one that asks each caller to avoid it. Judge both by the same user outcomes and recurring costs. If you favor keeping the default, explain what users gain by keeping it. Identify any unmeasured cost that could change the answer. See [TOOL-229](../failure-log.md#tool-229).

**Plan a safe rollout.** Check the release plan before ruling out a breaking design. Separate one-time migration work from costs that persist after the switch. Preserve [current-major compatibility](PLAYBOOK_CODE_STYLE.md#backward-compatibility). Show what callers can try now through existing configuration or a compatible opt-in, how to verify migration and what an unchanged caller will experience at the major boundary. Assume incubation now when writing cards. Give each feature card a compatible outcome callers can use and verify on the current major. Reuse existing configuration when it suffices. Close the card on that evidence without waiting for the major. Link both ways with the major transition card and give it the migration examples and remaining checks. The transition card owns release evidence, major candidate verification, approved default switches, removal of obsolete compatibility paths and their dedicated tests, and final upgrade guidance. Incubation alone does not approve a breaking change.

## Supported API boundaries
- **Design for independent upgrades.** When changing a shared implementation, identify older compiled plugins that could resolve the new version through a companion plugin. Preserve the entry points those callers need for supported behavior within the current major. Use the [least costly regression check](TESTING.md#tests-and-temporary-experiments) that would catch a broken call. See the [Tagger upgrade example](../work_completed/TOOL-323-mixed-plugin-upgrades.md).
- When assessing reuse for adoption, show the [customer change](../failure-log.md#tool-152) for equivalent behavior. Follow the [full diff](../../docs/fingerprint-plugin-bom.md#what-changed-in-the-testmints-rehearsal) through producer declarations, shared conventions, templates and CI. Separate one-time migration edits from decisions and steps customers repeat.
- **Use the feature in a real consumer.** Start with the [original caller](../failure-log.md#tool-271), including Tools itself where applicable. When adoption is in scope, wire the supported API into the caller’s normal workflow and remove the steps it safely replaces. Show what changed for the caller, which policy and wiring remain, and what still prevents adoption.
- Support an intermediate library API for direct use only when the project explicitly designates it as supported. Format APIs are the usual candidates. Publication, Kotlin `public` visibility and direct core tests alone establish no support commitment.
- Treat everything exposed through a public Gradle plugin API as public, including types from other modules in extension, task and DSL signatures. Check generic arguments, callbacks and return types. For example, `ListWorkCardsTask.status: Property<WorkCardListStatus>` exposes the enum without making the rest of Work Cards core a supported library.
- Prefer simple Gradle properties and plugin-owned types that guide callers toward valid configuration. Translate to shared implementation types inside the plugin. When exposing a type across modules improves the caller experience, document why and maintain the exposed contract.

## Selective publication of generated dependency requests

For [new generated requests](../selective-publication-ideas.md#declaring-generated-requests-from-scratch), group fixed `runtimeOnly` constraints by consumer destination and derive template inputs from the returned constraints. Keep existing shared platforms for alignment. Use a direct runtime dependency only when the plugin itself needs the library on its classpath.

When a plugin generates dependency requests from existing Gradle constraints, use `publicationDependency("group:artifact")` at declaration time for each release-managed constraint. Generate requests from those same constraints. Leave intentional pins and rich version rules under producer control. Inventory membership and version equality cannot establish ownership. Verify published metadata and plugin execution separately. See the [Action Mint example](../selective-publication-ideas.md#assigning-versions-to-existing-constraints).

## Feature parity across adapters
- A user-facing feature lands in every supported interface a tool ships (typically the Gradle plugin and CLI) in the same card. A shared spec in `tools-tests/<tool>-test` defines the behavior, and each adapter implements it.
- [Minimal surface](PLAYBOOK_CODE_STYLE.md#minimal-surface) applies to the feature, not to each adapter separately. A caller of the feature through one adapter justifies the setting in all of them.
- Keep adapters focused on translating inputs and outputs and supplying dependencies. Route shared validation and tool behavior through the same core implementation. Keep interface-specific decisions such as CLI precedence in plain functions near that adapter. Shared infrastructure such as a settings reader should remain independent of individual command policies.
- During design, [identify the owner and result type](PLAYBOOK_CODE_STYLE.md#decisions-and-types) for each decision that crosses a boundary.

## CLI configuration
- Accept every CLI setting both as a flag and from the tool's settings file in the target directory (`.tagger`, `.digger`). A flag overrides the file.
- The option that locates the file, such as the repository or workspace directory, is flag-only.
- Identify the unit of precedence before choosing a parser mechanism. For independent options, follow Tagger's `ConfigFileSource` and map each option to a camel-case file key through a Clikt `ValueSource`.
- When several options express one choice, keep flags and settings separate until that choice is resolved. Select the highest-priority source that supplies the choice, then validate its alternatives together. Resolve independent defaults separately. For example, Work Cards `--sort` and `--completion` compete for one selector, while date direction can come from either source.
- Verify the distinction with conflicting alternatives in one source and an explicit alternative overriding a different configured one. Apply the [data flow review](PLAYBOOK_CODE_STYLE.md#data-flow) before adding state to a shared adapter.

## Warnings
- Every tool supports warnings as errors. Offer `warningsAsErrors` through the tool's usual configuration in every adapter (CLI flag and settings file, Gradle extension, Action input), defaulting to false. Support it even while a tool has no warnings, since warnings come and go. When enabled, any warning fails the operation: nonzero exit on CLIs (a structured error in JSON output) and a failed Gradle task.
- Route each warning through that one path so the setting covers it. Don't log a warning the setting can't escalate.
- A warning is a problem the caller can act on that repeats for the same setup, such as malformed configuration or reliance on a changing default. When a decorative side channel the build doesn't depend on fails, such as reporting to an external service, log a non-blocking error and continue. It never goes through the warning path, so enabling the setting doesn't let a remote outage fail an otherwise passing build. Don't sort a remote service's responses by guessing whether the cause is transient.
- **Messages.** The channel prints each warning as `WARNING: <message>`. Shipped output in another format keeps it until a major release: Tagger `calculate-version`'s `⚠️` and unknown-revert warnings, and Tagger `tag`'s unprefixed skip messages with JSON code `TAG_ERROR`. Message text carries no prefix, tool name or release date. Follow each platform's convention: CLIs write warnings to stderr and Gradle plugins log them with `logger.warn`. Treat a plugin's `-q` stdout as an API surface that holds only the result. Gradle hides `warn` there, so when `logger.isWarnEnabled` is false the channel uses `logger.error`, which Gradle sends to stderr. Read the level as each warning is reported, since a quiet run can reuse a configuration cache entry a normal run stored. The channel owns that choice, so callers never pick a level. Print the warnings before the escalation failure. An escalation fails with `Warnings escalated to errors because <setting> is enabled: <message>; <message>`, where `<setting>` is the name the caller used, such as `warningsAsErrors`. JSON output reports it with code `WARNINGS_AS_ERRORS`.
- **Test seams.** Test escalation with a synthetic warning fed through the channel, never with a production warning, so the feature cannot make any warning permanent by proxy. Each real warning gets its own test that it is emitted, removed along with the warning.
  - CLI: an `internal` constructor parameter or context value supplies extra warnings to in-process tests. Production passes nothing.
  - Gradle: each task that escalates exposes `@InternalToolsApi configurationWarnings: ListProperty<String>`, reported through the channel before the task's work. Production uses it for warnings decided at configuration time. Annotate it `@Input` on cacheable tasks, so a cache hit cannot skip a warning the configuration now produces, and `@Internal` on untracked tasks. A TestKit build adds a synthetic entry at configuration time, which also works with the configuration cache. Fingerprint, whose bootstrap compiles without dependencies, keeps the same seam `internal` and tests it in-module. Also test a warning raised during the work, so moving the escalation check ahead of the work cannot go unnoticed.
- **Omitted settings.** Gradle cannot tell an explicit value from a convention. Detect omission by marking the convention with a small helper that records when the convention supplies the value, evaluated once at configuration time, as Fingerprint's `ConventionUse` does. Never reset and reread shared state while tasks run.
- When a change is approved for the next major, warn on the current major whenever a caller relies on the old behavior, especially an omitted setting whose default will switch. Explicitly configured callers get no warning. Warnings don't change results, so they are safe to add within a major. Phrase the message as `<What the caller relies on>. The next major release will <change>. To keep today's behavior, <explicit setting>. To adopt the new default now, <explicit setting>.` See [TOOL-291](../work_completed/TOOL-291-warnings-as-errors.md).

## Outside users' conventions
- When a tool reads user-authored content, support the formats outside users commonly use, such as YAML frontmatter for Markdown metadata, not only this repository's own practice.

## Digger
- Digger helps people understand contribution history and relationships over time. Evaluate a feature by asking what it helps someone learn or verify about contributions across releases.
- Releases define contributions. An arbitrary Git range can cover part of a contribution, one contribution or several. A PR can raise the question “What would the contribution be if we merged and released now?” Include work already pending on the target branch in that assessment.
- Agents working on short tasks may rarely need that history. Make relevant questions cheaper to answer and easier to verify. Low invocation frequency alone is no reason to expand Digger into general Git inspection.

## Work card tooling
- The work card system is the plugin and CLI tooling for consistent engagement with tracked work in Git. Support good practices without prescribing a repository's work process; favor configurability and require structure when it enables a useful tool capability.
- This repository's [work card process](WORK_CHECKLIST.md) is one consumer's protocol, not a universal tool requirement. Preserve room for other repositories' workflows and guidance.
