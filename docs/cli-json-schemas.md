# CLI JSON Output Schemas

This document describes the Tagger and Digger CLI responses when using `--format=json`.

## Common Response Structure

Commands use these envelopes for success and error. See [tag](#tag) for policy skips and previews.

### Success Response

```json
{
  "status": "success",
  "data": {
    ...command-specific data...
  }
}
```

### Error Response

```json
{
  "status": "error",
  "error": "Human-readable error message",
  "code": "ERROR_CODE_CONSTANT"
}
```

## Tagger CLI

### calculate-version

Returns version information including snapshot status and reasons.

**Schema:**

```typescript
{
  status: "success",
  data: {
    version: string,           // Semantic version string (e.g., "1.2.3-SNAPSHOT")
    snapshot: boolean,         // true if this is a snapshot version
    provenanceFile?: string,   // Record path for a stable calculation with provenance enabled
    snapshotReasons?: string[], // Omitted when empty
    warnings?: string[]         // Omitted when empty
  }
}
```

**Example:**

```json
{
  "status": "success",
  "data": {
    "version": "1.2.3-SNAPSHOT",
    "snapshot": true,
    "snapshotReasons": ["DIRTY", "AHEAD"]
  }
}
```

**Snapshot Reasons:**

- `DIRTY`: Working directory has uncommitted changes
- `AHEAD`: Local branch is ahead of remote
- `BEHIND`: Local branch is behind its upstream
- `FORCED`: Snapshot mode was requested
- `NOT_RELEASE_BRANCH`: Current branch differs from the release branch
- `NO_NEW_VERSION`: Calculated version matches the previous version

**Error Codes:**

- `CONFIGURATION_ERROR`: Invalid configuration or repository state
- `WARNINGS_AS_ERRORS`: A warning prevented version calculation from succeeding

### tag

Creates a git tag and optionally pushes it to the remote.

**Schema:**

```typescript
{
  status: "success",
  data: {
    tag: string  // The requested tag, including an existing local match
  }
}
```

**Example:**

```json
{
  "status": "success",
  "data": {
    "tag": "1.2.3"
  }
}
```

**Error Codes:**

Git failures and tagging policy errors return `TAG_ERROR` and exit 1. By default, a different tag
on HEAD without the requested release tag is an error even in a dry run. With
`--fail-on-tag-conflict=false`, policy skips return `TAG_ERROR` and exit 0 when warnings are allowed.

With the Tools 6 defaults, a policy skip such as being on a different branch exits 0 and returns

```json
{
  "status": "skipped",
  "reason": "skipping tag due to not on release branch main - branch was feature"
}
```

Strict warnings still turn skips into errors. Successful dry runs print a text preview even in JSON mode.
For a real
attempt, [gate publication on success](../command-line-tools/tagger-cli/README.md#stop-publication-on-a-conflicting-tag).

## Digger CLI

Digger verifies tags against the publisher by default. Use `--no-require-fresh-tags` for a local report.
When verification fails, all reports exit unsuccessfully and return an error envelope without `data`.
The `code` distinguishes `TAG_MISMATCH`, `TAG_AUTHENTICATION_FAILED`, `TAG_HOST_KEY_FAILED`,
`TAG_PUBLISHER_TIMEOUT`, and `TAG_PUBLISHER_UNAVAILABLE`. Other verification errors, including ambiguous
remote selection, return `TAG_VERIFICATION_FAILED`.

### current-contribution-data

The CLI puts one contribution object in `data`. At the latest matching tag, it reports the release ending
there. Once HEAD advances, it reports subsequent work.

### all-contribution-data

The CLI puts an array of contribution objects in `data`, grouped by matching tags. The array can include
untagged work. Select a release by its exact `tagName` regardless of its position.

### release

`digger release . --tag=5.11.2` returns one contribution in `data` by default. Without a tag
or a configured `releaseTag`, the command selects the current contribution. `--only=authors`
or `--only=stories` returns `lastCommit`, available tag boundaries (`tagName`, `previousTagName`,
`previousTagCommit`) and exactly one array (`authors` or `storyIds`). An empty array is valid.

A named release fails with `UNKNOWN_RELEASE` for a missing, ineligible or unreachable name,
or `SHALLOW_HISTORY` for incomplete history. An invalid field selection returns `INVALID_PROJECTION`.
No error response contains contribution data.

### Credit a tagged release

[Check the history and both tags](../command-line-tools/digger-cli/README.md#credit-a-tagged-release) first.
In this repository, 5.11.2 follows 5.11.1. Run this Bash example at a later commit on the same branch.
If HEAD is at 5.11.2 and it is the latest matching tag, substitute `current-contribution-data` for
`all-contribution-data`.

```bash
release=5.11.2
if report=$(digger all-contribution-data . --format=json); then
  jq -e --arg tag "$release" '
    if .status != "success" then error(.error // "Digger failed") else .data end
    | if type == "array" then . else [.] end
    | map(select(.tagName == $tag))
    | if length == 1 then .[0] else error("expected one window for " + $tag) end
    | {tagName, authors, storyIds: (.storyIds // []), commitCount, firstCommit, lastCommit}
  ' <<< "$report"
else
  printf 'Digger failed: %s\n' "$report" >&2
  exit 1
fi
```

A failed command or a missing or ambiguous window stops the lookup. A selected window with no matching
IDs still has credit information. The query displays an empty array when Digger omits `storyIds`.

```json
{
  "tagName": "5.11.2",
  "authors": [
    "6215634+robertfmurdock@users.noreply.github.com",
    "codex@continuousexcellence.io",
    "rob@continuousexcellence.io"
  ],
  "storyIds": ["TOOL-134", "TOOL-136"],
  "commitCount": 5,
  "firstCommit": "0487590ee10e2dc935e0c3a3b76b6f63917fafd3",
  "lastCommit": "317a81c31b68e599ab8a2cb5fdac0b900d047964"
}
```

Check the five commits from oldest to newest, excluding 5.11.1 and including 5.11.2. Compare both endpoint
hashes and inspect the author address and full message for each commit, including `Co-authored-by` trailers.

```bash
git log --reverse --format='%H %ae%n%B' 5.11.1..5.11.2
```

The first commit mentions TOOL-134 and credits a co-author. The window records three addresses across
five commits. Addresses alone cannot establish how many people contributed or who worked on each story.
Check release records before treating a mention as proof that a change shipped.

### Contribution fields

Digger's Gradle tasks and text-mode output files contain the payload directly. See
[Read and write contributions in Kotlin](../tools/digger-plugin/README.md#read-and-write-contributions-in-kotlin)
to parse a raw file or the `data` extracted from a CLI envelope.

Each contribution includes `lastCommit` and `firstCommit` (Git IDs), `authors` (a list of email addresses)
and `commitCount` (an integer). Optional fields are omitted when absent.

- `dateTime` and `firstCommitDateTime` give the latest and earliest commit timestamps in ISO 8601 format.
- `label` is the configured string. A tagged contribution can include `tagName` and the ISO 8601 `tagDateTime`.
- `previousTagName` and `previousTagCommit` identify the excluded tag and the commit it points to.
  Both are absent in older reports and when no previous matching tag was selected.
- `commitIds` is an optional array of full Git IDs in log order, starting with `lastCommit`.
  Enable it with `--include-commit-ids`. It contains no messages or author details.
- `ease` is the highest integer ease score. `semver` is the highest-priority version marker.
- `storyIds` lists distinct IDs in order of first appearance, starting with the oldest commit.
  The default pattern reads square brackets in commit subjects.
- `storyId` joins the same IDs with a comma and space for existing consumers. Both fields are absent without IDs.

Existing scripts can keep reading `storyId`. To process IDs individually in order, use `.storyIds[]?`.

## Parsing Examples

### Using jq

```bash
# Extract version
tagger calculate-version --format=json | jq -r '.data.version'

# Check if snapshot
tagger calculate-version --format=json | jq -r '.data.snapshot'

# Get snapshot reasons
tagger calculate-version --format=json | jq -r '.data.snapshotReasons[]?'

# Extract every story ID
digger current-contribution-data . --format=json | jq -r '.data.storyIds[]?'

# Get all contributor emails
digger current-contribution-data . --format=json | jq -r '.data.authors[]'

# Get semver type
digger current-contribution-data . --format=json | jq -r '.data.semver'

# Extract all story IDs from history
digger all-contribution-data . --format=json | jq -r '.data[].storyIds[]?' | sort -u
```

### Using Node.js

```javascript
const { execSync } = require('child_process');

// Get version
const output = execSync('tagger calculate-version --format=json', { encoding: 'utf8' });
const result = JSON.parse(output);
console.log(result.data.version);

// Get contribution data
const diggerOutput = execSync('digger current-contribution-data . --format=json', { encoding: 'utf8' });
const contribution = JSON.parse(diggerOutput);
console.log(contribution.data.storyId);
```

### Using Python

```python
import json
import subprocess

# Get version
result = subprocess.run(
    ['tagger', 'calculate-version', '--format=json'],
    capture_output=True,
    text=True
)
data = json.loads(result.stdout)
print(data['data']['version'])

# Get contribution data
result = subprocess.run(
    ['digger', 'current-contribution-data', '.', '--format=json'],
    capture_output=True,
    text=True
)
contribution = json.loads(result.stdout)
print(contribution['data'].get('storyIds', []))
```

## Error Handling

All errors in JSON mode return valid JSON with error information:

```json
{
  "status": "error",
  "error": "Human-readable error message",
  "code": "ERROR_CODE_CONSTANT"
}
```

**Error handling example (bash):**

```bash
OUTPUT=$(tagger calculate-version --format=json 2>&1)
STATUS=$(echo "$OUTPUT" | jq -r '.status')

if [ "$STATUS" = "error" ]; then
  ERROR_MSG=$(echo "$OUTPUT" | jq -r '.error')
  ERROR_CODE=$(echo "$OUTPUT" | jq -r '.code')
  echo "Error ($ERROR_CODE): $ERROR_MSG" >&2
  exit 1
fi

VERSION=$(echo "$OUTPUT" | jq -r '.data.version')
echo "Version: $VERSION"
```

## Schema Versioning

The JSON schemas are considered stable once published. Breaking changes to the schema structure will be accompanied by:

1. A major version bump of the CLI tool
2. Documentation of migration steps
3. Deprecation warnings where possible

Non-breaking additions (new optional fields) may be added in minor versions.

## Canonical Schema Reference

For the most up-to-date schema definitions, refer to the source code:

- Tagger JSON models:
  `command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/JsonOutput.kt`
- Digger JSON models: `tools/digger-json/src/commonMain/kotlin/com/zegreatrob/tools/digger/json/ContributionDataJson.kt`
