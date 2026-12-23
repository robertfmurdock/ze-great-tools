---
load_when: designing repository automation, changing CI build steps, or modifying Gradle build logic
cost: ~2000 tokens
brief: task graph ownership, invocation boundaries, build scope, lazy APIs, validation
---

# Gradle Playbook

## Purpose
Guide for Gradle build logic, dependencies, tasks, and repository automation.

## When To Use
- Designing automation or changing how CI invokes Gradle
- Modifying `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`
- Updating convention plugins (`build-logic/`)
- Managing `gradle/libs.versions.toml`
- Adding/modifying Gradle tasks

## Let Gradle schedule the work

CI requests an outcome. Gradle owns the steps, their prerequisites and their order. A sequence of one-line `./gradlew` calls still puts build knowledge in the pipeline when CI has to know which task prepares inputs for another.

- Extend the existing lifecycle task first. Keep related work in one invocation wherever possible. Keep individual tasks callable for local diagnosis and retries.
- Wire producer outputs to consumer inputs through providers. Declare only real dependencies and ordering constraints. Leave independent branches free to run as soon as their inputs and workers are available.
- When aggregates appear to depend on each other, trace the individual outputs each consumer needs, including transitive dependencies. In [TestMints](../fingerprint-dogfooding.md#release-a-mixed-composite), the platform and umbrella belonged to the same build. The plugin depended on the platform, and the umbrella depended on the plugin. Waiting for either whole build created a cycle.
- Before adding a step or another Gradle invocation, ask **what prevents this work from joining the existing graph?** A value needed before configuration, a different runner or isolated credentials can justify a split. Name the constraint and what crosses the boundary. Separate log headings, retry entry points and task names alone do not require separate builds.
- Review the whole caller path. Count actual Gradle invocations, including any hidden in scripts or tasks. Check that independent work can progress and a failed prerequisite blocks its consumers. Preserve failure reporting and credential isolation when consolidating.
- **`check` runs everything the machine can verify.** Don't put verification behind a property that contributors have to know about. Choose by host capability, and report anything left out. `-PnativeCli` is the example to avoid: `check` passes without mentioning 664 native tests the same Mac can run, so a [broken test reached CI](../failure-log.md#tool-291). [TOOL-294](../work/TOOL-294-native-checks-by-default.md) removes it. Until then, run `./gradlew check -PnativeCli=macosArm64 -Pversion=9.9.9-SNAPSHOT --no-configuration-cache` on Apple silicon before pushing CLI changes.
- Before calling a test task opt-in, check selection through CI reporting as well as ordinary verification. [Dashboard can schedule XML producers independently of check](../failure-log.md#tool-268).

## Critical Facts

**Scope**
- Choose [tool modules and targets](TOOL_DESIGN.md#multiplatform-tools) before selecting compilation and publication plugins.
- Root: `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties` (orchestration only)
- Module: `:module/build.gradle.kts` (module-specific config)
- Convention: `build-logic/` (shared behavior)
- Versions: `gradle/libs.versions.toml` (dependency versions)
- Test modules in `tools-tests`: apply `com.zegreatrob.tools.plugins.test-suite` for reports and Testmints.
- Kotlin modules apply `com.zegreatrob.tools.plugins.lint` alongside their compilation conventions. Its Kotlinter dependency lives in `tools-verification`.

**Task Implementation**
- Use typed tasks and Kotlin DSL over shell scripts
- Use lazy APIs: `register()`, `named()`, `configureEach()`
- Always set `group` and `description` on user-facing tasks (without group, hidden from `./gradlew tasks`)
- Expose `Property<T>` or `Provider<T>` directly (no getter/setter wrappers)
- Declare inputs/outputs for incremental builds
- Configuration-cache compatible
- Take per-invocation task arguments as `@Option` task options (`./gradlew task --name=value`), not `-P` project properties. Options are scoped to the task, listed by `help --task`, and validated when typed as an enum. Use `-P` only for values the whole build reads

**Property Types**
- Configurable: `Property<T>`
- Read-only: `Provider<T>`
- Files: `RegularFileProperty`, `DirectoryProperty`
- Collections: `ListProperty<T>`, `SetProperty<T>`, `MapProperty<K,V>`

**Generated Resources Pattern (KMP)**
```kotlin
val copyResources by registering(Copy::class) {
    from(sourceDir)
    into(layout.buildDirectory.dir("generated/resources/commonMain"))
}

kotlin.sourceSets {
    commonMain {
        resources.srcDir(copyResources.map { it.destinationDir })
    }
}

```
- Generated resources go in `build/generated/resources/<sourceSetName>/`
- Add to source set via `resources.srcDir(task.map { it.destinationDir })`
- Use `.map { it.destinationDir }` for lazy Provider-based configuration
- Verify the consuming resource task selects `copyResources` through the provider before adding any explicit dependency
- Pattern works for both JVM and JS/Native targets in KMP

**Plugin Implementation (preference order)**
1. Binary plugins (Kotlin/Java)
2. Precompiled script plugins
3. Convention plugins
- Never Groovy
- Minimize external dependencies

**Validation**
1. Module: `./gradlew :module:task -q --console=plain`
2. Affected modules
3. Full: `./gradlew check -q --console=plain` (required before commit)

**Agent-Optimized Flags**
- `-q` — quiet mode, errors only (minimize token usage)
- `--console=plain` — no ANSI codes
- `--warning-mode=none` — suppress warnings (optional, use if noise remains)
- Override per task if diagnostics needed

**CLI Testing (Kotlin/JS)**
- Install: `./gradlew :command-line-tools:<cli>:jsLink`
- Test: `npm exec <command>`

## Audit the Tools Maven archive

Run the [Fingerprint audit](../../tools/fingerprint-plugin/README.md#audit-maven-publication-coverage) from Tools for the full uniform candidate. The composite root also inventories the separately distributed Dashboard plugin. Use the same stable version and default targets for both requests.

```sh
./gradlew -p tools :preparePublicationAudit -Pversion=5.23.1
./gradlew -p tools :prepareMavenArchive -Pversion=5.23.1 --dry-run --no-configuration-cache -I build/publication-audit.gradle -PfingerprintRepository=recovery
```

The dry run compares scheduled publications with inventory entries. It cannot verify signatures or delivery. Regenerate aggregate fingerprints from the composite before using them for release comparison because the standalone build uses a different build label.

## Diagnosing CLI selection

Keep shared CLI check dependencies and test setup in [CliVerification.kt](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/CliVerification.kt). It consumes the distributions and stays outside publication fingerprints. Keep anything that changes shipped files in the fingerprinted [CLI build](../../command-line-tools/build.gradle.kts) or its listed packaging sources. When extracting packaging logic, include its new source in the same change.

Run `./gradlew :command-line-tools:cliReleaseInputs -PnativeCli=linuxX64 -Pversion=9.9.6` on each revision with the same toolchain. Use a scratch checkout when a release is in progress since this replaces the inputs to prepared preview. Save `command-line-tools/build/cli-inputs.tsv` and `command-line-tools/build/cli/<command>/manifest.log` before switching revisions. Compare command rows within the same schema, ignoring the candidate version, then diff the corresponding manifests. Each source row gives the repository path, size and SHA-256. In v3, each entry row gives the consuming configuration, basename, size and raw SHA-256. A shared artifact appears under each configuration that uses it. Value rows give the Gradle, Java and Kotlin versions directly. The first v3 plan selects all commands because v1 and v2 hashes use different encodings. Older release records remain readable for retries.

A release record contains only command hashes. Reproduce its manifest from the origin tag if needed. The first preview after a v1 record selects every command to establish v2 evidence. Later previews retain matching v2 origins only after checking their downloads and npm integrity.

## Tools BOM maintenance

When adding, renaming, moving or retiring a Tools Maven publication, review [tools-bom](../../tools/tools-bom/build.gradle.kts) in the same change. Update its project constraints for the coordinates consumers should be able to use without specifying versions. Remove stale constraints and explain intentional exclusions in the card or change summary. Keep version alignment separate from [standalone API support](TOOL_DESIGN.md#supported-api-boundaries).

Include every Tools plugin implementation published to Maven Central by default so build logic can depend on it without a version. Leave plugin markers out. Consumers specify plugin versions in the `plugins {}` block.

Check the generated POM's dependency management and Gradle module constraints against the intended artifact IDs and versions. Check plugin implementations separately from markers and multiplatform roots separately from target artifacts.

```sh
./gradlew :tools:tools-bom:generatePomFileForBomPublication :tools:tools-bom:generateMetadataFileForBomPublication -Pversion=5.11.2 -q --console=plain
```

Substitute the intended stable version. Inspect `pom-default.xml` and `module.json` in `tools/tools-bom/build/publications/bom/`.

## Markdown Link Verification
Run `./gradlew checkMarkdownLinks` for focused feedback; root `check` also runs it. It parses tracked Markdown (`git ls-files`) with commonmark-java and fails on missing local link/image targets and missing heading anchors, matched as GitHub heading slugs. External URLs, HTML `id` anchors, and anchors on non-Markdown targets (such as `#L27`) are not checked. Stage new Markdown files before validating them. `tools-verification:markdown-links` owns the task as the `com.zegreatrob.tools.plugins.markdown-links` convention plugin; its commonmark version lives in that build's catalog, so `versionCatalogUpdate` keeps it current.

## Constraints
- All automation via `./gradlew` tasks
- Keep build logic and consumer updates together
- Update `agents.d/context/` when conventions change
- Treat warnings as errors
- **NEVER write Copy task outputs to `src/` directories** — violates Gradle contract
  - Source directories (`src/`) = authored files only
  - Build directories (`build/`) = generated/copied files only
  - Use `build/generated/` and configure source sets to include them

## Naming Conventions
- Plugin classes: `PluginNamePlugin`
- Extensions: `PluginNameExtension`
- Tasks: `PluginNameTask`
- Properties/functions: `camelCase`
- Constants: `SCREAMING_SNAKE_CASE`
- Plugin IDs: `com.namespace.pluginname`

## Common Mistakes
- Eager APIs: `create()`, `getByName()`, `all()`
- Missing `group`/`description` on tasks
- Wrapping `Property<T>` with getters/setters
- No task inputs/outputs declared
- Reading a per-task argument from a `-P` project property instead of an `@Option`
- Breaking configuration cache
- Duplicating logic instead of using conventions
- Separating build logic from consumer updates
- **Copying build artifacts into `src/` directories** (generates files in source control)
- Forgetting to add generated directories to source sets (files won't be packaged)
- Using direct directory paths instead of `task.map { it.destinationDir }` (breaks laziness)

## Completion Checklist
- List changed files and reasons
- List executed commands and outcomes
- Note residual risks (CI-only, platform-specific, config-cache)
