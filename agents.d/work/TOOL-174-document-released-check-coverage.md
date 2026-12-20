# TOOL-174 — Show which released GitHub Checks plugin reports included work

**Work card protocol: 6**

## Goal

Proposed by [TOOL-161](../work_completed/TOOL-161-assess-github-checks.md). Let a composite build owner get live paths without a source checkout. RoB decides whether to pin 5.9.0 or a later verified release in the example.

## Flow

Follow the [install guide](../../tools/github-checks-plugin/README.md) from the root plugin declaration through a task depending on included work. Identify the release offering both paths and the disconnected command-line limit. Existing 5.8.0 consumers can keep completion-only included coverage or change just the version.

## Constraints and acceptance evidence

Use the documented plugin ID and chosen published version in a disposable consumer. Against loopback with dummy credentials, reproduce the [overlap scenario](../../tools/github-checks-plugin/src/test/kotlin/com/zegreatrob/tools/checks/ChecksTest.kt) on cache store and reuse. Verify both qualified paths, survivor and successful conclusion. Check the 5.8.0 contrast against tagged source. Verify guide links and IDEA checks. No behavior change or removal for [TOOL-156](TOOL-156-january-major-removals.md).

## Plan

1. Verify the pinned consumer and update installation and observer sections together.
