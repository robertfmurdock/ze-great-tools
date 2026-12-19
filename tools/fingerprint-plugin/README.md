# Compare production inputs by Gradle project

Apply `com.zegreatrob.tools.fingerprint` at the build root and in each participating included build.
With Isolated Projects, apply it in each selected subproject too. Give builds stable names in settings.

Run the first command on the release revision. Save `build/project-fingerprints.tsv` outside the checkout
as `/tmp/release.tsv` before running the second command on the revision you want to compare.
Use the same release version and target selection for both runs.

```sh
./gradlew aggregateFingerprints -Pversion=5.11.1
./gradlew -q compareProjectFingerprints --baseline=/tmp/release.tsv -Pversion=5.11.1
```

In this repository, use the release asset `project-fingerprints.tsv` and omit `-PnativeCli` to match
publication. Other builds that switch targets can set `tasks.aggregateFingerprints { targetSelection.set("jvm") }`
to a label that reflects their selected targets. The default label is `default`.

Each line names a build and a full Gradle project path. Included builds use their Gradle build path.
The root project is `:`. Inputs added directly to the fingerprint task appear under `@build`.
Added and removed projects reflect participation in the fingerprint. For retained projects,
`directly-changed` identifies changed production sources, resources or outgoing artifacts.
`dependency-affected` identifies changed non-test compile inputs. Both can apply. A classpath
filename alone cannot identify the project that produced it. An unchanged result covers only
the tracked inputs. A published POM, runtime dependency or plugin marker can still change.

The UTF-8 manifest starts with a tab-separated format identifier, project version and target label.
Sorted rows contain build, path and kind. A `project` row records participation even without files.
Other rows append the relative source path or binary filename and its SHA-256 digest. Fields escape
percent, tab, carriage return and newline as `%25`, `%09`, `%0D` and `%0A`.

Missing or incompatible baselines leave comparison unavailable. An older included build without
project data produces an `incomplete` manifest. The separate `compareAggregateFingerprints` task
continues to determine the repository-wide Tagger decision.
