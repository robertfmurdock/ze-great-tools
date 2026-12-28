## Output and Field Notes

Fields in the resulting contribution object:

- `storyIds`: Every story/ticket identifier extracted from commit messages, in order of first appearance.
- `storyId`: The same identifiers joined with `, `.
- `semver`: Highest semantic version impact in the contribution window (`major`, `minor`, `patch`, or `none`).
- `ease`: Optional ease score extracted from commit messages.
- `dateTime`, `firstCommitDateTime`, `tagDateTime`: ISO 8601 timestamps.

## Regex Customization

Override parsing behavior with:
`--major-regex`, `--minor-regex`, `--patch-regex`, `--none-regex`, `--version-regex`, `--story-id-regex`, `--ease-regex`,
`--tag-regex`. `--version-regex` replaces the four semver patterns with one regex declaring `major`, `minor`, `patch`, and
`none` groups.

Semver patterns are matched against the commit subject; story ID, ease, and co-author patterns against the whole
message. Message patterns ignore case; wrap the part that must match exact case in `(?-i:...)`, for example `(?-i:FEAT):`.

## CI Examples

Extract story ID in a script:

```
STORY_ID=$(digger current-contribution-data --format=json . | jq -r '.data.storyId')
echo "story-id=$STORY_ID"
```

## Check release evidence

When present, `previousTagName` and `previousTagCommit` identify the excluded release.
Use `--include-commit-ids` to list all included commit IDs in log order in each summary.
Use `digger release . --tag=v1` for a single named release.
