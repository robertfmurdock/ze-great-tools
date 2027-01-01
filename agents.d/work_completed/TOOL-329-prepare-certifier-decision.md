# TOOL-329 — Resolve the Certifier installation default before v6

**Work card protocol: 8**

## Goal

Give installCert users a clear migration or a documented decision to retain the existing default. Follow the [preparation handoff](TOOL-156-january-major-removals.md#preparation-handoff).

## Flow

Trace omitted and explicit `verifyInstallation` through import and readback. Keep omission on the current path throughout 5.x.

## Constraints and acceptance evidence

Compare single certificates, bundles, alias collisions, repeat imports and rotation. Record public availability, supported formats and what explicit settings preserve. Distinguish strict verification from deleting the legacy path.

## Outcome and component map

2027-01-01 — The [install task](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt) defaults to checking one certificate and reading back the installed entry. Explicit false preserves keytool file import.

### Test walkthrough

[CertifierPluginFunctionalTest](../../tools/certifier-plugin/src/functionalTest/kotlin/com/zegreatrob/certifier/functional/CertifierPluginFunctionalTest.kt) rejectsPemBundleByDefaultWithoutImportingAnEntry checks the empty store. The consolidated explicitLegacyMode case imports the first certificate and tolerates an English collision with warnings escalated. rotationAtSamePathFailsAndKeepsOriginalTrust checks the original entry survives. Simulated missing readback remains a unit check. No system trust store changed.

See the [6.0.0 release evidence](TOOL-156-january-major-removals.md#release-evidence) and [migration steps](../../docs/upgrading-to-v6.md).

**Independent review** — See [cutover reviews](TOOL-156-january-major-removals.md#execution-log) and the preparation reviews below. The coordinator reconciled the final tag diff and guide after fixes. No second registry inspection or independent review of this closeout text.

## Execution log

- 2026-12-30 — RoB approved verified installation by default at v6, with an explicit legacy opt-out. The single-certificate and readable store requirements prevent a stale alias from passing as an installation.
- The existing isolated store case failed on zero warnings. Independent review (30 s, tokens unavailable) led to a bundle for explicit false, and identified early finalization as a risk. The first implementation passed with configuration cache but missed the warning without it. Declaring configuration warnings as a task input lets Gradle resolve them alongside the effective choice. An explicit caller finalizing the property before task input evaluation may still hide the source. The task remains untracked.
- Reused the two import calls for cache-on and cache-off coverage. The isolated-store suite passed in 15.53 s. The bundle and collision case took 1.084 s versus 1.111 s previously. Both installs are needed to distinguish alias conflict from a fresh import. Explicit false with strict warnings took 0.501 s. No new JDK copies or test builds. Separate cache reuse, readback, rotation and synthetic escalation cases still pass.
- The [5.30.0 release](https://github.com/robertfmurdock/ze-great-tools/releases/tag/5.30.0) retains Certifier 5.25.1. Checked the archived sources at that origin for the property and both paths. [Portal metadata](https://plugins.gradle.org/m2/com/zegreatrob/tools/certifier/com.zegreatrob.tools.certifier.gradle.plugin/maven-metadata.xml) reported 5.11.1 and [Central](https://repo.maven.apache.org/maven2/com/zegreatrob/tools/certifier-plugin/maven-metadata.xml) reported 5.11.0. The 5.11.1 sources lack the setting. [TOOL-325](../work_completed/TOOL-325-verify-5x-delivery.md) subsequently confirmed the public pin. No external usage inferred.
- 2027-01-01 — [TOOL-325](../work_completed/TOOL-325-verify-5x-delivery.md) confirmed the 5.31.0 migration pin.

## Cutover handoff

- In [InstallCertificate](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt), replace the marked convention with `.convention(true)`. Delete `usedDefault`, the warning provider and `VERIFICATION_WARNING`. Preserve the synthetic channel and untracked task. On a supporting 5.x plugin use `tasks.installCert { verifyInstallation.set(true) }` with one certificate. Explicit false selects keytool file import.
- [TestKit](../../tools/certifier-plugin/src/functionalTest/kotlin/com/zegreatrob/certifier/functional/CertifierPluginFunctionalTest.kt) checks actual contents of an isolated store. Omission imports the first bundled certificate and tolerates a conflicting English repeat. Verification rejects bundles before writing, accepts matching English and German repeats, rejects rotation at the same alias while retaining original trust, accepts DER in a fresh store and reinstalls one PKCS#7 certificate after external removal with caches enabled. Unit checks own binary suffix rejection and missing readback after successful keytool exit. No further JDK copies needed for those checks.
- In the bundle and collision case switch `verify = null` to false and remove the warning assertions. Use `verify = null` for the strict bundle rejection. Keep keytool file handling, `validateResult`, explicit false, property validation, rotation, readback and synthetic warnings.

## Prior evidence and decision history

- [Certifier](../work_completed/TOOL-177-verify-certifier-import.md) — RoB chose opt-in until the upcoming major on 2026-12-20. Gradle installCert callers can [enable verifyInstallation](../../tools/certifier-plugin/README.md) with one PEM, DER or single-certificate PKCS#7 input. The default can accept bundles and English alias conflicts, and fail localized repeats. Local TestKit covers both paths including defaultStillImportsFirstBundledCertificateAndAcceptsEnglishCollision. Shipped versions and external reliance unknown. Confirm the major default and any removal separately after release proof. Review the file-based import, validateResult and legacy-only scenario then. Preserve strict rotation, readback and property checks.
