# TOOL-177 — Verify the certificate installed by Certifier

**Work card protocol: 6**

## Goal

A caller provisioning a JDK can distinguish an identical repeat from stale trust after rotation. [TOOL-163](../work_completed/TOOL-163-assess-certifier.md) reproduced false success and a localized false failure.

## Flow and component map

1. **Gradle selection.** The [plugin](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/CertifierPlugin.kt) still registers [installCert](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt). Both strings remain required. The task resolves the selected launcher and preserves the literal path alias. With verifyInstallation unset or false it retains keytool file handling and English collision matching. [Migration](../../tools/certifier-plugin/README.md) shows the opt-in. Both paths run untracked because cacerts changes outside Gradle.
2. **Verification.** [VerifiedInstallation](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/VerifiedInstallation.kt) passes the input bytes to [parseCertificate](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/CertificateInput.kt) for PEM decoding, binary length validation and single-certificate selection, then checks the selected home's cacerts. Only an absent alias reaches the task's keytool callback, which imports the parsed DER via stdin. A zero exit requires readback. Encoded equality decides success. Conflicts report the target, fingerprints and recovery without deleting anything.
3. **Consumer.** A fresh [default trust manager](../../tools/certifier-plugin/src/functionalTest/resources/Trusted.java) in the selected home sees the installed certificate. This checks accepted issuers only. Endpoint identity, validity, custom stores and already initialized clients remain outside scope.

## Outcome and test walkthrough

[Functional suite](../../tools/certifier-plugin/src/functionalTest/kotlin/com/zegreatrob/certifier/functional/CertifierPluginFunctionalTest.kt) on a copied JDK 21 with an empty store per scenario. Gradle must resolve the copy before execution.

- **Gradle selection.** willEmitErrorWhenNoJdkSelected and willEmitErrorWhenNoCertificateSelected retain specific property failures. defaultStillImportsFirstBundledCertificateAndAcceptsEnglishCollision demonstrates the compatibility hazard with the existing two-certificate localhost.crt fixture. No ordinary consumer build found in-tree. External usage unknown.
- **Verification.** identicalRepeatsSucceedInEnglishAndGerman checks both repeats and the entry. restoresSinglePkcs7CertificateAfterExternalRemovalWithCachesEnabled checks the initial entry and restoration on configuration reuse with build cache enabled. rejectsPemBundleWithoutImportingAnEntry, rejectsPkcs7ChainWithoutImportingAnEntry and rejectsMalformedSuffixWithoutImportingValidPrefix require input failures and an absent alias. [rejectsTrailingBytesAfterDerCertificate and rejectsTrailingBytesAfterSingleCertificatePkcs7](../../tools/certifier-plugin/src/test/kotlin/com/zegreatrob/tools/certifier/CertificateInputTest.kt) directly exercise the binary length check that malformed PEM never reaches. missingStoreFailsWithoutCreatingOne checks read failure and absence. [successfulExitWithoutWritingTheEntryFailsVerification](../../tools/certifier-plugin/src/test/kotlin/com/zegreatrob/tools/certifier/VerifiedInstallationTest.kt) failed when readback was deliberately bypassed.
- **Consumer.** rotationAtSamePathFailsAndKeepsOriginalTrust replaces PEM A with DER B under reused configuration. It requires failure, both fingerprints, exact retained A and only A of the pair trusted. freshStoreAcceptsRotatedDerCertificate checks target diagnostics, no password in info output, exact B and only B trusted on a clean store.

## Execution log

- 2026-12-20 — RoB chose opt-in until the upcoming major and indicated single-certificate PKCS#7 alongside PEM and DER. Limited binary input to definite-length objects. [TOOL-156](../work/TOOL-156-january-major-removals.md) tracks the major transition. No deprecation or release claimed.
- The old success-only check missed a stale alias and wrote to the selected shared installation. Reproduced unexpected success on rotation in isolation. Gradle preferred the current JVM despite disabled discovery, so TestKit pins its JVM too. The copied baseline already trusted A under another alias, hence the empty store.
- Whole-change Testmints, production and Gradle review retained strict framing after CertificateFactory accepted trailing garbage. Independent review (under a minute, token count unavailable) led to guarding missing-property runners, testing false-success readback and moving the password out of logged command arguments after an info-level failure. IDEA formatted and inspected the migration guide.
- 2026-12-20 — Reopened during sign-off to isolate parsing from installation and test binary rejection. Both new tests failed with the length guard bypassed because Java accepted the valid prefix. Restored the guard and verified the module including valid DER and PKCS#7 installs. Testmints and design review confirmed no change to Gradle selection or legacy handling. Reclosed after review.
