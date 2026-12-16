# TOOL-117 — Simplify the Work Cards listing pipeline

**Work card protocol: 5**

## Goal

Make selection, extraction, filtering, ordering and display easy to trace without changing public Kotlin signatures, output or error precedence.

## Flow

CLI list and Gradle listWorkCards supply selection and configured fields. Core recognizes filenames, selects matching cards, orders by actual values and fills missing text for display.

## Constraints and acceptance evidence

Preserve exact decimal comparisons, leading zeros, overflow behavior, filtered-out cards, ties, unknown dates and missing display text. Keep existing JVM file facade methods and overloads. Compare shared reports on both platforms and TestKit.

## Plan

1. Make selection explicit and reuse parsed filename components. Keep lookup ambiguity and next-ID overflow decisions local.
2. Separate private field extraction from rendering and reuse the filter field result on accepted cards. Verify no new work for rejected cards and run repository check.

## Execution log

- [TOOL-112](../work_completed/TOOL-112-review-work-cards.md) traced repeated parsing and the ordering dependency on absent values.
