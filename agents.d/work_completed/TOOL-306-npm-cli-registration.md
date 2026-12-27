# TOOL-306 — Register npm CLI tasks without afterEvaluate

**Work card protocol: 8**

## Goal

CLI authors can configure distribution tasks during normal project configuration in either Kotlin plugin order. Keep the internal convention’s existing DSL and package behavior.

## Flow

[NpmCliPlugin](../../tools-plugins/src/main/kotlin/com/zegreatrob/tools/plugins/NpmCliPlugin.kt) observes Kotlin JS targets, connects their metadata and executable outputs to jsCliTar, jsLink and jsPublish, and hands the same archive to snapshot and stable publication.

## Constraints and acceptance evidence

Cover configuration before evaluation ends, late target declarations, both plugin orders, cache reuse, linked launcher rebuilds, guide selection and exact package bytes. Retain source-map support, installation prerequisites and Work Cards exceptions. Intercept publication locally.

## Outcome

The internal convention registers CLI tasks when Kotlin Multiplatform is applied. The JS target callback attaches package metadata and source-map handling. A provider defers npm project lookup until Kotlin has created its Node extension. Publishing reads the configured version lazily. Neither the convention nor the [publication fixture](../../tools-plugins/src/test/kotlin/com/zegreatrob/tools/plugins/NpmCliPluginTest.kt) needs afterEvaluate.

**Independent review** — A read-only reviewer checked the production wiring and tests in about 25 seconds, token usage unavailable. The reviewer found that early task lookup only ran with Kotlin first. I changed the existing snapshot and release cases to use opposite plugin orders and reviewed the final test adjustment locally.

## Execution log

- A direct lookup before declaring targets failed with “Task with name 'jsPublish' not found in root project 'fixture'.” The first callback implementation accessed kotlinNodeJs too early. Deferring that lookup fixed the target lifecycle issue.
- TestKit configures jsPublish before targets, intercepts both npm calls and inspects both archives across configuration cache reuse. Link tests execute the changed launcher after a real Kotlin sync. No package was published.
- The three 9.8.7 npm tarballs and three JVM ZIPs matched the pre-migration baseline byte for byte. All three commands linked into an isolated prefix showed the correct version and help. Digger and Tagger both displayed their guides.
