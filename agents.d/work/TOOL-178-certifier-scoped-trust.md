# TOOL-178 — Show how to limit private trust to a Gradle test JVM

**Work card protocol: 6**

## Goal

A developer running one integration test task can connect without writing to the JDK. RoB decides whether a tested guide for Gradle Test is useful given the unknown mix of daemon and forked clients. [TOOL-163](../work_completed/TOOL-163-assess-certifier.md) measured a fresh JVM only.

## Flow

In a [Certifier](../../tools/certifier-plugin) guide, show a service owner supplying a verified, versioned trust store through a protected job directory. Check its identity against an independent approved source. Include required baseline roots. Configure only the intended Test task with an absolute javax.net.ssl.trustStore system property, appropriate store type and integrity settings. Declare store contents as task inputs. Fail before launch for missing or unexpected files. Show the task path, worker java.home and approved fingerprint. End the worker, discard the job copy and remove the binding to undo. Describe rotation with fresh workers and a new store.

## Constraints and acceptance evidence

- Prove the example on disposable runtimes with a local HTTPS fixture. Require rejection before configuration, success for the configured worker, rejection for a wrong hostname and rejection in a sibling using the same JDK. Verify unchanged cacerts and a required baseline chain. Rotate at the same path with configuration reuse and require the new service to succeed and the old private issuer to fail. Keep credentials out of logs and source.
- Show how to move off a previously modified home by starting with a clean one. Removing the task property cannot undo an earlier import. Exercise the existing [installCert](../../tools/certifier-plugin/src/main/kotlin/com/zegreatrob/tools/certifier/InstallCertificate.kt) on a separate disposable home for persistent callers. No new API, deprecation or default change. Route any later break through [TOOL-156](TOOL-156-january-major-removals.md) after both paths ship and pass.
- Limit claims to default JSSE clients in that worker. Explain why wrapper downloads, dependency resolution, unrelated forks and custom trust managers need separate provisioning.

## Plan

1. Verify the complete example in an isolated consumer and ship the guide with reproducible checks on the current major. No dependency on changing installCert.
