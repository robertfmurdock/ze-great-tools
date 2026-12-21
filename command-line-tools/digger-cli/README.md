# Digger CLI

![GitHub tag (latest by date)](https://img.shields.io/github/v/tag/robertfmurdock/ze-great-tools?label=Release)
![NPM Version](https://img.shields.io/npm/v/@continuous-excellence/digger?label=npm%20@continuous-excellence/digger)

A program for extracting 'contribution data' from git repositories into JSON files.

## Installation

### NPM Installation (Recommended)

You can install the tool using any NPM-like system. The npm package requires Node.js 23 or newer.

#### Local Example

```bash
npm i -D @continuous-excellence/digger # this will install it into a project as a dev dependency

npx digger current-contribution-data $(pwd) # You can use npx to run a project's programs easily
```

#### Global Example

```bash
npm i -g @continuous-excellence/digger # this will install it globally into npm

digger current-contribution-data $(pwd) # Now it should be available via NPM's path on your shell.
```

### JVM Distribution (Alternative)

For environments without Node.js, a standalone JVM distribution is available.

#### Install from GitHub Releases

Download the latest release from [GitHub Releases](https://github.com/robertfmurdock/ze-great-tools/releases):

```bash
# Download the latest version (replace 3.1.2 with current version)
VERSION=3.1.2
curl -L -O https://github.com/robertfmurdock/ze-great-tools/releases/download/${VERSION}/digger-cli-jvm.zip

# Verify checksum (optional but recommended)
curl -L -O https://github.com/robertfmurdock/ze-great-tools/releases/download/${VERSION}/digger-cli-jvm.zip.sha256
sha256sum -c digger-cli-jvm.zip.sha256

# Extract to installation directory
unzip digger-cli-jvm.zip -d ~/.local/share/

# Add to PATH (add this line to your ~/.bashrc or ~/.zshrc)
export PATH="$HOME/.local/share/digger-cli-jvm/bin:$PATH"

# Verify installation
digger --version
```

**Distribution contents:**

- `bin/digger` - Unix/Linux/macOS executable script
- `bin/digger.bat` - Windows executable script
- `lib/` - All required JVM dependencies

**Requirements:** Java Runtime Environment (JRE) 8 or higher

#### Build from Source

Alternatively, you can build the JVM distribution locally:

```bash
# Clone the repository
git clone https://github.com/robertfmurdock/ze-great-tools.git
cd ze-great-tools

# Build the JVM distribution
./gradlew :command-line-tools:digger-cli:jvmDistZip

# Extract to installation directory
unzip command-line-tools/digger-cli/build/distributions/digger-cli-jvm.zip -d ~/.local/share/

# Add to PATH
export PATH="$HOME/.local/share/digger-cli-jvm/bin:$PATH"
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

Both contribution commands use local tags by default. Add `--require-fresh-tags` to verify release tags against
the sole configured Git remote. With multiple remotes, choose the publisher with `--tag-remote=origin`.
Verification needs noninteractive access and times out after 30 seconds.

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

### Current Contribution Data

The `current-contribution-data` command will collect the most recent contribution to the repository.

The most recent contribution is calculated by looking for the most recent, non-HEAD tag, and then including every commit
after that until the current HEAD.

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

Both commands support structured output via the `--format` flag. Use `--format=json` for advanced build automation that
needs explicit status envelopes and error handling.

### Format Options

- `--format=text` (default): Writes JSON to a file and prints a confirmation message
- `--format=json`: Outputs structured JSON to stdout wrapped in a status envelope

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

### JSON Mode

**Example command:**

```bash
digger current-contribution-data $(pwd) --format=json
```

**Success response:**

```json
{
  "status": "success",
  "data": {
    "storyId": "STORY-123",
    "contributors": [
      {
        "email": "user@example.com",
        "name": "John Doe"
      }
    ],
    "commits": [
      {
        "sha": "abc123",
        "message": "[STORY-123] [patch] Fix bug",
        "dateTime": "2026-05-19T10:30:00Z"
      }
    ],
    "semver": "Patch",
    "label": "my-project",
    "firstCommitDateTime": "2026-05-19T10:30:00Z",
    "lastCommitDateTime": "2026-05-19T10:30:00Z",
    "ease": 3
  }
}
```

The `data` field contains the contribution data object.
See [ContributionDataJson.kt](../../tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt)
for the complete schema, or use `current-contribution-data --help` for field descriptions.

### AllContributionData JSON Mode

**Example command:**

```bash
digger all-contribution-data $(pwd) --format=json
```

**Success response:**

```json
{
  "status": "success",
  "data": [
    {
      "storyId": "STORY-123",
      "contributors": [],
      "commits": [],
      "semver": "Patch",
      "label": "my-project",
      "firstCommitDateTime": "2026-05-19T10:30:00Z",
      "lastCommitDateTime": "2026-05-19T10:30:00Z",
      "ease": 3
    }
  ]
}
```

(Additional contribution objects omitted for brevity)

The `data` field contains an array of contribution data objects, one for each contribution period. Use
`all-contribution-data --help` for more details.

### Build Automation Examples

**Extract story ID in GitHub Actions:**

```yaml
- name: Get current contribution
  id: contribution
  run: |
    STORY_ID=$(digger current-contribution-data $(pwd) --format=json | jq -r '.data.storyId')
    echo "story-id=$STORY_ID" >> $GITHUB_OUTPUT

- name: Use story ID
  run: |
    echo "Current story: ${{ steps.contribution.outputs.story-id }}"
```

**Extract contributor list in bash:**

```bash
# Get contributors
CONTRIBUTORS=$(digger current-contribution-data $(pwd) --format=json | jq -r '.data.contributors[].name')

echo "Contributors:"
echo "$CONTRIBUTORS"
```

**Check semver type:**

```bash
OUTPUT=$(digger current-contribution-data $(pwd) --format=json 2>/dev/null)
SEMVER=$(echo "$OUTPUT" | jq -r '.data.semver')

case "$SEMVER" in
  "Major")
    echo "Breaking change detected"
    ;;
  "Minor")
    echo "New feature detected"
    ;;
  "Patch")
    echo "Bug fix detected"
    ;;
  "None")
    echo "No version bump"
    ;;
esac
```

**Extract all story IDs:**

```bash
# Get all contributions and extract story IDs
STORY_IDS=$(digger all-contribution-data $(pwd) --format=json | jq -r '.data[].storyIds[]?' | sort -u)

echo "All story IDs:"
echo "$STORY_IDS"
```

## Help

For a full listing of the available options in the program, please use the built-in help command.

```bash
digger --help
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
