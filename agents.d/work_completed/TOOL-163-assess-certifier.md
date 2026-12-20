# TOOL-163 — Assess Certifier for the January major release

**Work card protocol: 6**

## Goal

A developer needs a build to connect to a private service and be confident it’s talking to the right service without changing what unrelated work trusts.
Give RoB ranked advice for January 2027. Keeping current behavior is a valid finding.

## Outcome and uncertainty

The biggest unknown is which process needs the connection. Repository searches found a [plugin commitment](../../tools/certifier-plugin/build.gradle.kts) to JDK installation and [public string inputs](TOOL-121-review-and-correct-public-api-boundaries.md), but no ordinary consumer build or CI installation outside TestKit. Outside adoption, input formats and the origin of the repeat rule are unknown. If users mainly resolve plugins before project tasks run, a worker recipe misses them. If they already receive managed isolated runners, the platform may solve the entire setup problem.

Ranked advice for RoB under [TOOL-155](TOOL-155-plan-january-major-release-assessments.md#constraints-and-acceptance-evidence), with no adoption or removal approved.

1. [Verify persistent installs](../work/TOOL-177-verify-certifier-import.md). High confidence and highest risk reduction for existing callers. A green rotation can leave the old certificate trusted. Replace English message matching with entry verification. Medium effort for isolated fixtures and store inspection. No migration for ordinary single-certificate installs. Callers relying on collisions would need coordinated rotation. If compatibility requires opt-in, only adopters gain verification immediately. Only a later approved switch could retire the permissive branch and its tests.
2. [Show a scoped worker recipe](../work/TOOL-178-certifier-scoped-trust.md). High isolation benefit for forked clients, uncertain reach. Small configuration change, moderate proof and provisioning work. Avoid JDK writes and rollback immediately for new clean workers. Existing users need clean homes and an approved store. No removal needed.

Keep persistent installation for dedicated JDK owners. Removing it saves the plugin's mutation logic but makes each owner provision every consumer separately or maintain equivalent image setup. No January deletion justified. Route any future break through [TOOL-156](../work/TOOL-156-january-major-removals.md).

## Flow and component map

1. **Intent and question.** Obtain a service name and independently authenticated certificate from its owner. Can we trust that service for one build and see when the trust ends? [Keytool guidance](https://docs.oracle.com/en/java/javase/21/docs/specs/man/keytool.html) matters because automated import skips confirmation. A CA can authorize multiple services. Keep hostname verification.
2. **Entry and selection.** Apply [com.zegreatrob.tools.certifier](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/CertifierPlugin.kt), configure installCert with jdkSelector = "21" and certificatePath = "service.crt", then run `./gradlew installCert`. Both strings are required. [InstallCertificate](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt) asks Gradle for a launcher by language version. Compare javaToolchains locations with the actual client's java.home and store override. A matching major alone cannot identify the installation.
3. **Mutation.** That home's bin/keytool receives the path as both file and alias, -cacerts, -storepass changeit and -noprompt. The caller needs a writable store with compatible credentials. Moving a file changes its alias and may leave prior trust behind. The task merges both streams and accepts zero or any failure containing “already exists”. Otherwise it reports “Unexpected error” with tool output. Success names neither home nor certificate. On a conflict verify the alias and fingerprints with the owner, provision a clean dedicated home or have the owner remove only the confirmed stale entry, then restart affected clients. Retrying a renamed file cannot revoke A.
4. **Consumer.** Subsequent default clients sharing that store, including unrelated builds, can see the change until removal or replacement. A daemon, wrapper, test or JavaExec fork can use another home, an initialized context or a custom manager. [JSSE lookup](https://docs.oracle.com/en/java/javase/21/security/java-secure-socket-extension-jsse-reference-guide.html) prefers an explicit store, then jssecacerts, then cacerts. A project task is too late for bootstrap and earlier resolution.

## Evidence and test walkthrough

At `1e506833`, used the local plugin jar in an offline Gradle 9.9.4 consumer. Disabled discovery and downloads and checked that the sole version 21 candidate was a disposable Corretto 21.0.1 copy. Generated two self-signed EC fixtures. Observed fresh JVM default TrustManagerFactory accepted issuers by subject and serial, and compared exported alias DER with input.

| Action | Gradle observation | Consumer evidence |
| --- | --- | --- |
| Clean home, then import A | Success | Neither fixture before, A after |
| Repeat A in English | Success | Same alias retained through rotation |
| Replace service.crt with B | Success | Only A of the pair. Export SHA-256 prefix 59aa3f51 matched A, input ffcb801e was B |
| Restore input A with German keytool | Failure | “ist bereits vorhanden” missed the literal English check |
| Put B in a copy of the pre-import baseline | No plugin needed | Fresh JVM with -Djavax.net.ssl.trustStore pointing there saw B only, next unconfigured JVM saw A only |

All three English actions executed with build cache enabled and the latter two reused configuration. @CacheableTask declares string inputs, no file content or outputs representing external state. The stale result came from accepting the collision. There was no cached import. This measures trust anchors in new processes, leaving HTTPS, endpoint identity, other vendors and live daemon refresh unproved.

[CertifierPluginFunctionalTest](../../tools/certifier-plugin/src/functionalTest/kotlin/com/zegreatrob/certifier/functional/CertifierPluginFunctionalTest.kt) review with Testmints, outside in.

- `canRunInstallCertTask` promises task execution. writeBuildFile hides the localhost certificate and selector defaults. TempDir isolates the project only. A no-op or stale entry still satisfies TaskOutcome.SUCCESS. The proposed isolated scenario makes A at the same alias visible before requesting B, then checks failure and retained A. An absent-to-A check independently catches a no-op. Avoided running the suite against shared installations.
- `willEmitErrorWhenNoJdkSelected` and `willEmitErrorWhenNoCertificateSelected` omit one input and check its specific Gradle diagnostic. Neither detects a wrong but valid runtime. `installCertIsConfigurationCacheCompatible` checks store/reuse strings under dry run (-m), skipping mutation.
- Gradle/JVM is the only adapter. Absent, identical, conflicting and unreadable entry decisions and repeat scenarios could use ordinary common Kotlin values. Keep them local until a second caller exists. Gradle owns selection and execution, the host owns permissions, X.509 parsing, encoded equality, process results and store access. Only integrated evidence connects those to the selected JVM.

## Removing the install step

A reviewed Test task can point just its forks at a protected job store containing approved roots plus B. Show task, home and fingerprint before connection. On mismatch stop and refresh from the owner. End workers and discard the copy afterward. All default clients inside that process share the choice. Sibling forks and the daemon need their own wiring. The setting replaces the default root set, so a private-only store can break public dependencies. For earlier resolution the runner owner would have to provision the actual client before startup and isolate daemon reuse.

This approximates the recipe below but leaves distribution and renewal with the service team. A named recipe needs a trusted directory mapping services to identities. Invitations need a known signer, expiry and revocation. Signed runner policy could remove all developer steps if platform owners authenticate policy, isolate jobs and handle rotation and local parity. No such infrastructure established here. Simply distributing another import command retains the same alias and shared-state risks.

## Execution log

- 2026-12-20 — Independent first pass, brief only. Assume the developer knows the service but may lack independent evidence of its certificate. A signed invitation shows “Payroll staging · verified by Platform · this build only” and follows renewals. A reviewed `service("payroll-staging")` recipe shows expected and received identities on failure, simplest given a trusted directory. Otherwise the invitation supplies provenance. Most exciting was eliminating setup entirely. An isolated runner receives signed project permissions and names the owning team when an unexpected service blocks the build.
- 2026-12-20 — Rotation and locale probes separated installation correctness from trust scope. Whole-change review checked the original brief, implementation, suite assertions, inventory and both proposed cards. Kept the process example independent of the installer and limited its claims to fresh clients. No production or test changes.
