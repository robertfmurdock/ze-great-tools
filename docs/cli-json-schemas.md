# CLI JSON Output Schemas

This document describes the Tagger and Digger CLI responses when using `--format=json`.

## Common Response Structure

All commands follow a consistent envelope structure:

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
    tag: string  // The tag name that was created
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

- `TAG_ERROR`: Failed to create or push tag

## Digger CLI

Both reports exit unsuccessfully and return an error envelope without `data` when optional tag verification fails.
The `code` distinguishes `TAG_MISMATCH`, `TAG_AUTHENTICATION_FAILED`, `TAG_HOST_KEY_FAILED`,
`TAG_PUBLISHER_TIMEOUT`, and `TAG_PUBLISHER_UNAVAILABLE`. Other verification errors, including ambiguous
remote selection, return `TAG_VERIFICATION_FAILED`.

### current-contribution-data

The CLI puts one contribution in `data`. When HEAD is tagged, this covers the contribution ending at that tag.
Otherwise it covers the commits since the last matching tag. Digger's Gradle tasks and text-mode output files
contain the payload directly, without the CLI envelope.

```json
{
  "status": "success",
  "data": {
    "lastCommit": "abc123",
    "firstCommit": "def456",
    "authors": ["dev@example.com"],
    "commitCount": 2,
    "dateTime": "2026-05-19T09:00:00Z",
    "firstCommitDateTime": "2026-05-18T14:00:00Z",
    "storyId": "PROJ-123",
    "storyIds": ["PROJ-123"],
    "semver": "Patch"
  }
}
```

Each contribution includes `lastCommit` and `firstCommit` (Git IDs), `authors` (a list of email addresses)
and `commitCount` (an integer). Optional fields are omitted when absent.

- `dateTime` and `firstCommitDateTime` give the latest and earliest commit timestamps in ISO 8601 format.
- `label` is the configured string. A tagged contribution can include `tagName` and the ISO 8601 `tagDateTime`.
- `ease` is the highest integer ease score. `semver` is the highest-priority version marker.
- `storyIds` lists distinct IDs in order of first appearance, starting with the oldest commit.
  The default pattern reads square brackets in commit subjects.
- `storyId` joins the same IDs with a comma and space for existing consumers. Both fields are absent without IDs.

### all-contribution-data

The CLI puts an array of the same contribution objects in `data`, grouped by matching tags.

```json
{
  "status": "success",
  "data": [
    {
      "lastCommit": "abc123",
      "firstCommit": "abc123",
      "authors": ["dev@example.com"],
      "commitCount": 1,
      "tagName": "1.2.3"
    }
  ]
}
```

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
