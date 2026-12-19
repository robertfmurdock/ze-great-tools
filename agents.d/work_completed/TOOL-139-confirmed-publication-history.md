# TOOL-139 — Establish confirmed publication history by registry

**Work card protocol: 6**

## Goal

Let a maintainer investigating a release answer which versions consumers could actually retrieve from each registry and where the evidence ends. Deliver a dated, reproducible record for the 5.11.0 and 5.11.1 releases and the stable Maven pause. Keep publication decisions and recovery outside this investigation.

## Flow

1. Start with a version and the [root release](../../build.gradle.kts). Identify the intended coordinates and destinations from the release graph and run records. Separate Git tags and GitHub assets from Central modules, Plugin Portal markers and implementations, and npm packages.
2. For each sampled coordinate, compare release records with direct read-only registry observations. Capture the exact version, registry, observation time, evidence link or reproducible lookup and result. Keep historical observations separate from present availability.
3. Record the latest confirmed version in the sampled range for each coordinate and registry, alongside missing or uncertain newer versions. Explain how to repeat the lookup for the next incident.

## Constraints and acceptance evidence

- Use [TOOL-134](../work/TOOL-134-linux-native-clis.md) as a starting point. Check work-cards-core and tagger-plugin at 5.11.0 and 5.11.1, plus a Portal marker, its implementation and an npm package from the partial release. Show why the 5.11.1 tag alone cannot establish a complete release.
- Distinguish confirmed available, observed missing, intentionally skipped and unknown. Record failed lookups as unknown. A marker alone cannot confirm its implementation. A historical 404 cannot establish permanent absence.
- Examine a release under [TOOL-136](TOOL-136-pause-maven-publishing.md). If no such release is observable, use the recorded pause graph to illustrate expected omissions and label them as predictions. No waiting for another release.
- Public records and read-only lookups suffice. Document gaps where registry access is unavailable. No publication, retries, new release automation or dependency on a project manifest.

## Outcome

5.11.1 was partial. A consumer could fetch Tagger 5.11.1 from npm and retrieve both Gradle plugin files through the Plugin Portal. The latest confirmed Central version of both sampled modules and the latest GitHub release in this pair were 5.11.0. This evidence covers file retrieval only. Whether Gradle could resolve the full plugin dependency graph remains unknown.

## Evidence walkthrough

### Release records

- [5.11.0 build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50508188082) succeeded. The [GitHub release](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.11.0) was published at 16:17 UTC on 2026-12-19. TOOL-134 records downloading, verifying and running all three Linux x64 ZIPs.
- The [5.11.1 release graph](https://github.com/robertfmurdock/ze-great-tools/blob/2ca670630eda9da59e4900873cae22bd3fd736e2/build.gradle.kts) selected Tools publication, Sonatype staging and Tagger npm publication. The [run](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50512816152) logged tagger-plugin:publishPlugins and tagger-cli:jsPublish at 16:51 UTC, then releaseSonatypeStagingRepository failed with HTTP 400 at 16:53. TOOL-134 records the maintainer's quota finding, Central 404s, visible markers and npm publication. The tag and validation of 17 local assets did not establish a GitHub upload.

### Direct observations

2026-12-19 UTC, GitHub API 18:55–18:56 and registry GETs 18:55:41–18:55:47. Versions in the headings complete each coordinate. Each status applies to every listed file in that row.

| Registry and lookup | 5.11.0 | 5.11.1 | Latest confirmed in pair |
| --- | --- | --- | --- |
| GitHub tag → commit | 60d68b89 | 2ca67063 | 5.11.1 |
| GitHub release by tag | 17 assets including three Linux ZIPs and their digests | 404 | 5.11.0 |
| Central com.zegreatrob.tools:work-cards-core POM, module metadata, JAR | 200 | 404 | 5.11.0 |
| Central com.zegreatrob.tools:tagger-plugin POM, JAR | 200 | 404 | 5.11.0 |
| Portal com.zegreatrob.tools.tagger:com.zegreatrob.tools.tagger.gradle.plugin POM | 200 | 200 | 5.11.1 |
| Portal com.zegreatrob.tools:tagger-plugin POM, JAR | 200 | 200 | 5.11.1 |
| npm @continuous-excellence/tagger version metadata and tarball | available | available | 5.11.1 |

Both marker POMs named tagger-plugin at the requested version. Independent implementation requests ended at plugins-artifacts.gradle.org. The 5.11.1 implementation POM also names tagger-gradle 5.11.1 among other dependencies outside this sample. GitHub asset counts are listings, with download evidence from TOOL-134 only.

### Stable pause

The subsequent [pause build](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50518647280) and [snapshot correction](https://github.com/robertfmurdock/ze-great-tools/actions/runs/50519650793) both logged TAGGER_VERSION=5.11.1-SNAPSHOT. No later 5.11 tag appeared in the GitHub matching-refs query. No stable paused release was observed.

**Prediction only.** For a stable 5.11.2 before 2027-01-01 UTC, TOOL-136's dry run and the root release gate predict intentional skips for both Central modules and the Tools Portal marker and implementation. Tagger npm, GitHub assets and the standalone Dashboard plugin remain selected. Their publication outcomes are unknown. The pause came after the 5.11.1 failure.

### Repeat for version V

1. Under `gh api repos/robertfmurdock/ze-great-tools/` query `git/ref/tags/V`, `commits/V` and `releases/tags/V` separately. Inspect the resolved revision's release graph and `gh run view RUN_ID --log` for the version, tasks and failures.
2. For group G and artifact A use `G/A/V/A-V.ext` with dots in G changed to slashes. Use `https://repo.maven.apache.org/maven2/` and `https://plugins.gradle.org/m2/` independently. Read the marker POM dependency before fetching its implementation POM and JAR.
3. Read `https://registry.npmjs.org/@continuous-excellence%2ftagger/V`, check name and version and fetch the returned dist.tarball.
4. Record UTC time and final response, e.g. `curl -sSL -o /dev/null -w '%{http_code} %{size_download} %{url_effective}\n' URL`. A successful GET confirms availability at that time. A 404 means observed missing then. Treat failed or ambiguous lookups as unknown. Reserve intentionally skipped for evidence from task selection.

## Execution log

- 2026-12-19 — Narrowed this card to the independent history investigation. Publication planning and execution remain [incubating ideas](../selective-publication-ideas.md).
- 2026-12-19 — Compared the tagged graph and runs with direct registry reads. Closeout review traced each latest version to its own lookup and separated the pause prediction from historical failures. No release changes or recovery actions.
