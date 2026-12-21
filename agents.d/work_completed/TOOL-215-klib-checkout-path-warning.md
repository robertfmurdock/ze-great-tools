# TOOL-215 — Warn when a fingerprinted KLIB embeds checkout paths

**Work card protocol: 7**

## Goal

Help maintainers spot a known cause of unstable fingerprints on the first build, before they have a second checkout to compare. Include the warning in ordinary generation only if detection is cheap. [Tools libraries](../work_completed/TOOL-153-reproducible-publication-files.md), [CLIs](../work_completed/TOOL-172-reproducible-cli-klibs.md) and the [Jsmints runner](../fingerprint-dogfooding.md#make-the-runner-klib-relocatable) all needed manual archive inspection to explain this problem.

## Flow

1. A maintainer runs `aggregateFingerprints` or `generatePublicationFingerprints`. The [project task](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/FingerprintTask.kt) and [Maven file index](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationFingerprintsTask.kt) hash the selected files. Saved reports contain digests and cannot reveal embedded paths.
2. During generation, inspect selected producer `.klib` files for the current checkout root in Kotlin source paths in known IR string tables. Cover project-only and publication-only artifacts. Keep dependencies and offline report comparison out of scope.
3. On a hit, warn once per artifact, even when both routes select it. Identify the owner, artifact and archive member without printing absolute paths. Explain that moving the checkout may change the bytes. Suggest investigating `-Xklib-relative-path-base` and checking source-map resolution if adopted. Leave compiler settings and release decisions to the producer.

## Constraints and acceptance evidence

- **Cost determines delivery.** Use existing artifact selection. Read only relevant archive members with bounded memory and work, stop on a hit and avoid duplicate scans. No new producer tasks, dependency resolution or second build for detection. Measure extra bytes inspected and compare repeated generation times with and without detection on the Tools build, including clean KLIBs where a miss scans the most. Keep inputs and task execution comparable. If overhead is material or uncertain, bring the measurements to RoB before enabling it by default.
- **Evidence and noise.** Exercise each route alone and both together. Check the warning against the [runner control](../fingerprint-dogfooding.md#reproduce-the-runner-comparison) and silence after the relative-path fix. Cover a similar directory prefix, an unrelated archive member and an unreadable or unfamiliar KLIB layout. A missed match cannot establish reproducibility. Document detection limits, including behavior when Gradle skips or restores work.
- **Compatibility.** Diagnostic inspection must never turn an otherwise successful fingerprint into a failure. Verify the same raw digests, TSVs and comparison decisions with detection enabled and disabled on identical inputs. Preserve task cacheability across checkout locations. Keep checkout paths out of reports and warning text. No source-map validator or general archive scanner.

## Outcome

Ordinary generation now [warns about embedded checkout paths](../../tools/fingerprint-plugin/README.md#investigate-a-klib-checkout-path-warning). The [measurement and compatibility record](../fingerprint-dogfooding.md#detect-checkout-paths-during-generation) supports enabling the bounded scan by default.

## Execution log

- 2026-12-21 — Both selection routes already expose the producer files. A per-build service shares inspection across concurrently executing tasks. The root is a service parameter and does not participate in output generation. Reading compact string boundaries avoids joining a directory in one string to an extension in another.
- The existing [source relocation test](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/FingerprintSourcePathFunctionalTest.kt) caught a missing service on directly registered tasks with the plugin declared apply false. Both task types now bind the service at construction. The test checks moved inputs invalidate generation and relocated inputs restore identical outputs.
- 2026-12-21 — Reopened for the requested review pass on reader separation, compiler fixture coverage and direct publication ownership. The original simple build name hid an escaping defect. The Maven warning displayed `sample%25build` for `sample%build` because it parsed the TSV. Passing the label directly fixed the failing TestKit case without changing the owner row.

## Closeout review

- **Component map** — The project task registers the same [KlibWarnings](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/KlibWarnings.kt) service as the Maven file index. The task uses [ProjectEvidence](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/ProjectEvidence.kt) for artifact ownership. The index passes the original owner label separately from the escaped TSV fields. The service claims each file once, asks the [reader](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/KlibSourcePaths.kt) about source paths under the build root and logs a basename and member on a hit. Neither digest path consumes the finding.
- **Test walkthrough** — [KlibWarningFunctionalTest](../../tools/fingerprint-plugin/src/functionalTest/kotlin/com/zegreatrob/tools/fingerprint/KlibWarningFunctionalTest.kt), `project and Maven routes warn once per producer with the original build name`, runs both tasks with isolated projects. Four byte-identical archives exercise the two routes, overlap and a dependency. The exact three warnings catch missing routes, duplicate reporting, dependency scanning, exposed paths and escaped owners.
- **Reader** — [KlibSourcePathsTest](../../tools/fingerprint-plugin/src/test/kotlin/com/zegreatrob/tools/fingerprint/KlibSourcePathsTest.kt) wraps Kotlin/JS 2.4.21 string tables in temporary archives. The same root matches absolute paths and misses relative ones. Restricting traversal to the first file failed `finds the long Kotlin path in the second file table` as expected. Separate cases reject a sibling prefix, a resource ending in `.kt.txt`, an unrelated member and an unreadable archive.
- **Review** — Rechecked Testmints phases and assertion sensitivity, task inputs, bounded reads and output independence. The synthetic table serves only the temporary TestKit checkout. The compiler fixtures add 600 bytes and require no compilation during tests. Original runner, relocation and cost evidence still apply. The original README review was manual because the IDEA bridge was unavailable.
