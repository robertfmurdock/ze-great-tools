# TOOL-307 — Select JVM runtime variants for plugin tests

**Work card protocol: 8**

## Goal

Digger and Tagger functional tests should load the intended plugin runtime even when a producer offers multiple variants.

## Flow

The [Digger](../../tools-tests/digger-plugin-test/build.gradle.kts) and [Tagger](../../tools-tests/tagger-plugin-test/build.gradle.kts) testedPlugin configurations supply TestKit plugin classpaths. [Work Cards](../../tools-tests/work-cards-plugin-test/build.gradle.kts) already requests library, Java runtime and standard JVM attributes.

## Constraints and acceptance evidence

Verify the selected variants and run the functional consumers including Tagger’s Digger dependency. Preserve plugin coordinates, classpaths and published metadata. Prefer existing dependency reports and tests over a new harness.

## Outcome

Digger and Tagger now request the same three testedPlugin attributes as Work Cards. The change is confined to test consumers. Their coordinates and published components are unchanged.

**Independent review** — A read-only reviewer compared both scripts with Work Cards and the selected variant reports during the shared 25-second review of TOOL-306 and TOOL-307. No findings on variant selection. Token usage unavailable.

## Execution log

- Gradle dependencyInsight showed runtimeElements for Digger, Tagger and Tagger’s Digger dependency before the change, with blank requests for the three attributes. Each request now matches the provider’s library, java-runtime and standard-jvm values. Both plugin-under-test metadata files remained byte-identical.
- The standalone tools-tests invocation could not resolve its own test library. Running through the root composite provided the required substitutions.
- Forced reruns executed 97 Digger and 189 Tagger functional tests. All 286 passed with no skips, failures or errors.
