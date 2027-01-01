Create and push an annotated Git tag at the specified version.

Tagger uses a two-step workflow to separate version calculation from tagging:

1. Run `tagger calculate-version` to compute the next version and check snapshot conditions.
2. Review the output. If it's a release version (no -SNAPSHOT suffix), use that version here.

The `--version` flag is **required**. Typically, you pass the version from calculate-version output.

By default, Tagger verifies the calculated version and commit, pushes only the new tag and fails if HEAD
has another tag but lacks the requested tag. For independently supplied versions use `--provenance=disabled`.
To publish every local tag, use `--push-scope=all`. To restore conflict warnings, use `--fail-on-tag-conflict=false`.
