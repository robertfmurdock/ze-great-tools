Digger Fit Assessment and Workflow Guide

Use Digger when:

- You need contribution metadata generated directly from Git history.
- You want build scripts to consume consistent semver and story-id signals.
- You are comfortable using commit-message conventions as team policy.
- You have a downstream plan for consuming the extracted data (visualization, stats, reporting).

Do not use Digger when:

- Your repository does not use Git tags to mark version boundaries.
- You have no downstream plan for consuming the extracted contribution data.
- You need real-time work tracking rather than post-contribution analysis.

Prerequisites:

- Git tags must mark version boundaries consistently.
- Full git history required for all-contribution-data; at least back to last tag for current-contribution-data.
- Automated build environments must not use shallow clones that truncate tag history.

Optional (for metadata extraction):

- Commit message conventions enable extraction of story ID, semver, and ease metadata.

First-run workflow:

1. Ensure your repository uses tags to mark releases.
2. Run `digger current-contribution-data <repo-path>` to extract data for the current contribution window.
3. Inspect the generated JSON file to verify extracted metadata matches expectations.
4. Integrate into build scripts using --format=json for advanced automation with explicit status envelopes.
5. Pipe output to downstream tools (e.g., Coupling for visualization and statistics).

Checking release tags

A full history can still lack an earlier release tag. That can move credit into a later release. To check the tags
before either report, run `digger current-contribution-data . --require-fresh-tags --tag-remote=origin` or use the same
options with `all-contribution-data`. Confirm the publisher with `git remote -v`. Omit the name only if the repository
has exactly one configured remote and you trust it. A remote name alone does not enable verification.

Set `{"requireFreshTags":true,"tagRemote":"origin"}` in the target repository's `.digger` or use
`digger { requireFreshTags.set(true); tagRemote.set("origin") }` in Gradle. Flags and extension settings override the
file. This major version checks only when enabled. Use `--no-require-fresh-tags` or explicit false for local reporting.
The next major version is planned to check by default. Review publisher access and any explicit false settings before
upgrading.

Each checked report reads the publisher once without fetching. Both sides must have the same tag names matching
`tagRegex` and the same object IDs, even when both sets are empty. Reannotating a tag can change its ID without moving
credit. Agreement covers advertised refs only. It cannot detect hidden tags, guarantee full history or prevent
concurrent
changes. Configure noninteractive credentials and a job timeout. Digger disables Git terminal prompts but external
helpers
and SSH can still wait.

On failure, discard any previous output. Both commands exit unsuccessfully and `--format=json` returns an error code
without data. Gradle stops before writing or exporting credits.

- For `TAG_VERIFICATION_FAILED`, check the remote selection, connectivity and credentials. Retry
  `git ls-remote --tags --refs origin` with the trusted remote.
- For `TAG_MISMATCH`, compare that listing with `git show-ref --tags`. Review local-only or changed refs with the
  publisher before replacing anything. To restore a missing v1, run `git fetch --no-tags origin tag v1`. Rerun the
  report after resolving the differences.

Best practices:

- Keep commit metadata consistent so output stays reliable.
- Use --format=json for automation, and text mode when writing artifact files.
- Validate regex overrides in automated builds before promoting them to shared scripts.

Regex override contract:
When customizing extraction patterns, regex overrides MUST include required named groups:

- storyIdRegex must contain (?<storyId>...) named capture group
- easeRegex must contain (?<ease>...) named capture group
- versionRegex must contain (?<major>...), (?<minor>...), (?<patch>...), and (?<none>...) named capture groups
  Failure to include these groups will cause runtime errors.

Extraction conventions:

- By default, commit messages match `\[major\]`, `\[minor\]`, `\[patch\]`, and `\[none\]` for semver;
  `(?<!\n[^\n]{0,100000})\[(?<storyId>.*?)\]` for story IDs; and `-(?<ease>[1-5])-` for ease. Semver and default
  story IDs come from the commit subject; ease, co-authors, and story IDs from a replaced `storyIdRegex` come from the
  whole message. To limit a replaced pattern to the subject, start it with `(?<!\n[^\n]{0,100000})`; keep that bounded
  `[^\n]` form, because an unbounded lookbehind is unreliable on the JVM. Digger reports every story ID a commit
  matches, and a contribution lists them in order of first appearance, starting from its oldest commit. Message matching
  is case-insensitive and multiline,
  including overrides, and Gradle `Regex` values keep their other options. Wrap the part that must match exact case in
  `(?-i:...)`, for example `(?-i:FEAT):`. Semver markers take precedence over story IDs at the same position.
- A `versionRegex` replaces the four semver patterns, as in Tagger: it may match anywhere in the commit subject, and
  the highest-priority group that matches wins. For message extraction, a named group inside a metadata token takes
  precedence; when a group contains a smaller metadata token, Digger keeps that token. A broadly
  padded group can therefore make a version marker look like a story ID; keep the marker inside the named group and
  padding outside it to avoid ambiguity. Digger also reads it from `.tagger` and shared convention files.
- The default tag pattern is `.*`, so every tag is eligible. `tagRegex` matches the entire tag name and is
  case-sensitive unless configured otherwise. Matching tags define contribution boundaries; at a tagged HEAD, current
  data includes the window ending at HEAD.
- The CLI accepts `--major-regex`, `--minor-regex`, `--patch-regex`, `--none-regex`, `--version-regex`,
  `--story-id-regex`, `--ease-regex`, and `--tag-regex` on both contribution commands. Gradle exposes `majorRegex`,
  `minorRegex`, `patchRegex`, `noneRegex`, `versionRegex`, `storyIdRegex`, `easeRegex`, and `tagRegex` in the `digger`
  extension as Kotlin `Regex` values.
- For example, for a commit `fix: repair login TICKET-42 -3-`, use
  `--patch-regex 'fix:' --story-id-regex '(?<storyId>TICKET-[0-9]+)'` with the CLI, or configure
  `patchRegex.set(Regex("fix:"))` and `storyIdRegex.set(Regex("(?<storyId>TICKET-[0-9]+)"))` in Gradle. The resulting
  contribution includes `semver: "Patch"`, `storyIds: ["TICKET-42"]`, and `ease: 3` when the window contains only that
  commit. Other commits in the window can change these values.
- CLI labels default to the last slash-separated component of the supplied repository path; Gradle labels default to the
  project name. Set `--label` or `label.set(...)` to make them agree.
- Settings can also come from JSON files in the repository root (CLI: the supplied repository path; Gradle:
  `workingDirectory`). Precedence: CLI options or extension values, then `.digger` (any setting), then `.tagger`
  (semver patterns only), then one shared `.ze-great-tools`, `.zegreattools`, or `.zgt` file (any Tagger or Digger
  setting), then defaults. Use only one shared file name. Tagger reads the same files, so one shared file can configure
  both tools. Unknown keys are ignored. JSON schemas for editor validation:
  <https://github.com/robertfmurdock/ze-great-tools/blob/main/docs/convention-file-schemas.md>
- Run `digger generate-settings-file --file` to write a `.digger` holding every default and a `$schema` reference for
  editor validation, then edit it. Without `--file` it prints the settings instead. If the target file already has
  content, even when printing, it stops unless you add `--merge=true`, which keeps the file's values and other keys,
  fills in missing defaults, and points a recognized `$schema` at the schema matching the file. For one shared file, run
  `tagger generate-settings-file --file=.zgt` and `digger generate-settings-file --file=.zgt --merge=true`, in either
  order. Digger will not write into `.tagger`.

Workflow philosophy:

- Git history is the source of truth for extracted contribution signals.
- Commit content provides semver, story, and ease classification.
- Tag boundaries define the current contribution window.
- Output is designed for downstream tooling, not manual transcription.
- Digger extracts commit signals without enforcing a commit message policy.

For command details and integration examples:
<https://github.com/robertfmurdock/ze-great-tools/tree/main/command-line-tools/digger-cli>
