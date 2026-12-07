# Align Fingerprint Task Inputs With Its Digest

**Work card protocol: 3**

## Goal

Determine whether Fingerprint can reuse a stale digest or manifest when an archive's name changes. Fix the issue in Fingerprint if it is reproducible and the correction preserves existing digest semantics, cache portability, and release behavior.

## Flow

Fingerprint reads compile classpath entries and published artifacts to produce a digest and manifest. Gradle decides whether to run the task or reuse its outputs from the declared inputs. CI generates a stable release's baseline at its release version and compares later builds at that same version.

## Constraints and Acceptance Evidence

- In a minimal TestKit fixture, rename a fingerprinted archive while holding its bytes, source inputs, and plugin version fixed. Record task outcomes and compare the digest and manifest with a fresh execution of the same inputs. Test up-to-date reuse with the build cache disabled, then check cache restore independently. Cover published artifacts and classpath entries if both exhibit the mismatch.
- Run the current and candidate implementations from scratch against identical representative inputs at the same Fingerprint implementation version. Require byte-for-byte equality of the digest and manifest, including ordering, format, and existing filename sensitivity. For a renamed archive, the candidate's normal execution must match what the current implementation produces when forced to run on the renamed archive. Verify that unchanged inputs still reuse outputs and equivalent checkouts at different paths can reuse cache entries.
- Verify the normal previous-release comparison using the old release version and a simulated new baseline. Use local checks without publishing. Check for extra task executions on representative unchanged builds before replacing the consumer-side input.
- Use `$testmints` for the regression test and `$gradle-best-practices` to review Gradle input normalization and cache implications.

## Plan

1. Reproduce both reuse paths and assess practical impact. The stale manifest was observed, but Kotlinter also changed in the release example. There is no confirmed release caused solely by the stale filenames.
2. If verified, make Fingerprint declare the file identity its digest already reads. Limit the fix to input tracking and measure its effect on reuse. If the fix requires a digest or manifest change, a release baseline migration, or a material loss of useful cache reuse, stop at the investigation and record the tradeoff.
3. Remove the version input from `tools-plugins` once that build uses the corrected Fingerprint implementation and the baseline checks pass.

## Execution Log

- Commit `955648fd` added artifact filename, size, and content hash to the digest while declaring artifacts as `@Classpath`. Fingerprint tests establish sensitivity to changed artifact bytes. Rename-only behavior has no dedicated regression test.
- The Kotlinter investigation observed 3.9.10 archive names in the published 3.9.11 manifest and reproduced stale names locally after changing the build version. An explicit version input in `tools-plugins` corrected that case. The experiment did not distinguish up-to-date reuse from a cache hit. See the [Kotlinter work card](../work_completed/decouple-kotlinter-from-tool-releases.md).
