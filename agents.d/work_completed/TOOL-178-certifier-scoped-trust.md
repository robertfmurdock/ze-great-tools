# TOOL-178 — Show how to limit private trust to a Gradle test JVM

**Work card protocol: 6**

## Goal

A developer running one integration test task can connect without writing to the JDK. RoB decides whether a tested guide for Gradle Test is useful given the unknown mix of daemon and forked clients. [TOOL-163](../work_completed/TOOL-163-assess-certifier.md) measured a fresh JVM only.

## Flow

In a [Certifier](../../tools/certifier-plugin) guide, show a service owner supplying a verified, versioned trust store through a protected job directory. Check its identity against an independent approved source. Include required baseline roots. Configure only the intended Test task with an absolute javax.net.ssl.trustStore system property, appropriate store type and integrity settings. Declare store contents as task inputs. Fail before launch for missing or unexpected files. Show the task path, worker java.home and approved fingerprint. End the worker, discard the job copy and remove the binding to undo. Describe rotation with fresh workers and a new store.

## Constraints and acceptance evidence

- Prove the example on disposable runtimes with a local HTTPS fixture. Require rejection before configuration, success for the configured worker, rejection for a wrong hostname and rejection in a sibling using the same JDK. Verify unchanged cacerts and a required baseline chain. Rotate at the same path with configuration reuse and require the new service to succeed and the old private issuer to fail. Keep credentials out of logs and source.
- Show how to move off a previously modified home by starting with a clean one. Removing the task property cannot undo an earlier import. Exercise the existing [installCert](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt) on a separate disposable home for persistent callers. No new API, deprecation or default change. Route any later break through [TOOL-156](../work/TOOL-156-january-major-removals.md) after both paths ship and pass.
- Limit claims to default JSSE clients in that worker. Explain why wrapper downloads, dependency resolution, unrelated forks and custom trust managers need separate provisioning.

## Outcome and component map

The [README](../../tools/certifier-plugin/README.md) directs single-task callers to the
[worker guide](../../tools/certifier-plugin/worker-trust.md). The owner supplies a certificate-only JKS and independent
whole-file SHA-256 approval. The named Test task tracks both, checks the bytes before forking and passes the absolute
path and JKS type to default JSSE clients. The mount must stay protected through use because JSSE opens it separately.
No plugin or default changed. RoB retains the adoption decision. The mix of daemon and worker callers remains unknown.

## Execution log and test walkthrough

- 2026-12-20 — At d48c5790, exercised the guide in a scratch Gradle 9.9.4 consumer with Corretto 21.0.1 copies,
  discovery and downloads disabled. Local OpenSSL servers each used a distinct CA and a leaf for localhost.
  Testmints review of Probe.connections used individual output lines as the oracle. Gradle success alone permits
  every handshake to fail. No repository test or build change.
- Clean integrationTest rejected all chains (PKIX). With A and Base approved, both returned HTTP 200, B failed PKIX
  and the same A endpoint via IP failed SAN matching. Sibling test printed the same clean java.home and rejected all
  chains, exposing any shared import. Replacing only the bytes with B and Base triggered the digest guard before
  worker output. Updating approval reused configuration and ran integrationTest without forcing it. B and Base
  returned 200 and A failed PKIX, ruling out accumulated trust. Removing the file failed input validation.
  Clean cacerts SHA-256 stayed 199ffd9b3924cdba95adf3fbd3f2bcbaa18a524184a225e3765fa0db45d6397c.
- With the other copy as sole JDK 21, the local plugin jar's verified installCert reported matching A fingerprints
  (bdb6d7e4260c prefix). Fresh unbound test reached A on that home and rejected B and Base. Local evidence only.
- Whole-change review checked task input tracking, configuration reuse, credential handling, links and rollback.
  Kept the fixture as reproducible manual steps. IDEA formatted and inspected both guides without findings.
