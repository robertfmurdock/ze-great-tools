# TOOL-152 — Investigate reusable Fingerprint release orchestration

**Work card protocol: 7**

## Goal

Judge adoption primarily by the code and decisions a customer must supply and maintain. What release wiring could Tools and [Jsmints](../fingerprint-dogfooding.md#jsmints-maven-coverage) share, and would the savings justify supporting a published plugin? Add a worked consumer example and recommendation to the [release design notes](../selective-publication-ideas.md). The maintainer decides whether to adopt or distribute it. Keep selective publication planning separate.

## Flow

1. Measure current customer code and show what each build keeps, deletes and adds for the same behavior. Trace the [Tools workflow](../../.github/workflows/main.yml) and [root build](../../build.gradle.kts) alongside Jsmints' equivalent files. Resolve the previous version once, stage its digest and compare at that version and target selection.
2. Show when to retrieve project and Maven reports, how to explain differences and how a match, mismatch or unavailable comparison reaches the caller's version decision. Trace the calculated candidate version back to the files attached to its release.
3. Show the Gradle and Actions configuration each consumer would retain. Distinguish today's APIs from proposed behavior and identify where credentials, retries, release policy and uploads live.

## Constraints and acceptance evidence

- Compare repository-local wiring, extending [Tagger](../../tools/tagger-plugin/README.md) or [Fingerprint](../../tools/fingerprint-plugin/README.md), and a separate integration plugin. Count remaining workflow steps, Gradle invocations and duplicated configuration for equivalent behavior. Separate Jsmints' current digest and log from a proposed migration to both TSVs.
- Assess local use with saved files, coupling to GitHub and Tagger, adapter obligations and maintenance cost. Account for [existing output providers](../work_completed/TOOL-151-fingerprint-assets.md) and [deferred reports](../work_completed/TOOL-180-defer-release-fingerprint-reports.md). Explain which shared responsibilities justify a public contract, if any.
- Walk both examples through a match, mismatch, first release, missing optional report, failed digest download and interrupted retry. Reuse the evidence below where applicable. A stale or incomplete baseline must never signal equality. Preserve successful siblings and keep secrets out of reports. Label untested assumptions. No release writes, client migration or plugin implementation.

## Outcome

The [customer comparison](../selective-publication-ideas.md#customer-code-before-and-after) recommends an opt-in Fingerprint task for retrieval, comparison and deferred explanations. Keep version and upload policy local. The recommendation supersedes the earlier advice to keep all wiring local. [TOOL-221](../work/TOOL-221-fingerprint-release-consumer-trial.md) would test the estimated reductions before a public commitment. Adoption and distribution remain with the maintainer.

## Execution log

- 2026-12-19 — [TOOL-143](../work_completed/TOOL-143-release-publication-versions.md) records the maintainer's decision to consolidate retrieval in Tools and keep Tagger's API unchanged.
- 2026-12-21 — Reopened at maintainer request. Jsmints now provides a second repository to examine for shared retrieval and comparison needs. Whether both require the same failure handling remains open.
- 2026-12-21 — Traced Tools `7648b2cc` and Jsmints `afb9729d`. The later [coverage audit](../fingerprint-dogfooding.md#jsmints-coverage-audit) supports the proposed four-file example. Jsmints still ships the two-file workflow. No implementation, migration or release writes.
- 2026-12-21 — Reopened again at RoB's request. The first comparison recommended local wiring based on launches and missed adoption cost. Measure customer code before deciding what deserves a shared contract.
- 2026-12-21 — [Corrected the adoption analysis](../failure-log.md#tool-152). The workflow retry loop also serves publication versions, so its body stays in the Tools estimate.

## Reopened investigation review

**Customer change.** Recounted the source ranges in the [design notes](../selective-publication-ideas.md#customer-code-before-and-after). Tools replaces 42 workflow lines with four, retains eight for the alias at line 121 and removes six from the root. Jsmints replaces 18 with six plus a job default. The proposed task removes incoming filename, ordering, retry and failure handling decisions in both. Compared the four-file port separately to avoid counting unimplemented Jsmints behavior as current savings. Reviewed the original and reopened diffs against these caller paths. The proposed examples have not run.

1. **Previous version and digest.** Counted [Tools steps](../../.github/workflows/main.yml#L57-L115) and Jsmints `.github/workflows/main.yml` lines 58–79 from lookup through calculation. Tools stages once. Jsmints repeats lookup on mismatch. The [transfer fixtures](#evidence-walkthrough) explain why ignoring failure at a fixed path can produce false equality and why independent promotions preserve siblings.
2. **Reports and decision.** [Aggregate comparison](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareAggregateFingerprintsTask.kt) throws on difference. The [Tools success action](../../build.gradle.kts#L164-L174) overrides false only after equality. Jsmints checks command success. Traced the [six cases](../selective-publication-ideas.md#worked-consumer-flow) through deferred downloads and the snapshot override. Missing history and failed retrieval cannot establish a first release. The proposed branches are source walkthroughs, without hosted runs.
3. **Candidate and upload.** [Tools wiring](../../build.gradle.kts#L263-L288) selects preserved uniform outputs for planned deployment. Jsmints `build.gradle.kts` lines 23–33 and 124–126 wire the aggregate into assemble. Workflow lines 88–107 upload two outputs after release. The [consumer example](../selective-publication-ideas.md#from-candidate-to-release) distinguishes checked inventory coverage from untested upload integration.

Whole-change review covered the original probes, reopening diff, design notes and incoming links. Compared local step grouping against plugin extraction to isolate invocation savings. No tests or runtime files changed. Local links checked with `checkMarkdownLinks`.

## Original investigation (2026-12-19)

Should [Tagger](../../tools/tagger-plugin/README.md) offer reusable read-only retrieval of previous release assets, or should this repository keep retrieval in its workflow or build? Give the maintainer evidence to decide ownership before adding another baseline consumer in [TOOL-143](../work_completed/TOOL-143-release-publication-versions.md). That work can proceed independently.

### Original flow

1. Trace how the [workflow](../../.github/workflows/main.yml) obtains Tagger's previous version, downloads named assets and passes files to Gradle. Check which version and asset capabilities [Tagger](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) already exposes.
2. Compare the current workflow, a shared repository step and a possible Tagger capability using one version and multiple named files. Include a consumer with no Fingerprint dependency.
3. Report what each option can distinguish, its local and CI requirements, adapter impact and maintenance cost. Recommend a scope or retaining the current approach. Adoption stays with the maintainer.

### Original constraints and acceptance evidence

- Preserve the aggregate decision and [unavailable comparison](../work_completed/TOOL-146-release-fingerprint-assets.md) for older releases. A stale file must never stand in for the requested version.
- Use local fixtures to probe a complete release, absent release, missing asset among siblings, failed authentication and interrupted download. Record which failures are distinguishable and what a second run sees. Separate observed behavior from API proposals and unverified live GitHub behavior.
- Compare credential handling, GitHub CLI dependency, repeat downloads, version consistency, Gradle and CLI support and the cost of a public contract. Keep file interpretation with callers. No release writes, new maintained tooling or API commitment.

### Original outcome

**Advice for the maintainer:** keep retrieval private to this repository. Resolve one previous version in the workflow and share a fresh directory of successful downloads across consumers. The observed problems concern file lifetime and failure handling. A second file format in the same job does not yet justify supporting another public command. Adoption remains open, including whether to make retrieval available outside CI. TOOL-143 can proceed independently.

### Original execution log

- 2026-12-19 — The workflow invokes previousVersion in three steps and downloads four fingerprint files. Tagger already accepts outgoing assets. Whether it should own retrieval remains open.
- 2026-12-19 — Local gh retries mixed versions in reused paths. A separate staging path per file and fresh directory per attempt preserved successful siblings. No workflow, tool or release changed.

### Component map at 7a72f15e

1. **Version and files.** [Build job](../../.github/workflows/main.yml#L55-L82) checks out full history, exports both token variables and asks for the previous version twice, a third time on aggregate failure. [PreviousVersion](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/tagger/PreviousVersion.kt) prints the first component of [lastVersionAndTag](../../tools/tagger-core/src/commonMain/kotlin/com/zegreatrob/tools/tagger/core/LastVersionAndTag.kt). Git describe supplies the tag, text before the first hyphen supplies the version, and no description yields a null pair. This does not establish a release exists. [TaggerPlugin](../../tools/tagger-plugin/src/main/kotlin/com/zegreatrob/tools/TaggerPlugin.kt) validates outgoing files and wires gh upload. The [CLI](../../command-line-tools/tagger-cli/src/commonMain/kotlin/com/zegreatrob/tools/tagger/cli/Main.kt) offers calculation, tagging, guide and settings generation. Neither adapter retrieves assets.
2. **Consumers.** Each download uses one pattern and a fixed build/prev-* output, ignoring failure with `|| true`. Gradle receives the version through `-Pversion`. Only [aggregate equality](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareAggregateFingerprintsTask.kt) via `-PfingerprintCompareToFile` sets the match flag true. Failure sets false, enables the manifest log diff and feeds false to taggerForceSnapshot. [Project](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/fingerprint/CompareProjectFingerprintsTask.kt) and [publication](../../tools/fingerprint-plugin/src/main/kotlin/com/zegreatrob/tools/ComparePublicationFingerprintsTask.kt) comparisons take separate TSV paths via `--baseline`. Missing baselines give unavailable diagnostics as in TOOL-146. A future version-record reader could consume just its own file and handle unknown versions without Fingerprint.
3. **Ownership.** The comparison below uses that same version and independent file consumers. No new API or implementation was adopted.

### Evidence walkthrough

Local gh 2.108.0 against a disposable loopback HTTPS fixture with an explicit repository, dummy token and simulated release metadata and asset responses. Ran `gh release download TAG -p NAME -O PATH` separately for aggregate-fingerprint.txt, publication-fingerprints.tsv and versions.json (opaque example). Bodies identified the tag and name. Each row started clean at 1.0.0 then requested complete 1.0.1 at the same paths.

| Initial response | First run | Second run |
| --- | --- | --- |
| Complete | All three succeeded | All refused overwrite, retaining 1.0.0 |
| Release lookup 404 | Release not found, no files | All three current |
| Publication omitted | No assets match, both siblings succeeded | Only publication current, both siblings old |
| Lookup 401 | HTTP 401, no files | All three current |
| Publication body closed after three bytes of a longer Content-Length | Unexpected EOF, partial file and two complete siblings | All refused overwrite, including the partial file |

All individual failures exited 1. Stderr distinguished these fixtures, exit status alone did not. The workflow leaves diagnostics visible but still supplies the path. A stale aggregate equal to the candidate could therefore produce a false match on a reused workspace. This is a conditional risk, not an observed CI incident.

- **Batch control.** One download with three `-p` options and a fresh `-D` directory returned zero with publication omitted. The interrupted batch returned one and left partial bytes beside complete files. Neither batch success nor presence alone proved every requested file complete.
- **Isolated retry.** At fixed 2.0.0, repeated the individual commands in fresh directories, writing NAME.part and renaming only on success. Complete → omitted → interrupted → 401 → 404 → complete exposed respectively three, two, two, zero, zero and three requested paths. Both two-file runs preserved aggregate and versions. This checks transfer outcomes only. Callers still validate content.
- **Limits.** No live GitHub, hosted runner, actual permission checks or release writes. A 404 alone cannot establish why a release was invisible. The fixture did not exercise Gradle comparisons or a real version reader. The comparator behavior above comes from source and TOOL-146. Review of the card since dca744fd and its linked callers found no production or test changes to reconcile.

### Ownership tradeoffs

| Option | Version, failure handling and reuse | Dependencies and maintenance |
| --- | --- | --- |
| Current workflow | Separate lookups can diverge if tags change. Per-file diagnostics survive only in logs. Repeated calls attempt the same paths. | Existing CI token and gh. Local reproduction needs Git history, Gradle, authenticated gh and the workflow commands. No adapter changes, duplicated handling. |
| Shared repository step (advice) | Capture one successful, nonempty version, reject null or missing input and never fall back to latest. Share that version and a fresh attempt directory. Stage each requested name once, retain its status and diagnostics, expose only successful files. Keep the log conditional. Retry in a new directory even for the same tag. | Reuse gh and the runner token with contents read sufficient as the intended scope. Local users can supply saved files or authenticate gh. Keep CI wiring private. If local automation becomes necessary, a root Gradle task can own staging. No Tagger release or settings changes. |
| Public Tagger retrieval (proposal only) | One repository, explicit resolved version and exact names. Return per-name paths or failures. Distinguishing lookup, unmatched name, access and transfer errors reliably would require structured metadata and transport results. Preserve ambiguous lookup failures. Define retry, path safety, overwrite and cache behavior. | Wrapping gh keeps local installation and authentication requirements plus unstable diagnostic parsing. Direct HTTP removes gh for reads but adds token sourcing, host selection, redirects and streaming across JVM and Node. Either needs shared behavior specs, Gradle inputs and outputs, CLI flags, .tagger precedence, result and exit semantics, and compatibility support. |

Keep credentials out of task inputs, settings and reports. Reconsider a public feature if independent repositories need the same retrieval and failure semantics. No option should let a missing optional sibling suppress a valid aggregate or turn an unavailable comparison into a match.
