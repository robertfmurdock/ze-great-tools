Display the Tagger fit assessment and workflow guide.

## Use Tagger when:

- You want deterministic versioning behavior from Git history
- You're willing to use Git tags as version source-of-truth
- You can enforce CI prerequisites consistently (full history, tags, branch context)

## Do not use Tagger when:

- You want version truth from an artifact repository or build metadata instead of Git tags
- You need multi-stream version lines as a first-class workflow
- You want a single atomic command to orchestrate the entire release lifecycle
- You are not willing to enforce Git/CI prerequisites

## Best Practices

**Do:** Keep version decisions explicit and reversible. Calculate first, review output, then tag.

**Don't:** Override calculated versions casually without understanding why the calculation differs.

**Don't:** Skip CI prerequisites (full history, branch context) to "make it work" in your pipeline.

## Verify the commit before tagging

Use CLI, Gradle plugin and Action builds supporting all three release settings. On 5.x, omitting provenance
warns during calculation and tagging. Omitting push scope or conflict checking warns during tagging.
To adopt the v6 defaults, commit this configuration in `.tagger` before calculating.

```json
{"releaseBranch":"main","provenance":"required","pushScope":"requested","failOnTagConflict":true}
```

```sh
set -e
version=$(tagger calculate-version)
./gradlew clean build -Pversion="$version"
case "$version" in
  *SNAPSHOT*) exit 0 ;;
  *) tagger tag --version="$version" ;;
esac
```

Stable calculations report the record path on stderr and in JSON as `data.provenanceFile`.
The default is `git rev-parse --path-format=absolute --git-path tagger-calculation` in the target checkout.
Gradle’s `calculateVersion` task writes the same record for `tag` or `release`.
The extension query `tagger.calculateVersion()`, snapshots and tag previews leave the file alone.

For concurrent attempts, choose a separate `--provenance-file` for each build. Use an existing directory outside
build cleanup and the tracked tree. Relative paths start at the target checkout. The file setting is `provenanceFile`.
Gradle also accepts `tagger.provenance.set("required")` and `tagger.provenanceFile.set(path)`.

Across runners, upload the record with the build artifacts. In the Action, set `provenance` to `required`,
use the calculation step’s `provenance-file` output for upload, and pass the restored path as the tagging step’s
`provenance-file` input. Pin a compatible npm build with `tagger-version`. Check out the tested commit and tag
the original build version. Recalculating on the second runner loses the evidence of a changed checkout.

An identical calculation can reuse the file. After an interrupted write or a mismatch, restore the original
record and checkout. To abandon an attempt, remove its record or choose a fresh path, calculate and rebuild.
Keep the record through push retries. If a push fails, verify the local tag’s peeled commit against the record,
retry the push of that tag and confirm the peeled remote ref. A repeated tag command can succeed locally
without pushing. Remove the record once delivery is confirmed.

For externally supplied versions, use `--provenance=disabled` to ignore even a stale file. Verification checks
source identity only. It cannot establish clean build inputs, artifact integrity, trusted origin or remote delivery.

## Choose which tags to push

Run `tagger tag --version 1.2.1 --push-scope=requested --dry-run=true` before publishing. Preview checks
the same local conditions and any required calculation record. It does not contact the receiver.
Remove `--dry-run=true` to create and publish the annotated tag.

- With no scope configured, Tagger runs `git push --tags`. This can publish **every local tag**, including
  unrelated or private tags. Verification covers only the requested version and commit.
- `requested` pushes only `refs/tags/1.2.1` in this example, even with `push.followTags` enabled.
- Set `"pushScope": "requested"` in `.tagger` to share the choice. The CLI flag, Action input
  `push-scope: requested` and Gradle `tagger { pushScope.set("requested") }` override the file.
  Use `all` to select the current default explicitly.

Both modes use Git’s push destination. Check the branch’s `pushRemote`, then `remote.pushDefault`,
then the branch’s `remote` and Git’s fallback remote. Check the selected remote’s push URLs too.
For example, a branch tracking `origin/main` can publish to `releases` when `remote.pushDefault` selects it.
A matching local tag skips the push entirely. Confirm the peeled tag on the intended receiver before
treating a retry as delivered.

## Workflow Philosophy

- Version numbers live on annotated Git tags.
- Commit content determines the next version.
- Releases should be created on a release branch.
- Version calculation happens separately from release (`calculate-version` → review → `tag`).
- Configuration lives in code and is governed the same way.

---

For more details on Tagger principles, tradeoffs, and evaluation criteria:
<https://github.com/robertfmurdock/ze-great-tools/blob/main/docs/why-tagger.md>
