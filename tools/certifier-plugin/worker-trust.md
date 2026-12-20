# Trust a private service in one Gradle test task

Use this when the HTTPS call happens inside `integrationTest`. Every client using the default JSSE trust manager
in that worker shares the roots. A private CA can authorize many names. Keep hostname checks enabled.

Start with a clean JDK. If you used [installCert](README.md), select a fresh toolchain and check the worker's
`java.home`. Removing a task property leaves earlier imports intact. Wrapper downloads and daemon dependency
resolution happen outside the worker, often before it starts. Provision those clients separately, as well as
other forks and clients that build their own trust managers.

## Bind an approved store

1. Ask the service owner for a versioned, certificate-only JKS and a list of approved root fingerprints.
   Include the baseline roots your tests still need. An explicit store replaces the default set.
   Have the owner verify the entries with `keytool -list -v -keystore service.jks -storetype JKS` using the
   interactive password prompt.
2. Obtain the SHA-256 of the **whole file** for that version through an independently authenticated channel,
   such as a signed release manifest. Set `APPROVED_STORE_SHA256` to its 64 lowercase hex digits in protected
   job configuration. Computing the expected value from the downloaded copy would accept a substitution.
3. Mount the file at `job/service.jks` under the module in an isolated checkout. Keep the file and directory
   read-only to the build and stable until all workers exit. Exclude the mount from Git and job artifacts.
   Use only trusted build code. A writable path could change between verification and JSSE opening the file.

Put the imports first in `build.gradle.kts` and the block after registration of the existing test task.
No Certifier plugin is required. The JKS reader here uses no password, so it skips the internal integrity
check. The independently pinned digest and protected mount supply integrity. Keep private keys and credentials
out of the worker, JVM arguments and logs.

```kotlin
import java.nio.file.Files
import java.security.MessageDigest
import java.util.HexFormat

tasks.named<Test>("integrationTest") {
    val store = layout.projectDirectory.file("job/service.jks").asFile
    val approved = providers.environmentVariable("APPROVED_STORE_SHA256")
    inputs.file(store).withPathSensitivity(PathSensitivity.NONE)
    inputs.property("approvedStoreSha256", approved)
    systemProperty("javax.net.ssl.trustStore", store.absolutePath)
    systemProperty("javax.net.ssl.trustStoreType", "JKS")

    doFirst {
        check(!Files.isSymbolicLink(store.toPath())) { "Unexpected trust store link" }
        val hash = MessageDigest.getInstance("SHA-256").digest(store.readBytes())
        val fingerprint = HexFormat.of().formatHex(hash)
        check(fingerprint == approved.get()) { "Unapproved trust store for $path" }
        logger.lifecycle("$path approved store SHA-256 $fingerprint")
    }
}
```

Run `./gradlew integrationTest --rerun-tasks --no-build-cache` for a live check. Gradle validates the required
inputs before execution. A link or digest mismatch stops the task before launch. Compare the logged task path
and digest with the approval. Print `System.getProperty("java.home")` inside the test before connecting and
check the test report for the actual JDK.

To rotate, finish the workers, replace the mount with a newly approved version without the retired root,
update the digest and start fresh workers. To undo, end the workers, remove the block and job setting and
discard the job copy. A running client can retain an initialized TLS context.

## Reproduce the checks locally

Use a scratch Java project with Gradle 9.9.4, a clean disposable JDK 21 and OpenSSL. Check
`./gradlew javaToolchains` and record `shasum -a 256 "$WORKER_HOME/lib/security/cacerts"` for the selected
home. Start with an empty `settings.gradle.kts` and this `build.gradle.kts`.

```kotlin
plugins { java }
java.toolchain.languageVersion.set(JavaLanguageVersion.of(21))
repositories { mavenCentral() }
dependencies { testImplementation("junit:junit:4.13.2") }
tasks.register<Test>("integrationTest") {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
}
tasks.withType<Test>().configureEach { testLogging.showStandardStreams = true }
```

In a private scratch directory, generate three independent issuers and DNS-only server certificates.
Run the following for each of `A`, `B` and `Base`, changing `i` each time.

```sh
i=A
openssl req -x509 -newkey ec -pkeyopt ec_paramgen_curve:prime256v1 -nodes \
  -keyout "$i.key" -out "$i.crt" -subj "/CN=$i" -addext basicConstraints=critical,CA:TRUE
openssl req -new -newkey ec -pkeyopt ec_paramgen_curve:prime256v1 -nodes \
  -keyout "$i.leaf.key" -out "$i.csr" -subj /CN=localhost
echo 'subjectAltName=DNS:localhost' > ext
openssl x509 -req -in "$i.csr" -CA "$i.crt" -CAkey "$i.key" -out "$i.pem" -extfile ext
```

Create two stores at the source. Repeat with `i=B`. Record each digest before copying anything to the consumer.
Use a temporary password at the prompts. Start each server in its own terminal.

```sh
i=A
keytool -importcert -alias Base -file Base.crt -storetype JKS -keystore "$i.jks"
keytool -importcert -alias "$i" -file "$i.crt" -storetype JKS -keystore "$i.jks"
shasum -a 256 "$i.jks"

openssl s_server -accept 127.0.0.1:48760 -www -cert A.pem -key A.leaf.key -quiet
openssl s_server -accept 127.0.0.1:48761 -www -cert B.pem -key B.leaf.key -quiet
openssl s_server -accept 127.0.0.1:48762 -www -cert Base.pem -key Base.leaf.key -quiet
```

Save this probe as `src/test/java/Probe.java`. It reports handshake failures so you can inspect all four
results in one worker. Judge each line against the table even when Gradle reports success.

```java
import javax.net.ssl.*;
import java.net.*;

public class Probe {
    @org.junit.Test
    public void connections() throws Exception {
        System.out.println("java.home=" + System.getProperty("java.home"));
        for (String endpoint : new String[]{"localhost:48760", "localhost:48761", "localhost:48762", "127.0.0.1:48760"}) {
            var c = (HttpsURLConnection) URI.create("https://" + endpoint).toURL().openConnection();
            c.setConnectTimeout(3000);
            c.setReadTimeout(3000);
            try {
                System.out.println(endpoint + " " + c.getResponseCode());
            } catch (SSLHandshakeException e) {
                System.out.println(endpoint + " " + e.getMessage());
            } finally {
                c.disconnect();
            }
        }
    }
}
```

First run `./gradlew integrationTest` without the binding. Then add the binding, mount A and export its
approved digest. Repeat **the same command** for each remaining step, without forcing a rerun.

```sh
./gradlew integrationTest test --configuration-cache --no-build-cache
```

| Step                                               | Expected result                                                                                                                               |
|----------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------|
| Clean worker                                       | All four connections fail certificate path validation.                                                                                        |
| A approved                                         | Integration gets HTTP 200 for A and Base, a path failure for B and an IP name mismatch for A. Sibling test rejects all four on the same home. |
| Replace A with B at the same path, keep A approval | Integration fails before launch with an unapproved store.                                                                                     |
| Approve B                                          | Configuration cache is reused. Integration runs again, gets 200 for B and Base and rejects A by path validation.                              |
| Remove the file                                    | Gradle reports a missing input before launch.                                                                                                 |

Compare the original cacerts digest again. It should be identical.

For an optional persistent comparison, use a **different** disposable JDK as the sole matching toolchain.
Follow the [verified installation steps](README.md) with A.crt as service.crt.
Run `./gradlew test --rerun-tasks`. The sibling should now reach A on that home.

Stop the servers and discard the scratch files, including the unencrypted fixture keys and disposable JDKs.
