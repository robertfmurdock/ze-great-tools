# Certifier

For one Gradle test task, [scope trust to its workers](worker-trust.md) without changing the JDK.
For persistent trust across clients, use the installation steps below.

Use a dedicated, writable JDK. Confirm its location with `./gradlew javaToolchains` and authenticate the certificate
and its SHA-256 fingerprint with the service owner before importing. A language version can match several installations.

With `com.zegreatrob.tools.certifier` applied, configure the task in build.gradle.kts and run `./gradlew installCert`.

```kotlin
tasks.installCert {
    jdkSelector.set("21")
    certificatePath.set("service.crt")
    verifyInstallation.set(true)
}
```

Tools 5 retains keytool's input handling and treats an English “already exists” error as success by default.
Tools 6 will verify installations by default. Choose `verifyInstallation.set(false)` explicitly to keep the
legacy behavior. On 5.x versions with the migration warning, choose either value before build logic reads
or finalizes the property. Reading the default can stop the task before import with `warningsAsErrors`,
even if you override it later.
A localized repeat can fail and a successful repeat can leave an old certificate installed.
To migrate, supply one approved X.509 certificate in PEM or DER, or a definite-length PKCS#7 container with one
certificate, and enable verification. Split bundles with the owner first. Keep the configured path unchanged because
it also names the alias. Relative paths resolve from the project directory.

Verification checks the selected JDK's cacerts using the default password. It accepts an identical trusted entry,
imports a missing one and reads it back. Compare the reported home, store, alias and fingerprints with your intended
client and certificate. Serialize changes to the store. On conflict, verify ownership and provision a fresh dedicated
JDK or coordinate removal with its owner. Changing the alias leaves old trust in place.

Trust persists for other clients of that store. Restart affected clients and check for trust store overrides.
Store membership alone cannot establish endpoint identity or certificate validity. Keep TLS hostname verification
enabled.

## Fail on warnings

Warnings print as `WARNING:` lines and the task continues by default. To make any warning fail `installCert`
before it changes the trust store, enable warnings as errors.

```kotlin
tasks.installCert {
    warningsAsErrors.set(true)
}
```
