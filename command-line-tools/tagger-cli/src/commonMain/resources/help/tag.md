Create and push an annotated Git tag at the specified version.

Tagger uses a two-step workflow to separate version calculation from tagging:

1. Run `tagger calculate-version` to compute the next version and check snapshot conditions.
2. Review the output. If it's a release version (no -SNAPSHOT suffix), use that version here.

The `--version` flag is **required**. Typically, you pass the version from calculate-version output.

Use `--provenance=required` for both calculation and tagging to check the version and commit against the saved record.
To manually override the calculated version, set `--provenance=disabled`. To try the other v6 defaults, use
`--push-scope=requested`
and `--fail-on-tag-conflict=true`. To keep the 5.x policies, set `--push-scope=all` and `--fail-on-tag-conflict=false`.
