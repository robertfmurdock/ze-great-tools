# ze-great-tools

![Build](https://github.com/robertfmurdock/ze-great-tools/actions/workflows/main.yml/badge.svg?branch=main)
![Maven Central](https://img.shields.io/maven-central/v/com.zegreatrob.tools.tagger/com.zegreatrob.tools.tagger.gradle.plugin)
![GitHub tag (latest by date)](https://img.shields.io/github/v/tag/robertfmurdock/ze-great-tools?label=Release)

[![Gradle Lib Updates](https://github.com/robertfmurdock/ze-great-tools/actions/workflows/gradle-update.yml/badge.svg?branch=main)](https://github.com/robertfmurdock/ze-great-tools/actions/workflows/gradle-update.yml)
[![Gradle Wrapper Update](https://github.com/robertfmurdock/ze-great-tools/actions/workflows/update-gradle-wrapper.yml/badge.svg?branch=main)](https://github.com/robertfmurdock/ze-great-tools/actions/workflows/update-gradle-wrapper.yml)

![GitHub commit activity](https://img.shields.io/github/commit-activity/m/robertfmurdock/ze-great-tools)
![Testspace tests](https://img.shields.io/testspace/passed/robertfmurdock/robertfmurdock:ze-great-tools/main)

[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/com.zegreatrob.tools.tagger?label=Tagger%20Plugin)](https://plugins.gradle.org/plugin/com.zegreatrob.tools.tagger)
[![Gradle Plugin Portal](https://img.shields.io/gradle-plugin-portal/v/com.zegreatrob.tools.digger?label=Digger%20Plugin)](https://plugins.gradle.org/plugin/com.zegreatrob.tools.digger)

![NPM Version](https://img.shields.io/npm/v/@continuous-excellence/tagger?label=npm%20@continuous-excellence/tagger)
[![Socket Badge](https://badge.socket.dev/npm/package/@continuous-excellence/tagger)](https://socket.dev/npm/package/@continuous-excellence/tagger)

![NPM Version](https://img.shields.io/npm/v/@continuous-excellence/digger?label=npm%20@continuous-excellence/digger)
[![Socket Badge](https://badge.socket.dev/npm/package/@continuous-excellence/digger)](https://socket.dev/npm/package/@continuous-excellence/digger)

Upgrading from Tools 5? [Prepare for Tools 6](docs/drafts/upgrading-to-v6.md) covers the new defaults,
explicit overrides and removed APIs.

## Choose a command

In a project that already uses these tools, run its local launcher from the repository root.
Each package guide starts with a pinned npm alternative for Node.js 23+ and links to the
Java 21 distribution. Git history queries need the relevant commits and release tags.

| Question                                                        | npm package                                                                        | First read                                                          |
|-----------------------------------------------------------------|------------------------------------------------------------------------------------|---------------------------------------------------------------------|
| What is the goal of a Markdown ticket?                          | [`@continuous-excellence/work-cards`](command-line-tools/work-cards-cli/README.md) | `work-cards explain ART-7 --section Goal` (use your ID and heading) |
| Who contributed and which story IDs appear in this Git release? | [`@continuous-excellence/digger`](command-line-tools/digger-cli/README.md)         | `digger current-contribution-data . --format=json`                  |
| What is the next semantic version, and is it a snapshot?        | [`@continuous-excellence/tagger`](command-line-tools/tagger-cli/README.md)         | `tagger calculate-version --format=json`                            |

Digger verifies release tags against the publisher by default. Use `--no-require-fresh-tags` for a local report.
Tagger leaves tags unchanged and saves a calculation record for stable versions.

For agent guidance, see [Work Cards](skills/work-cards/SKILL.md), [Digger](skills/digger/SKILL.md)
and [Tagger](skills/tagger/SKILL.md). When the installed launcher lists `skill` in its help,
`work-cards skill`, `digger skill` or `tagger skill` prints instructions for that version.
Teams can
also [install the Work Cards skill](command-line-tools/work-cards-cli/README.md#give-agents-the-work-cards-skill).

## Install project skills with Gradle

If you apply Work Cards, Digger or Tagger in the root project, check `./gradlew tasks` for
`installToolsSkills`. Only plugin versions that supply an export participate. Preview the
available instructions with `showWorkCardsSkill`, `showDiggerSkill` or `showTaggerSkill`
using `-q --console=plain`.

Run `./gradlew :installToolsSkills` to write one `.agents/skills/<name>/SKILL.md` per
participating root plugin. For Claude Code use `--target=claude` to select `.claude/skills`.
A custom `--target=team/skills` names a project-relative **parent** directory. The existing
`installWorkCardsSkill` command still takes the individual skill directory.

Review the files before sharing them. Rerun after upgrading. Identical files stay untouched.
The task reports each installation and fails on conflicting edits, leaving those files intact.
Other skills may still be installed. Use `--force` only after reviewing **all** differences.
Start a new agent session in the project to check discovery.

## Finding release versions

Open the GitHub release for the tag you want. For Dashboard, copy the plugins block
from the release notes. A retained version links to its original tag. A newly selected
version may still be awaiting Plugin Portal delivery.

For the full list, download **publication-versions.txt**.
It lists the Tools BOM import for the Gradle dependencies block and the version to request
for each plugin in the plugins block. The BOM covers the Digger JSON and model libraries,
among other modules. It does not set plugin versions.

For automation, **publication-versions.tsv** starts with `publication-versions-v1` and the release
tag, separated by a tab. Each following row gives the destination (Central or Portal), Maven
`group:artifact` or plugin ID, status, version and originating release. A `selected` entry uses
this release. A `retained` entry carries forward an earlier selection. An `unknown` entry leaves
both version fields blank. If a version or the file is missing, check the registry before
choosing a version. The record describes publication choices and cannot confirm availability.

## Kotlin library support

Use the Gradle plugins or CLIs to run the tools. For contribution data, use
[Digger’s Kotlin parser and writers](tools/digger-plugin/README.md#read-and-write-contributions-in-kotlin)
with the `Contribution` model. Types exposed by Gradle tasks and extensions, including
`WorkCardListStatus` and Tagger version results, are supported in those APIs.

Other implementation APIs can change without notice. Kotlin warns when you use a declaration
marked with `@InternalToolsApi`. Builds that treat warnings as errors can fail. If you accept
that risk, annotate the calling function with `@OptIn(com.zegreatrob.tools.InternalToolsApi::class)`.
The marker does not restrict Java calls or prevent dependency resolution.

## Work Cards

Pick up a piece of work where someone else left off. Run `./gradlew listWorkCards -q --console=plain`
in this checkout, then use the [Gradle plugin](tools/work-cards-plugin/README.md) or
[standalone CLI](command-line-tools/work-cards-cli/README.md) to read a card, follow its links,
or see an example. Both tools read Markdown files and leave your cards unchanged.
The guides cover installation in another repository and running from source.

## Gradle Plugins

### Tagger

An opinionated plugin for automatic semantic versioning via git tags and information in commits.

**Evaluating versioning tools?** See:

- [Tagger vs Semantic-Release](docs/tagger-vs-semantic-release.md) — comparing full-lifecycle orchestration approaches
- [Tagger vs Axion Release Plugin](docs/tagger-vs-axion-release.md) — comparing commit-driven vs tag-driven Gradle
  versioning

See its [README](tools/tagger-plugin/README.md) for more.

### Digger

An plugin extracting contribution information from a git repository.

See its [README](tools/digger-plugin/README.md) for more.

### Dashboard Test Summary

Aggregates JUnit XML across Gradle projects and included builds for Ze Great Dashboard.

See its [README](tools-plugins/dashboard-test-summary/README.md) for setup.

## NPM Utilities

### Tagger CLI

An opinionated program for automatic semantic versioning via git tags and information in commits.

**Evaluating versioning tools?** See:

- [Tagger vs Semantic-Release](docs/tagger-vs-semantic-release.md) — comparing full-lifecycle orchestration approaches
- [Tagger vs Axion Release Plugin](docs/tagger-vs-axion-release.md) — comparing commit-driven vs tag-driven Gradle
  versioning

See its [README](command-line-tools/tagger-cli/README.md) for more.

The Tagger CLI is also available as a [GitHub Action](examples/github-actions-action/README.md)
for calculating versions and exposing version and snapshot outputs to later
workflow steps.

### Digger CLI

A program for extracting contribution information from a git repository.

See its [README](command-line-tools/digger-cli/README.md) for more.

## Security & Provenance

NPM packages are published directly from CI with cryptographic build provenance (`--provenance`) signed by Sigstore via
GitHub Actions OIDC.

Socket.dev flags shellAccess because these tools execute git commands — this is intentional, bounded (non-shell
execution with structured argument lists), and documented in `socket.yml`. See [SECURITY.md](SECURITY.md) for full
details on security boundaries and provenance verification.

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
