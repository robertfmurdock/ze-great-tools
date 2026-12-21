---
load_when: designing, adding, moving, or publishing a Gradle plugin in this repository
cost: ~800 tokens
brief: plugin types, commit-triggered release wiring, stable coordinates, and publication checks
---

# Gradle Plugin Architecture

Plugins here have different consumers and publication requirements. Choose the plugin type and build boundary for its actual use; do not force every plugin into one convention.

## Choose the right shape

Review [supported API boundaries](TOOL_DESIGN.md#supported-api-boundaries) when designing or changing extensions, tasks and DSLs.

- `tools/` contains the Digger, Fingerprint, Tagger, and Certifier public build plugins. They publish to the Gradle Plugin Portal and Maven Central.
- `tools-plugins/` contains internal precompiled convention plugins and the public Dashboard Test Summary project plugin. Internal build tooling and public Portal plugins in this build do not all have the same publication targets.
- A project plugin is applied after settings evaluation. Use a settings plugin only when settings-time behavior is required; its lifecycle and classpath requirements differ.

## Release on the commit workflow

The root build workflow runs on repository commits and calculates a version for each run. Every public plugin must be included in the root release when that commit produces a stable version. Snapshot commits still build and run checks, but must not attempt Plugin Portal publication because the Portal rejects `SNAPSHOT` versions.

- Keep stable registry delivery downstream of the single published GitHub release. Each build discovers its own `publishPlugins` tasks. Tools selects IDs from the published version record in `:tools:distributePortal`. Dashboard uses `:tools-plugins:release`. For a retained version, retry only at the origin named in the GitHub release notes. Verify the plugin JAR matches the release before publishing.
- Keep Portal publication (`publishPlugins`) distinct from Maven Central publication (`publish` and Sonatype staging). Wire every required channel; success in one does not establish success in another.
- Verify the root release task graph for both stable and snapshot versions. A dry run proves task selection only, not remote publication.

## Dashboard versions

`saveCandidateFingerprints` records the implementation JAR digest, declaration, POM and Gradle library variants. Stable preview follows the Dashboard row directly to its selecting tag. A legacy origin without `dashboard-publication.tsv` needs a fresh selection. Reuse requires matching evidence, successful Dashboard status at that origin and matching public marker, POM, module and JAR. Investigate conflicting assets and pending reviews before retrying.

Only selected tags include the evidence file and Dashboard JAR. A retained release reports its origin in the workflow summary and creates no Dashboard upload status. The GitHub release page can precede distribution. The version request in its notes agrees with both publication records and can differ from the release tag.

## Keep public coordinates stable

- `gradlePlugin { plugins { ... } }` declares plugin IDs and implementation classes. Gradle publishes a marker artifact for each ID plus the implementation artifact. The marker POM must point to the intended implementation group, artifact, and version.
- Maven group is a project property. Setting `group` on an included-build root does not automatically set it on child projects. Set it on each publishing project or explicitly propagate it, then inspect that project's generated implementation POM and marker POM.
- Treat plugin ID and Maven group as stable public coordinates. Changing either can trigger Plugin Portal review. If a successful upload is not visible, check pending review notices and compare the attempted coordinates with the last visible version.
- The root release passes `-Pversion` to included builds. Confirm the version on the actual plugin project and in its generated POM; do not infer it from the root project alone.

## Before considering a plugin release complete

1. Confirm the stable release contains the intended binaries and the separate distribution graphs select the plugin and required Maven files. See [distribution steps](GITHUB_ACTIONS_PLAYBOOK.md#stable-distribution).
2. Generate and inspect the implementation and marker POMs at the same intended version. Check group propagation as well as version propagation. For Tools publication changes, review [Tools BOM coverage](GRADLE_PLAYBOOK.md#tools-bom-maintenance).
3. Inspect the actual CI release step and its outcome.
4. Verify the version appears in Plugin Portal metadata and that the marker POM resolves to the expected implementation coordinates. A green task or CI run alone is not proof of public availability.

Do not publish or backfill versions as a validation step. For the Dashboard incident timeline and evidence, see [the completed work card](../work_completed/TOOL-64-make-plugin-releases-consistent.md). For existing Sonatype convention-plugin constraints, see `GRADLE_PLUGIN_CONSTRAINTS.md`; for general Gradle build rules, see `GRADLE_PLAYBOOK.md`.
