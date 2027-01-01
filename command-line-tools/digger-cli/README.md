# Digger CLI

![GitHub tag (latest by date)](https://img.shields.io/github/v/tag/robertfmurdock/ze-great-tools?label=Release)
![NPM Version](https://img.shields.io/npm/v/@continuous-excellence/digger?label=npm%20@continuous-excellence/digger)

Get a Git release summary with contributors and story IDs. At a matching tag the report covers
that release. After the tag it covers pending work. Start at the repository root with full Git
history and release tags.

With Node.js 23+ (`node --version`), check the project launcher against the lockfile before use.
If the versions differ, check the installed command's help before using newer options.

```sh
./node_modules/.bin/digger --version
./node_modules/.bin/digger current-contribution-data . --format=json
```

If absent, npm can download this pinned example into its cache without adding a project dependency.
Alternatively use the [Java 21 distribution](#jvm-distribution-alternative).

```sh
npx --package=@continuous-excellence/digger@5.29.0 digger current-contribution-data . --format=json
```

Read JSON on stdout and diagnostics on stderr. Omitting `--format=json` writes a file instead.
Without `.digger`, check the default tag matching and local tags with `digger guide`.
If verification fails, resolve the reported history or publisher issue before relying on any file.

## Installation

### NPM Installation (Recommended)

You can install the tool using any NPM-like system. The npm package requires Node.js 23 or newer.

#### Local Example

```bash
npm i -D @continuous-excellence/digger # this will install it into a project as a dev dependency

./node_modules/.bin/digger current-contribution-data . --format=json
```

#### Global Example

```bash
npm i -g @continuous-excellence/digger # this will install it globally into npm

digger current-contribution-data $(pwd) # Now it should be available via NPM's path on your shell.
```

### JVM Distribution (Alternative)

For environments without Node.js, a standalone JVM distribution is available.

#### Install from GitHub Releases

Open `cli-downloads.md` on the latest [GitHub release](https://github.com/robertfmurdock/ze-great-tools/releases).
Use the version listed for digger, which can be older than the release tag. For earlier releases,
choose a tag that includes the JVM ZIP and its checksum.

```bash
VERSION=5.11.1  # Replace with the listed digger version
archive="digger-cli-${VERSION}-jvm.zip"
base="https://github.com/robertfmurdock/ze-great-tools/releases/download/${VERSION}"
curl -fLO "$base/$archive"
curl -fLO "$base/$archive.sha256"
printf '%s  %s\n' "$(cat "$archive.sha256")" "$archive" | shasum -a 256 -c - || exit 1
unzip "$archive" -d ~/.local/share/
export PATH="$HOME/.local/share/digger-cli-${VERSION}-jvm/bin:$PATH"

# Verify installation
digger --version
```

**Distribution contents:**

- `bin/digger` - Unix/Linux/macOS executable script
- `bin/digger.bat` - Windows executable script
- `lib/` - All required JVM dependencies

**Requirements:** Java Runtime Environment (JRE) 21 or higher

#### Build from Source

Alternatively, you can build the JVM distribution locally:

```bash
# Clone the repository
git clone https://github.com/robertfmurdock/ze-great-tools.git
cd ze-great-tools

# Build the JVM distribution
VERSION=1.0.0
./gradlew -Pversion="$VERSION" :command-line-tools:digger-cli:jvmDistZip

# Extract to installation directory
unzip command-line-tools/digger-cli/build/distributions/digger-cli-${VERSION}-jvm.zip -d ~/.local/share/

# Add to PATH
export PATH="$HOME/.local/share/digger-cli-${VERSION}-jvm/bin:$PATH"
digger --version
```

### Migration from `git-digger`

The package has been renamed to `@continuous-excellence/digger`. The old `git-digger` package is deprecated. To migrate:

```bash
# Uninstall old package
npm uninstall git-digger

# Install new scoped package
npm install @continuous-excellence/digger
```

The CLI command remains `digger` - no changes needed to your scripts or workflows.

## Commands

Both reports now divide credit at matching lightweight and annotated tags by default. To count only annotated
releases, use `--annotated-tags-only` or set `"annotatedTagsOnly": true` in the target repository's `.digger`.
Either flag overrides the file. Use `--no-annotated-tags-only` to include lightweight tags again.

Both contribution commands and `release` verify release tags against the sole configured Git remote by default.
With multiple remotes, choose the publisher with `--tag-remote=origin`. Use `--no-require-fresh-tags` for a local
report or `--require-fresh-tags` to override a local-only file setting.
Verification needs noninteractive access and times out after 30 seconds.

To make any warning fail the report, add `--warnings-as-errors=true` or set `"warningsAsErrors": true` in `.digger`.
The flag overrides the file. The command prints each warning, then exits 1 without writing data. With
`--format=json` it returns code `WARNINGS_AS_ERRORS`.

Patterns and the label can also be set in a `.digger` file or a shared `.ze-great-tools`/`.zegreattools`/`.zgt` file
in the repository; see the [Digger Guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md) for
precedence, and the [convention file schemas](../../docs/convention-file-schemas.md) for editor validation.

### Generate Settings File

The `generate-settings-file` command prints Digger's default settings under a `$schema` reference, so editors can
validate the file (see the [convention file schemas](../../docs/convention-file-schemas.md)). Add `--file` to write them
to `.digger` in the current directory (or `--file=<name>` for another file there), then edit what you need:

```bash
digger generate-settings-file --file
```

If the target file already has content, the command stops, even when printing. Add `--merge=true` to keep that file's
values and keys, fill in missing defaults, and update a recognized `$schema` reference. To write one shared file for
both tools, run both generators on it, in either order:

```bash
tagger generate-settings-file --file=.zgt
digger generate-settings-file --file=.zgt --merge=true
```

### Read one release

`digger release .` prints the current contribution in a JSON success envelope. Choose a specific
release by its exact tag to exclude later work. For example, in this repository:

```shell
digger release . --tag=5.11.2 --only=authors
digger release . --tag=5.11.2 --only=stories
digger release . --tag=5.11.2 --include-commit-ids
```

The first two commands print the boundaries and one list, including an empty array if nothing matches.
The third prints the whole summary with a newest-first `commitIds` array. Use `git show <id>`
to inspect which change altered a story or read its attribution trailers. A story mention alone
cannot establish delivery. With `--format=text`, the command writes `release.json` by default.

A named query requires complete history and a matching tag reachable from HEAD. When several tags
name the same commit, use the one Digger selects in the history report. Check the previous release
against your records before trusting the result. Local tags may be missing.

Set `releaseTag` and `releaseOnly` in `.digger` for release queries. Explicit `--tag` and
`--only=summary|authors|stories` override the corresponding settings. For all three report commands,
`--include-commit-ids` and `--no-include-commit-ids` override `includeCommitIds` (default false).
A projection includes only the requested list and boundaries.

### Current Contribution Data

The `current-contribution-data` command will collect the most recent contribution to the repository.

When HEAD is at the latest matching tag, the report covers the release ending there. After another commit,
it covers the work since that tag. To look up an earlier release, use `digger release . --tag=<tag>`.
On a prospective merge commit the result includes unreleased target-branch work. A final squash or
rebase can change the evidence. `previousTagName` and `previousTagCommit` identify the excluded
release. The report omits both when it finds no earlier boundary.

#### Output

The contribution data JSON is created at `./currentContributionData.json`.

It will include all fields
listed [here](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt).

Any "Instant" in the specification is an ISO 8601 date-time. Any Duration is an ISO 8601 duration.

### All Contribution Data

The `all-contribution-data` command will collect all the contributions in the git repository.

This is calculated by subdividing the repository by its tags, and each section becomes a contribution.

#### Output

The contribution data JSON is created at `./allContributionData.json`, as a JSON array.

It will include all fields
listed [here](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt).

Any "Instant" in the specification is an ISO 8601 date-time. Any Duration is an ISO 8601 duration.

## Transparency and Audit

The `--show-commands` flag prints all git commands to stderr before execution, providing transparency for security
audits and troubleshooting:

```bash
digger --show-commands current-contribution-data $(pwd) --require-fresh-tags
# stderr output: git tag --list --sort=refname --sort=-taggerdate ...
# stderr output: git remote
# stderr output: git ls-remote --tags -- origin
# stderr output: git --no-pager log --format=%H%n%ae%n...
# stdout: Data written to currentContributionData.json
```

**Use cases:**

- Security audits: Verify exactly what git operations digger performs
- Troubleshooting: Debug unexpected results by seeing git command sequence
- CI/CD transparency: Log all git interactions for compliance or debugging

The flag works with all subcommands and doesn't affect stdout (normal output remains clean for scripting).

## Structured Output

All three commands support structured output via the `--format` flag. Use `--format=json` for advanced build automation
that
needs explicit status envelopes and error handling.

### Format Options

- `--format=text` writes JSON to a file and prints confirmation. The current and all reports use this by default.
- `--format=json` prints a JSON status envelope on stdout. The release query uses this by default.

### Text Mode (Default)

**Example command:**

```bash
digger current-contribution-data $(pwd)
```

**Output:**

```
Data written to currentContributionData.json
```

The JSON data is written to `currentContributionData.json` (or the file specified by `--output-file`).

### Credit a tagged release

Start with the previous and target release tags from your release records. In a full checkout, verify both
tags resolve to the expected commits. For example, in this repository, run these checks before reporting 5.11.2.

```bash
git rev-parse --is-shallow-repository  # expect false
git rev-parse --verify 'refs/tags/5.11.1^{commit}'
git rev-parse --verify 'refs/tags/5.11.2^{commit}'
```

If the checkout is shallow, run `git fetch --unshallow --tags origin`. For missing tags in a full checkout,
run `git fetch --tags origin`. Substitute your trusted remote and repeat the checks. Stop if either boundary
is missing or unexpected. A missing previous tag can include earlier work even when the target tag appears.

Follow the [release credit example](../../docs/cli-json-schemas.md#credit-a-tagged-release) to select exactly
one window with Bash and jq, read its email addresses and story IDs, and check the range against Git.
Use `digger release . --tag=5.11.2` to retrieve just that window even when HEAD has moved on.

For other automation tasks, see the [parsing examples](../../docs/cli-json-schemas.md#parsing-examples)
for story IDs, author addresses and version markers.

## Help

For a full listing of the available options in the program, please use the built-in help command.

```bash
digger --help
digger current-contribution-data --help
digger all-contribution-data --help
digger release --help
```

For fit-assessment guidance and workflow recommendations:

```bash
digger guide
```

Documentation is also available as markdown files in the repository:

- [Digger Guide](../../tools/digger-guide/src/commonMain/resources/help/digger-guide.md) - Fit assessment, philosophy,
  and workflow guidance
- [Digger Help](src/commonMain/resources/help/digger.md) - Main command overview and options
- [Current Contribution Data Help](src/commonMain/resources/help/current-contribution-data.md) - Command details and
  output format
- [All Contribution Data Help](src/commonMain/resources/help/all-contribution-data.md) - Command details and output
  format

## Security & Provenance

- **NPM Build Provenance**: Published releases of `@continuous-excellence/digger` include cryptographic build provenance
  attestations (`--provenance`) signed by Sigstore via GitHub Actions OIDC.
- **Git CLI Execution Safety**: Process execution is strictly bounded. Git commands are invoked directly without
  intermediate shells (`shell: false`, `windowsHide: true`) and arguments are structured as immutable lists rather than
  interpolated strings.
- **Runtime Auditing**: Use `--show-commands` to log every Git command executed to `stderr`.
- **Details**: See [SECURITY.md](../../SECURITY.md) and [socket.yml](../../socket.yml) for repository capability
  declarations.

## License

MIT - see [LICENSE](../../LICENSE) for details.
