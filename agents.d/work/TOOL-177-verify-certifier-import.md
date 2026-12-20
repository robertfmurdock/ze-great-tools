# TOOL-177 — Verify the certificate installed by Certifier

**Work card protocol: 6**

## Goal

A caller provisioning a JDK can distinguish an identical repeat from stale trust after rotation. [TOOL-163](../work_completed/TOOL-163-assess-certifier.md) reproduced false success and a localized false failure. RoB decides whether to ship strict verification as a current-major correction or offer it opt-in first, and which certificate formats must be supported.

## Flow

Keep the [plugin](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/CertifierPlugin.kt), [installCert](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt), string inputs and existing path aliases. Resolve the selected home, identify the requested X.509 certificate and inspect that home's cacerts. Accept an identical trusted entry. Import only when absent, then read back and compare encoded certificates. Fail on conflicts, ambiguous input, unreadable state or failed writes. Never silently delete or replace. Report home, store, alias and expected/observed SHA-256 where available, without credentials. Tell callers to verify ownership and rotate on a fresh dedicated JDK or coordinate removal with its owner.

## Constraints and acceptance evidence

- The [functional suite](../../tools/certifier-plugin/src/functionalTest/kotlin/com/zegreatrob/certifier/functional/CertifierPluginFunctionalTest.kt) checks SUCCESS even when the wrong entry survives. Isolate all real writes to a disposable JDK, fail setup if selection escapes it. Start absent, install A, verify exact entry and a fresh default trust manager. Repeat A in English and German. Replace A with B at the same path and require conflict plus unchanged A. Verify recovery on a fresh store. Exercise malformed input and inaccessible store without reporting success.
- Reuse configuration with build cache enabled. Remove the fixture entry between runs and require restoration. Treat mutation as untracked external state. Keep missing-property diagnostics. Document that store membership alone cannot establish endpoint identity.
- Existing correct callers retain their configuration. Inventory any reliance on previously accepted inputs or collision behavior. If a break is needed, ship a tested opt-in alongside the original first, document migration and exercise both before any deprecation. Record shipped evidence, compatibility branches and old cases in [TOOL-156](TOOL-156-january-major-removals.md) before any approved default switch or removal.

## Plan

1. Agree on compatibility with RoB. Reproduce the rotation in the isolated suite, then deliver verification, diagnostics, repeat and recovery evidence together. Keep Gradle selection and JDK access outside the comparison rule.
