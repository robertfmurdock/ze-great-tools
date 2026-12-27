# TOOL-302 — Verify Digger’s installed npm command

**Work card protocol: 8**

## Goal

Catch a Digger release with an unusable npm launcher or missing guide during ordinary verification. The previous JS test changed directories but called the in-process command, bypassing the packaged executable.

## Flow

`check` → Digger `jsNodeTest` → locally built `jsCliTar` installed offline in a temporary consumer outside the checkout → installed Digger version, root help and guide.

## Constraints and acceptance evidence

Use the archive intended for release and the build version. Preserve the relocated help assertion. Require actual guide content and successful exit from the installed command. No registry, publication or native release changes.

## Outcome

Ordinary Digger JS verification now exercises the installed package and bundled help. The new test took 0.71 s in the passing root check.

**Independent review** — The coordinating agent independently compared the removed and replacement scenarios, inspected the Gradle archive input and shared guide assertions and verified the root report. The installed command covers the old relocated help assertion. No follow-up code edits.

## Execution log

- TOOL-300 identified the gap between direct JS invocation and consumer installation.
- [Digger's build](../../command-line-tools/digger-cli/build.gradle.kts) supplies the archive as a path-insensitive input to jsNodeTest. Without that binding, [NpmDistributionTest](../../command-line-tools/digger-cli/src/jsTest/kotlin/com/zegreatrob/tools/digger/cli/NpmDistributionTest.kt) failed with `Missing Digger npm archive`.
- `offlineInstallRunsTheBuiltVersionAndFindsHelpAndGuideOutsideTheCheckout` installs with an empty local cache and scripts disabled. The installed launcher must return the requested build version, preserve the original help text check and satisfy all seven [guide assertions](../../command-line-tools/digger-cli/src/commonTest/kotlin/com/zegreatrob/tools/digger/cli/GuideTest.kt). TestMints review preserved the temporary consumer teardown and added failed command and stderr diagnostics.
- Deliberately excluding only `digger-guide.md` from the tarball made installed `--help` exit 1 with ENOENT for `kotlin/help/digger-guide.md`. Restoring it passed on 9.8.7 and on a forced test rerun reusing the configuration cache. No registry access is required for installation.
- Root check passed with in-process Kotlin compilation after a separate Kotlin daemon could not write its JS cache.
