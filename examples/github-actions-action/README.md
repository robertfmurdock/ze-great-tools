# GitHub Actions with the Tagger Action

Set the release branch once in a committed `.tagger` file so calculation and
tagging use the same policy.

```json
{
  "releaseBranch": "main"
}
```

Fetch full history and tags. The example passes the calculated version to Gradle
and previews the tag only after a successful release build. Strict warnings stop
automation when Tagger reports a warning. Snapshot reasons appear in the log.

```yaml
name: Build
on:
  push:
    branches: [main]

permissions:
  contents: read

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
        with:
          fetch-depth: 0
      - id: calculate
        uses: robertfmurdock/ze-great-tools@main
        with:
          tagger-version: '5.13.0'
          warnings-as-errors: 'true'
      - name: Build with calculated version
        env:
          VERSION: ${{ steps.calculate.outputs.version }}
        run: ./gradlew check -Pversion="$VERSION"
      - id: tag
        if: steps.calculate.outputs.snapshot == 'false'
        uses: robertfmurdock/ze-great-tools@main
        with:
          tagger-version: '5.13.0'
          command: tag
          version: ${{ steps.calculate.outputs.version }}
          tag-dry-run: 'true'
          warnings-as-errors: 'true'
      - name: Verify preview
        if: steps.tag.outcome == 'success'
        env:
          RESULT: ${{ steps.tag.outputs.outcome }}
          VERSION: ${{ steps.tag.outputs.version }}
        run: |
          test "$RESULT" = preview
          echo "Previewed $VERSION"
```

The default command, `calculate-version`, returns `outcome=calculated`,
`version` and `snapshot`. The Action passes `force-snapshot=false` by default,
even when the file sets `forceSnapshot` to true. Set the input to `'true'`
to force a snapshot.

For `tag`, the Action echoes the supplied version and sets `snapshot=false`.
Read `steps.tag.outputs.outcome` to distinguish these results.

- `preview` shows the intended SHA without writing or checking for conflicts.
- `skipped` means a policy warning prevented tagging with strict warnings off.
- `success` means the CLI succeeded. An existing local tag at HEAD can produce
  this result even if the remote lacks the tag.

To create a tag, grant the job `contents: write`, supply `user-name` and
`user-email` for the tagger identity, remove `tag-dry-run` and change the
following check to expect `success`. Verify the remote ref separately if
delivery matters. Keep the checkout at the revision you built.

See the [Tagger CLI guide](../../command-line-tools/tagger-cli/README.md) for
the supported inputs and the [Gradle Tagger action example](../github-actions-tagger/README.md)
for the separate Gradle plugin integration.
