Tagger calculates semantic versions from Git history. For a machine-readable decision
without creating a tag, run `tagger calculate-version --format=json`.

Run the build script before tagging. The last command pushes a tag.

```bash
VERSION=$(tagger calculate-version)
./your-build-script.sh version=$VERSION
tagger tag --version $VERSION
```

Run `tagger guide` for fit assessment and release checks.
