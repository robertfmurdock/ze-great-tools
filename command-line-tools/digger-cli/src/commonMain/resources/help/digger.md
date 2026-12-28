Digger extracts contribution metadata from Git history. To see contributors and story IDs
for the release at HEAD or work since the last matching tag, run this in the repository.

```
digger current-contribution-data . --format=json
```

JSON goes to stdout. Omit `--format=json` to write currentContributionData.json instead.
For one release, use `digger release . --tag=v1 --only=authors` or `--only=stories`.

Check warnings on stderr before using the report. Run `digger guide` for tag and history checks.
