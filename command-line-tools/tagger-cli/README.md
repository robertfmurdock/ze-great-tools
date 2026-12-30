# Tagger CLI

![GitHub tag (latest by date)](https://img.shields.io/github/v/tag/robertfmurdock/ze-great-tools?label=Release)
![NPM Version](https://img.shields.io/npm/v/@continuous-excellence/tagger?label=npm%20@continuous-excellence/tagger)

Calculate the next semantic version from Git tags and commit messages without creating or pushing a tag.
Start at the repository root with full Git history and release tags.

With Node.js 23+ (`node --version`), check the project launcher against the lockfile before use.
If the versions differ, check the installed command's help before using newer options.

```sh
./node_modules/.bin/tagger --version
./node_modules/.bin/tagger calculate-version --format=json
```

If absent, npm can download this pinned example into its cache without adding a project dependency.
Alternatively use the [Java 21 distribution](#jvm-distribution).

```sh
npx --package=@continuous-excellence/tagger@5.29.0 tagger calculate-version --format=json
```

Read the decision on stdout and diagnostics on stderr. Without `.tagger`, check the defaults in
`tagger calculate-version --help`. For errors or unexpected snapshots, check the reported reason,
branch and tag history before attempting a release.

## Installation

Tagger is available as both an npm package and a JVM distribution.

### NPM Installation

You can install the tool using any NPM-like system. The npm package requires Node.js 23 or newer.

#### Local Example

```bash
npm i -D @continuous-excellence/tagger # this will install it into a project as a dev dependency

./node_modules/.bin/tagger calculate-version --format=json
```

#### Global Example

```bash
npm i -g @continuous-excellence/tagger # this will install it globally into npm

tagger calculate-version # Now it should be available via NPM's path on your shell.
```

#### Migration from `git-semver-tagger`

The package has been renamed to `@continuous-excellence/tagger`. The old `git-semver-tagger` package is deprecated. To
migrate:

```bash
# Uninstall old package
npm uninstall git-semver-tagger

# Install new scoped package
npm install @continuous-excellence/tagger
```

The CLI command remains `tagger` - no changes needed to your scripts or workflows.

### JVM Distribution

For environments without Node.js or when you prefer a JVM-based tool, pre-built JVM distributions are available.

#### Install from GitHub Releases

Open `cli-downloads.md` on the latest [GitHub release](https://github.com/robertfmurdock/ze-great-tools/releases).
Use the version listed for tagger, which can be older than the release tag. For earlier releases,
choose a tag that includes the JVM ZIP and its checksum.

```bash
VERSION=5.11.1  # Replace with the listed tagger version
archive="tagger-cli-${VERSION}-jvm.zip"
base="https://github.com/robertfmurdock/ze-great-tools/releases/download/${VERSION}"
curl -fLO "$base/$archive"
curl -fLO "$base/$archive.sha256"
printf '%s  %s\n' "$(cat "$archive.sha256")" "$archive" | shasum -a 256 -c - || exit 1
unzip "$archive" -d ~/.local/share/
export PATH="$HOME/.local/share/tagger-cli-${VERSION}-jvm/bin:$PATH"

# Verify installation
tagger --version
```

**Distribution contents:**

- `bin/tagger` - Shell script wrapper for Unix-like systems
- `bin/tagger.bat` - Batch script wrapper for Windows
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
./gradlew -Pversion="$VERSION" :command-line-tools:tagger-cli:jvmDistZip

# Extract the distribution
unzip command-line-tools/tagger-cli/build/distributions/tagger-cli-${VERSION}-jvm.zip -d ~/.local/share/

# Add to PATH
export PATH="$HOME/.local/share/tagger-cli-${VERSION}-jvm/bin:$PATH"
tagger --version
```

## Commands

### Calculate Version

The `calculate-version` command will generate a new version number based on all of the commits since the last tag, and
output as a string.

**Basic usage:**

```bash
tagger calculate-version
```

**Output:** `1.2.3-SNAPSHOT`

### Tag

After creating an annotated tag, `tag` pushes **all local tags** by default to Git’s configured push destination.
Preview with `tagger tag --version 1.2.1 --push-scope=requested --dry-run=true`. Remove the dry-run flag to push
only that tag. The Action accepts `push-scope: requested`. Both inherit `"pushScope": "requested"` from `.tagger`
when omitted. A matching local tag returns success without pushing. Check the remote to confirm delivery.

We recommend this command only is run after the build is validated. Use discernment to decide if it should happen before
publication of artifacts, or afterward.

**Basic usage:**

```bash
tagger tag --version 1.2.3 --release-branch main
```

For complete option documentation and automation guidance, run `tagger calculate-version --help` or `tagger tag --help`.

### GitHub Action

The repository root provides a composite action wrapping the published NPM
package. Check out the repository with `fetch-depth: 0`, then use `uses:
robertfmurdock/ze-great-tools@main` with `command: calculate-version` (the
default) or `command: tag`. The action exposes `version` and `snapshot`
outputs plus `outcome` for calculation, preview, skip or CLI success. See
the [GitHub Actions example](../../examples/github-actions-action/README.md)
for a build and tag preview.

## Configuration File

Tagger supports a `.tagger` JSON configuration file at your repository root to eliminate repetitive command-line
options.

### Creating a Configuration File

Generate a template with default values:

```bash
tagger generate-settings-file --file
```

This creates `.tagger` in the current directory, starting with a `$schema` reference so editors can validate it (see the
[convention file schemas](../../docs/convention-file-schemas.md); Tagger reads `$schema` in `.tagger` from release
3.11.0). Edit it to customize behavior. (`--file=''` is also supported for backward compatibility.) Use
`--file=.zgt` to write a shared file that Digger's generator can merge into, in either order. Tagger will not write into
`.digger`.

**Print to stdout without creating file:**

```bash
tagger generate-settings-file
```

**Merge new defaults into existing file:**

```bash
tagger generate-settings-file --file --merge
```

Merging keeps the file's values, keys, and key order, fills in missing defaults, and points a recognized `$schema` at
the
schema matching the file. Keys Tagger does not know are kept, so a misspelled or removed setting still fails with an
error
naming it.

### Configuration Options

The `.tagger` file supports these fields:

```json
{
  "releaseBranch": "main",
  "implicitPatch": true,
  "allowDetachedHead": false,
  "forceSnapshot": false,
  "majorRegex": "\\[major\\]",
  "minorRegex": "\\[minor\\]|\\[feature\\]",
  "patchRegex": "\\[patch\\]|\\[fix\\]|\\[bug\\]",
  "noneRegex": "\\[none\\]",
  "versionRegex": null,
  "userName": null,
  "userEmail": null,
  "warningsAsErrors": false
}
```

**Field descriptions:**

- `releaseBranch`: Branch name for release versions (other branches get -SNAPSHOT)
- `implicitPatch`: Auto-bump patch version when no version-tagged commits exist (default: true)
- `allowDetachedHead`: Allow version calculation in detached HEAD state (default: false)
- `forceSnapshot`: Always add -SNAPSHOT suffix regardless of conditions (default: false)
- `majorRegex`: Pattern to detect major version bumps in commit subjects
- `minorRegex`: Pattern to detect minor version bumps
- `patchRegex`: Pattern to detect patch version bumps
- `noneRegex`: Pattern to detect commits that don't affect version
- `versionRegex`: Unified regex with named groups (major, minor, patch, none). Overrides individual regex patterns if
  set. It may match anywhere in the commit subject; the highest-priority group that matches wins.
- `userName`: Git user name for creating tags (defaults to git config)
- `userEmail`: Git user email for creating tags (defaults to git config)
- `warningsAsErrors`: Enable strict mode - treat warnings as errors (exit non-zero) (default: false).
  See [Warnings and Strict Mode](#warnings-and-strict-mode) for details.

Version patterns are matched against the commit subject and ignore case, so `feat:` also matches `FEAT:`. Wrap the
part that must match exact case in `(?-i:...)`, for example `(?-i:BREAKING)`.

**Note:** Command-line options always override `.tagger` file settings.

Tagger also reads `.digger` (semver patterns only) and one shared `.ze-great-tools`, `.zegreattools`, or `.zgt` file,
which can hold any Tagger or Digger setting. Precedence: command-line options, `.tagger`, `.digger`, the shared file,
then defaults. All files are read from the target repository.

For editor completion and validation of these files, see
the [convention file schemas](../../docs/convention-file-schemas.md).

### Example Workflows

**Minimal config for standard workflow:**

```json
{
  "releaseBranch": "main"
}
```

Then use simplified commands:

```bash
tagger calculate-version  # no --release-branch needed
tagger tag --version 1.2.3  # no --release-branch needed
```

**Custom regex patterns for your commit convention:**

```json
{
  "releaseBranch": "production",
  "majorRegex": "\\b(?-i:BREAKING)[: ]",
  "minorRegex": "\\bfeat[:(]",
  "patchRegex": "\\bfix[:(]"
}
```

## Transparency and Audit

The `--show-commands` flag prints all git commands to stderr before execution, providing transparency for security
audits
and troubleshooting:

```bash
tagger --show-commands calculate-version
# stderr output: git --no-pager log --format=%H%n%ae%n...
# stderr output: git status --porcelain=2 --branch --ahead-behind
# stdout: 1.2.3-SNAPSHOT
```

**Use cases:**

- Security audits: Verify exactly what git operations tagger performs
- Troubleshooting: Debug unexpected version calculations by seeing git command sequence
- CI/CD transparency: Log all git interactions for compliance or debugging

The flag works with all subcommands and doesn't affect stdout (version output remains clean for scripting).

## Structured Output

Both commands support structured output via the `--format` flag. Use `--format=json` for advanced build automation that
needs explicit status envelopes and error handling.

### Format Options

- `--format=text` (default): Human-readable text output
- `--format=json`: Structured JSON output

### Calculate Version JSON Output

**Example command:**

```bash
tagger calculate-version --format=json
```

**Success response:**

```json
{
  "status": "success",
  "data": {
    "version": "1.2.3-SNAPSHOT",
    "snapshot": true,
    "snapshotReasons": [
      "DIRTY",
      "AHEAD"
    ]
  }
}
```

**Error response:**

```json
{
  "status": "error",
  "error": "HEAD is detached (not pointing at any branch)",
  "code": "CONFIGURATION_ERROR"
}
```

### Tag JSON Output

**Example command:**

```bash
tagger tag --version 1.2.3 --release-branch main --format=json
```

**Success response:**

```json
{
  "status": "success",
  "data": {
    "tag": "1.2.3"
  }
}
```

**Error response:**

```json
{
  "status": "error",
  "error": "Failed to create tag",
  "code": "TAG_ERROR"
}
```

### Stop publication on a conflicting tag

Use `--fail-on-tag-conflict=true` to fail a release when HEAD has a different tag and lacks the requested
one. With `1.0.3` on HEAD, requesting `1.0.9` reports both names and exits 1, even in a dry run or on the
wrong branch. With warnings allowed, a wrong branch alone returns `{"status":"skipped","reason":"..."}`
and exits 0. Strict warnings make that skip an error.

Fetch the tags before running this check. It only sees local refs. Snapshot versions still skip tagging.
Strict configuration warnings can stop the command earlier, so specify the push scope explicitly.
For a release job with Git identity and push access, set `VERSION` to the calculated release version.
This Bash example uses `jq` and your project's `publish-artifacts` command.

```bash
set -e
result=$(tagger tag --version "$VERSION" --release-branch main --push-scope=requested \
  --fail-on-tag-conflict=true --warnings-as-errors=false --format=json)
if [ "$(jq -er '.status' <<<"$result")" = success ]; then
  publish-artifacts "$VERSION"
fi
```

A conflict stops the assignment. A skip bypasses publication. A matching local tag counts as success
without another push. Verify the remote ref separately if your job needs proof of delivery.

Upgrade JSON readers and any [Tagger Action](../../examples/github-actions-action/README.md) before setting
`"failOnTagConflict": true` in `.tagger` or a shared convention file. Older Actions can reject `skipped`.
Omitting the setting or overriding it with `--fail-on-tag-conflict=false` keeps the original behavior.
With warnings allowed, even a conflict then returns `TAG_ERROR` with exit 0.

### Build Automation Examples

**Extract version in GitHub Actions:**

```yaml
- name: Calculate version
  id: version
  run: |
    VERSION=$(tagger calculate-version)
    echo "version=$VERSION" >> $GITHUB_OUTPUT

- name: Use version
  run: echo "Building version ${{ steps.version.outputs.version }}"
```

**Extract version in bash:**

```bash
# Get version directly (text format, detailed status goes to stderr)
VERSION=$(tagger calculate-version)
echo "Building version: $VERSION"

# Use JSON format for complex scripting that needs to handle errors programmatically
if ! OUTPUT=$(tagger calculate-version --format=json 2>&1); then
  STATUS=$(echo "$OUTPUT" | jq -r '.status')
  if [ "$STATUS" = "error" ]; then
    ERROR_MSG=$(echo "$OUTPUT" | jq -r '.error')
    echo "Version calculation failed: $ERROR_MSG"
    exit 1
  fi
fi
```

**Error handling:**

```bash
OUTPUT=$(tagger calculate-version --format=json 2>&1)
STATUS=$(echo "$OUTPUT" | jq -r '.status')

if [ "$STATUS" = "error" ]; then
  ERROR_MSG=$(echo "$OUTPUT" | jq -r '.error')
  ERROR_CODE=$(echo "$OUTPUT" | jq -r '.code')
  echo "Error ($ERROR_CODE): $ERROR_MSG"
  exit 1
fi
```

## Warnings and Strict Mode

Tagger emits warnings to stderr when it detects potentially risky conditions. By default, warnings don't fail the
build (exit 0), but you can enable strict mode to treat warnings as errors.

### Warning Classes

#### Deprecation Warnings

Issued when using deprecated flags or options:

```
⚠️  --disable-detached is deprecated and will be removed in a future version. Use --allow-detached-head=false instead.
```

**Cause:** Using old CLI syntax that's scheduled for removal.

**Action:** Update your commands or config files to use the replacement option.

#### Release Risk Warnings

Issued when potentially unsafe operations are explicitly allowed:

```
⚠️  Running with allowDetachedHead on release branch. This may produce inconsistent versions if tags are not synchronized.
```

**Cause:** Using `--allow-detached-head` on a release branch in detached HEAD state.

**Action:** Consider whether detached HEAD is appropriate for your workflow. For CI builds on release branches, this
usually indicates a configuration issue.

#### Policy Violation Warnings (tag command)

By default, `tag` warns when policy prevents tagging. The [conflict option](#stop-publication-on-a-conflicting-tag)
can make a different tag on HEAD fatal independently of strict mode.

```
skipping tag due to not on release branch main - branch was feature/xyz
```

**Cause:** Attempting to create a release tag from a non-release branch, a commit that's already tagged, or a snapshot
version.

**Action:** Switch to the release branch, use `--release-branch` with the correct branch name, or adjust your tagging
workflow.

### Strict Mode (warningsAsErrors)

Strict mode fails builds on warnings. In 5.x, choose provenance explicitly for both calculation and tagging.
For tagging, also choose push scope and conflict checking. Omitting these settings warns about the v6 defaults.
The examples below opt into those defaults. Keep the calculation record with the build and tag the tested commit.

Strict mode only controls policy warnings. Git operation failures, such as an annotated tag that cannot be created or
pushed, always exit with a nonzero status regardless of the `warningsAsErrors` setting.

**Command-line flag:**

```bash
tagger calculate-version --provenance=required --warnings-as-errors=true
tagger tag --version 1.2.3 --provenance=required --push-scope=requested --fail-on-tag-conflict=true --warnings-as-errors=true
```

**Configuration file:**

```json
{
  "provenance": "required",
  "pushScope": "requested",
  "failOnTagConflict": true,
  "warningsAsErrors": true
}
```

**Behavior changes with strict mode enabled:**

1. **Exit code**: Changes from 0 to 1 when warnings are present
2. **JSON output**: `calculate-version` returns error status instead of success when warnings escalate:
   ```json
   {
     "status": "error",
     "error": "Warnings escalated to errors because warningsAsErrors is enabled: ⚠️  Running with allowDetachedHead on release branch...",
     "code": "WARNINGS_AS_ERRORS"
   }
   ```
3. **Stderr diagnostics**: Warnings remain visible for troubleshooting

**Build automation example:**

```bash
# Strict mode catches deprecation warnings before they become breaking changes
tagger calculate-version --warnings-as-errors --format=json > version.json

if [ $? -ne 0 ]; then
  echo "Version calculation failed or warnings present:"
  cat version.json | jq -r '.error, .warnings[]?'
  exit 1
fi
```

**When to use strict mode:**

- Automated build pipelines where warnings indicate configuration drift
- During migration from deprecated options (fail fast on old syntax)
- When enforcing "clean build" policies across teams

**When NOT to use strict mode:**

- Local development workflows where warnings are informational
- Gradual rollout of new configuration options
- When using `allowDetachedHead` intentionally and warnings are expected

## Common Errors and Troubleshooting

### Lightweight Tags

**Error:** `found N tag(s) (...) but it is/they are lightweight.`

**Cause:** Tagger requires annotated tags (created with `git tag -a`) because they store metadata like tagger name,
email, and timestamp. Lightweight tags (created with `git tag <name>`) don't include this information.

**Solution:** Recreate the tag(s) as annotated tags. The error message will provide exact commands, for example:

```bash
git tag -d 1.0.0
git tag -a 1.0.0 <sha> -m "1.0.0"
git push --force origin 1.0.0
```

Replace `<sha>` with the commit hash where the tag should point (often the same commit the lightweight tag pointed to).

### Permission Errors When Pushing Tags

**Error:** `Command failed: git push --tags (exit code 128)` or `exit code 403`

**Common causes:**

- The account running tagger doesn't have push permission on the repository
- CI/CD pipelines often use restricted service accounts by default

**Solutions:**

**For Azure DevOps:**

1. Go to Project Settings → Repositories → Security
2. Find the Build Service identity (e.g., `<Project Name> Build Service`)
3. Grant both `Contribute` and `Create tag` permissions
4. Ensure "Allow scripts to access the OAuth token" is enabled in your pipeline YAML:
   ```yaml
   - checkout: self
     persistCredentials: true
   ```

**For GitHub Actions:**

1. Add write permissions to your workflow job:
   ```yaml
   jobs:
     build:
       permissions:
         contents: write  # Required for pushing tags
   ```
2. Ensure you're not using a read-only `GITHUB_TOKEN`

**For GitLab CI:**

```yaml
variables:
  GIT_STRATEGY: clone

before_script:
  - git config --global user.email "ci@example.com"
  - git config --global user.name "CI Bot"
```

### No Tags Exist

**Error:** `repository has no tags.`

**Cause:** This is a new repository or no tags have been created yet.

**Solution:** Create an initial tag manually to establish the version baseline:

```bash
git tag -a 0.1.0 -m "Initial version"
git push origin 0.1.0
```

After this, tagger can calculate subsequent versions automatically.

### Help

For detailed option documentation, snapshot reason explanations, and structured output field definitions, use the
built-in help:

```bash
tagger --help
tagger calculate-version --help
tagger tag --help
```

Documentation is also available as markdown files in the repository:

- [Tagger Guide](../../tools/tagger-guide/src/commonMain/resources/help/tagger-guide.md) - Fit assessment, philosophy,
  and workflow guidance
- [Tagger Help](src/commonMain/resources/help/tagger.md) - Main command overview and options
- [Calculate Version Help](src/commonMain/resources/help/calculate-version.md) - Snapshot reasons, remediation, and
  version calculation details
- [Tag Help](src/commonMain/resources/help/tag.md) - Workflow, version override guidance, and tagging options

## Security & Provenance

- **NPM Build Provenance**: Published releases of `@continuous-excellence/tagger` include cryptographic build provenance
  attestations (`--provenance`) signed by Sigstore via GitHub Actions OIDC.
- **Git CLI Execution Safety**: Process execution is strictly bounded. Git commands are invoked directly without
  intermediate shells (`shell: false`, `windowsHide: true`) and arguments are structured as immutable lists rather than
  interpolated strings.
- **Runtime Auditing**: Use `--show-commands` to log every Git command executed to `stderr`.
- **Details**: See [SECURITY.md](../../SECURITY.md) and [socket.yml](../../socket.yml) for repository capability
  declarations.

## License

MIT - see [LICENSE](../../LICENSE) for details.
