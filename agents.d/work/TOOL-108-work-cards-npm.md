# TOOL-108 — Enable npm publication of the Work Cards CLI

**Work card protocol: 5**

## Goal

Ship the [Work Cards CLI](../../command-line-tools/work-cards-cli/README.md) as `@continuous-excellence/work-cards` through the existing npm release channel. Preserve the local tarball, Node 23 minimum, JVM ZIP and Gradle plugin from [TOOL-105](../work_completed/TOOL-105-work-cards-javascript-cli.md).

## Flow

1. Trigger — [main.yml](../../.github/workflows/main.yml) compares the [CLI fingerprint](../../command-line-tools/build.gradle.kts) including the Work Cards tarball and supplies the release version to Gradle check and release.
2. Build — [work-cards-cli](../../command-line-tools/work-cards-cli/build.gradle.kts) uses the [shared npm convention](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) to prepare the package and local tarball.
3. Verification — install the tarball offline and run the packaged CLI tests.
4. Publication — [CLI release](../../command-line-tools/build.gradle.kts) selects publish. Snapshots dry-run and stable versions publish publicly with provenance.
5. Consumer — npm installs the scoped package and exposes `work-cards list`.

## Constraints and acceptance evidence

Check installed metadata and CLI behavior, exercise snapshot jsPublish, inspect a stable release dry run including the JVM checksum, and install npm's own pack output. Local evidence establishes release readiness. Only a live Actions release can prove registry access and provenance. The maintainer owns first publication and npm trust setup before pushing. No automatic push or live publish during validation.

## Plan

1. Maintainer — sign in and publish the verified 0.0.0-bootstrap.0 tarball under the bootstrap tag, then configure main.yml as a trusted publisher. The package must exist before npm accepts trust.
2. Maintainer — push the validated change within the trust window. Codex — verify the stable release, provenance and registry install before closeout.

If the temporary archive expires, rebuild from the root before publishing. Skip the first two commands if the bootstrap version already exists.

```sh
./gradlew :command-line-tools:work-cards-cli:jsCliTar -Pversion=0.0.0-bootstrap.0 -q --console=plain
npm publish ./command-line-tools/work-cards-cli/build/distributions/work-cards-js.tgz --access public --tag bootstrap
npm trust github @continuous-excellence/work-cards --repo robertfmurdock/ze-great-tools --file main.yml --allow-publish
npm trust list @continuous-excellence/work-cards
```

## Execution log

- 2026-12-14 — The local package was private. Registry lookup returned 404 and npm authentication returned 401. The existing workflow grants id-token write and uses Node 24.
- [Installed metadata test](../../command-line-tools/work-cards-cli/src/jsTest/kotlin/com/zegreatrob/tools/workcards/cli/NpmPackageTest.kt) failed on private=true before applying the convention. The installed launcher suite passed after migration. Snapshot jsPublish dry-ran public access with the snapshot tag. Both 5.3.0 and 5.3.0-SNAPSHOT root release dry runs selected jsPublish and the JVM ZIP checksum. [Convention tests](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) cover the provenance and dry-run arguments.
- The original fingerprint saw only Kotlin artifacts. Adding the tarball exposed a stale documented filename, also caught by the independent review (under a minute, token usage unavailable). The shared filename now defaults to the existing name for Digger and Tagger and respects the Work Cards override. Confirmed work-cards-js.tgz in the fingerprint and the original sibling filenames on disk.
- The npm pack output for 0.0.0-bootstrap.0 installed offline and explained this card. The bootstrap dry run used public access and a separate tag to leave latest for CI. IDEA formatting and inspections passed. No workflow edits or new credentials required in Git.
