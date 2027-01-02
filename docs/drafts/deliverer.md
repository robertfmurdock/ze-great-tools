# Deliverer design proposal

Deliverer answers two questions for a release owner. **Which versions should consumers receive? Which deliveries
still need to happen?** A library can keep its old version and still need its first upload to a registry. Keeping
those decisions separate is the reason to put selective publication and distribution in the same tool.

This proposal describes a new tool. The examples illustrate proposed contracts. Existing builds continue to use
the [Fingerprint plugin](../../tools/fingerprint-plugin/README.md).

## The design constraint

A build can replace its versioning tool, its change detector, or both without changing its publication policy,
destinations or recovery procedure. It can also use Fingerprint and Tagger together without writing conversion
code. Neither tool needs to know Deliverer exists.

A build can compose Deliverer’s tasks into its own Gradle workflow. Deliverer enforces the same verification
and approval requirements whether CI requests a protected task directly or reaches it through a dependency.
Ordinary builds collect no release-specific inputs and require no release credentials.

Start with a build that gets a version from CI and publishes every module to a file repository. It supplies a
candidate version, the publications to deliver and a destination. It needs no comparison report, previous tag,
GitHub account or registry credentials. It can adopt selective publication later by supplying change evidence
and a previous version record. It can adopt hosted delivery independently.

## Decision ownership

| Question                                                                  | Owner                                                         |
|---------------------------------------------------------------------------|---------------------------------------------------------------|
| What changed, how was it measured and what did the comparison cover?      | Fingerprint or another change detector                        |
| Should this revision be released, and at what candidate version?          | Release owner using Tagger, CI or another version source      |
| Which publications exist and which references follow release assignments? | Producer build through a publication adapter                  |
| Which publications advance together, and why?                             | Deliverer applying the selected policy                        |
| Do the generated files agree with the assignments?                        | Deliverer using the publication adapter                       |
| Which approved files are still due at each destination?                   | Deliverer using delivery history and destination observations |
| Who can approve, sign, tag, promote or retry a release?                   | Release owner and its authorization system                    |
| Which tasks make up the release workflow, and in what order?              | Consuming build, optionally using Deliverer conventions       |
| Who checks the required evidence before each protected operation?         | Deliverer                                                     |

Fingerprint can explain a dependency relationship without deciding whether it forces a new version. Deliverer
owns that decision once. For example, a BOM constraint managed by the release follows an advancing library.
An intentional pin stays fixed even if its version happens to match the previous release. The build declares
which references are managed where it declares the dependencies.

## Replace either input independently

The Gradle entry point should accept ordinary lazy values and files. The following Kotlin DSL is illustrative.
The two input assignments are the only lines that vary across the four configurations below.

```kotlin
deliverer {
    candidateVersion.set(providers.gradleProperty("releaseVersion"))
    comparison.set(layout.projectDirectory.file("ci/comparison.json"))

    selective {
        previousRelease.set(layout.projectDirectory.file("ci/previous-release.json"))
    }
    mavenPublications()
    repository(layout.buildDirectory.dir("trial"))
}
```

| Build uses        | Value passed to `candidateVersion.set` | Value passed to `comparison.set` |
|-------------------|----------------------------------------|----------------------------------|
| Neither companion | CI property as above                   | CI file as above                 |
| Tagger only       | `fromTagger()`                         | CI file as above                 |
| Fingerprint only  | CI property as above                   | `fromFingerprint()`              |
| Both              | `fromTagger()`                         | `fromFingerprint()`              |

Deliverer supplies the optional adapters. Each connects to supported outputs of its companion and carries any
producer task dependencies. A version already calculated in a previous CI step can use the plain property.
An adapter must respect a build that compares at the previous version and configures publication in a later
Gradle invocation. It cannot assume that changing the project version after configuration will update every
artifact. The [Tools workflow](../../.github/workflows/main.yml) already separates these steps.

Applying a companion plugin alone never changes the selected policy or starts a release. Choose one source
per input. Reject conflicting sources and missing required values before staging. A plain build must resolve
and run without either companion on its classpath. Keep companion types out of the base plugin's public API.

## Evidence a caller can supply

Prefer a small, documented interchange format over a required plugin interface. A version string is enough
for version selection. The build supplies the source revision separately when binding a plan for approval.
For selective publication, a third-party detector needs a way to make a stronger claim than “something changed.”

The example below shows the proposed meaning of a comparison for a two-publication build. The field names and
encoding are open for review.

```json
{
  "format": "deliverer-comparison-v1",
  "baseline": "release-17",
  "revision": "candidate-18",
  "scope": "jvm",
  "publications": [
    { "id": "example:api", "result": "changed", "reason": "JAR differs" },
    { "id": "example:bom", "result": "unchanged" }
  ]
}
```

The caller binds the baseline and revision to trusted, immutable identities. A label alone cannot prove what
was compared. The detector owns the comparison method and compatibility of the two measurements. Deliverer
checks the identities and scope against the requested plan and reconciles the report with independent inputs.

- **Current inventory** identifies each publication, its producer, expected files and managed references.
  The Maven adapter obtains these from the build and generated metadata.
- **Previous release record** maps each publication to its assigned version and the origin of its approved
  files. A retained version may come from a release much older than the comparison baseline.
- **Comparison** accounts for each publication in the union of both inventories exactly once. Additions
  and removals must agree with membership. An unavailable comparison, missing row, duplicate identity or
  incompatible scope stops selective planning. A repository-wide match alone cannot establish eligibility.
- **Delivery evidence** records what happened at each destination for each origin and item. It can change
  after approval without changing the assigned versions.

For a confirmed first release, choose uniform publication explicitly. A repository can also authorize a fresh
uniform release to replace a known unusable baseline. A failed history lookup leaves the situation uncertain.
Stop and resolve it before choosing a fallback. Switching detectors may require a new baseline if the new
detector cannot establish comparability with the old one.

## Follow one release through delivery

Suppose release 17 assigned both publications version `1.3.0`. CI supplies `1.4.0`. The BOM has a managed
constraint on the API. At the comparison version its own files are unchanged.

1. **Plan.** Advance the API because its JAR changed. Advance the BOM because its constraint must now request
   `1.4.0`. Show both reasons in the preview. Follow managed references until no further assignments change.
   Retain unaffected publications at their recorded versions. Reject a removal that leaves a managed reference
   unresolved. Planning requires no destination writes.
2. **Prepare.** Apply the assignments and regenerate the files. Verify the final coordinates, file roles and
   metadata references against the plan. The BOM must now differ from the comparison copy. Verify the
   resulting constraint rather than expecting the two copies to have identical bytes.
3. **Approve.** Bind the revision, plan, destinations and exact prepared files to the approval. Preserve
   original signed files for recovery. The caller controls signing, trust and the point at which a tag or
   release becomes public. Reject a substituted candidate or changed payload before writing.
4. **Deliver.** Determine what is due for each destination. Persist an attempt before submission and record
   confirmation after acceptance. If a registry accepts an upload but the response is lost, reconcile the
   attempt with the registry before authorizing another write.

Now suppose release 18 was archived while Central delivery was explicitly deferred. Release 19 changes
neither publication. Its plan retains both at `1.4.0`. Central still needs the approved files from release 18.
A destination that already confirmed those files needs no work. An unresolved attempt blocks a blind retry.
Recovery uses the approved record and original files even if the versioning tool or detector has since changed.

## What ships together

Keep the planning and reconciliation decisions in a Kotlin Multiplatform core using ordinary values. The
Gradle plugin adapts providers, tasks and publication declarations. Keep network access, credentials, signing
and registry protocols at the edges. Start with Maven and the existing callers before promising a general
extension API for arbitrary ecosystems.

Offer reusable conventions where callers otherwise have to assemble the same pieces repeatedly.

| Optional integration or convention     | Work it takes over                                                                  |
|----------------------------------------|-------------------------------------------------------------------------------------|
| Fingerprint and Tagger adapters        | Translate comparison evidence and candidate versions independently                  |
| Maven publication support              | Discover coordinates, apply assignments and verify POMs, variants, BOMs and markers |
| Archive and recovery support           | Preserve approved records and retrieve verified originals by origin                 |
| GitHub integration                     | Read release assets and persist delivery evidence                                   |
| Central and Plugin Portal integrations | Stage, submit and reconcile according to each registry's behavior                   |
| Coordinated release conventions        | Connect preparation, approval and delivery in a chosen order across builds          |

One build can consume the plan and keep its own uploader. Another can use uniform assignment and adopt
recovery. A build adopting the whole stack should declare its producers, managed dependencies, destinations
and approval policy once. Preserve both delivery orders in use today. Tools publishes an immutable release
before registry distribution. The [protected workflow](../fingerprint-plugin-bom.md) verifies registry
delivery before promoting the GitHub release. Neither order belongs in the planner.

## Migration and acceptance

1. **Prove the seam locally.** Run the same Maven example in all four configurations. With equivalent evidence,
   require identical assignments, reasons and resolved consumer dependencies. Remove each companion from
   the build classpath in turn. Also run uniform publication without either companion or a comparison.
2. **Move planning behind existing entry points.** Reuse
   the [current selection logic](../../tools/deliverer-plugin/src/main/kotlin/com/zegreatrob/tools/PublicationPlan.kt).
   Compare Tools previews and the [composite rehearsal](../fingerprint-plugin-bom.md) offline. Preserve their
   different rules for inventory changes and deferred origins. Keep one implementation of each decision.
3. **Move delivery and recovery.** Exercise
   the [existing delivery behavior](../../tools/deliverer-plugin/src/main/kotlin/com/zegreatrob/tools/PublishedDelivery.kt)
   against saved releases. Cover a deferred origin, a lost response and a previously accepted plugin.
   Compare proposed actions without running two uploaders. Demonstrate recovery across the upgrade.
4. **Verify task composition.** After separate planning and staging, compare a direct `release` request
   with a caller-defined `ship` task that depends on `release`. Each path must release an approved candidate
   exactly once. If a strict producer input changes, Deliverer must name the file and stop the build before
   tagging or publication. Missing approval must also block both actions. Verify that ordinary builds with
   Gradle’s Isolated Projects enabled still run without release files or credentials.
5. **Adopt in Tools.** Route the normal release through Deliverer with one writer. Keep CLI and Dashboard
   policy in Tools. Verify what build authors can delete from producer declarations, conventions and CI,
   and what they must still supply. Local rehearsals alone cannot establish hosted registry acceptance.
6. **Retire compatibility paths deliberately.** Keep supported Fingerprint entry points working through the
   current major, including compiled callers. Keep recovery readers for existing archives. Document migration
   and verify independent plugin upgrades before proposing removals at a major boundary.

The first design decision to validate is whether the existing publication comparison plus a small amount of
identity and scope information can serve as the interchange format. Prefer reusing it if an independent
producer can write it without learning Fingerprint internals. Defer new public interfaces and artifact
boundaries until the four configurations demonstrate where they are needed.
