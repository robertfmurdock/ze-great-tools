# TOOL-151 — Collect Fingerprint outputs for archival

**Work card protocol: 6**

## Goal

Let Gradle consumers archive selected [Fingerprint](../../tools/fingerprint-plugin/README.md) outputs without reconstructing paths or task dependencies. Keep release destinations and upload policy with the consumer.

## Flow

1. A consumer selects the aggregate digest, diagnostic log, project manifest or publication manifest through the plugin's public Gradle API.
2. Supply the selected files with their producing tasks to an ordinary Gradle archive task or a release asset collection. Reuse existing task output providers where they suffice.
3. The [root build](../../build.gradle.kts) combines aggregate outputs with the Tools-only publication manifest. Tagger uses the same collection for validation and release packaging.

## Constraints and acceptance evidence

- In a packaged consumer, archive from a clean build and compare exact filenames and bytes with producer outputs. Relocate an output to catch hard-coded paths. Repeat with configuration-cache reuse.
- An aggregate-only archive must work with a failing publication producer. Adding the publication manifest must cause that failure to surface. Applying Fingerprint alone must not schedule extra work.
- Verify the repository still stages the four fingerprint files exactly once, retains the Tools-only inventory and fails validation for a withheld file. Keep Tagger, GitHub and credentials out of Fingerprint. No live release.

## Outcome

Use the [ZIP example](../../tools/fingerprint-plugin/README.md#archive-fingerprints) to select local outputs. Use `includedPublicationManifest("tools")` for the default publication manifest from one included build.

## Execution log

- 2026-12-19 — The root currently combines literal paths, task output providers and explicit producer dependencies for the same archive destination.
- 2026-12-19 — Gradle already carries producer dependencies through task providers. Only the included-build lookup duplicated Fingerprint logic in the [release wiring](TOOL-146-release-fingerprint-assets.md). Extracted that lookup and kept its default-path convention. A relocated included-build publication manifest remains outside that convention.

## Closeout review

### Component map

1. The [aggregate task](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/AggregateFingerprintsTask.kt) supplies three outputs together or individually through `flatMap`. The [publication task](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) supplies its local manifest. Its included-build collection and external callers share `Project.includedPublicationManifest`.
2. Gradle's `files` combines these inputs and preserves producers. Gradle wiring review found no need for a new task or archive DSL.
3. The [root](../../build.gradle.kts) selects all aggregate outputs and only Tools publications. [Tagger](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) passes the same assets to validation and release arguments. The comparison candidate still uses only the Tools file.

### Test walkthrough

1. A temporary consumer resolved the plugin JAR locally. Clean ZIP builds checked entry names and bytes against producer files including a moved digest, then repeated on configuration-cache reuse. With publication generation forced to fail, `help` ran alone, aggregate-only succeeded and adding the publication manifest surfaced the failure.
2. [Clean archive follows relocated aggregate outputs and one included publication manifest on cache reuse](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintArchiveFunctionalTest.kt) exercises the composite handoff. TestMints review led to distinct included version data, a failing root producer and sorted entry lists so wrong selection, missing dependencies and duplicate entries are observable on clean builds.
3. Local `validateGithubReleaseAssets -Pversion=5.11.1 --no-configuration-cache` with staged Linux downloads validated 19 assets. With Tools generation disabled and its file withheld, validation named just that missing file. After restoration the validation inputs contained each fingerprint once. All 228 file identities across 50 Tools publications matched the TOOL-146 rehearsal (first eight TSV fields). No live release.
