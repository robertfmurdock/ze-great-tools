---
load_when: modifying source code (excludes testing, see TESTING.md)
cost: ~700 tokens
brief: decision ownership, type safety, data flow, minimal surface, backward compatibility, API deprecation, formatting
---

# Code Style Playbook

## Purpose

Enforce TDD discipline, test consistency, and maintainable code patterns across the codebase.

## When To Use

- Adding new behavior requiring tests
- Modifying existing code
- Deprecating APIs
- Writing assertions

## Critical Facts

### Test-Driven Development
See `agents.d/context/TESTING.md` for complete TDD cycle, TestMints patterns, and assertion guidelines.

### Functions
- Target <10 lines; break only when clarity demands
- Name intent, not implementation
- **Follow the component's existing mechanism.** When nearby code in the same component already solves the same problem, such as how sibling tasks skip snapshots, use its approach or record why it doesn't fit. See [TOOL-289](../failure-log.md#tool-289).

### Decisions and types
- **Give each decision one owner.** When several branches answer the same question, evaluate the rule once where it belongs and pass the result forward. Recheck when relevant state changes or a trust boundary requires independent validation.
- **Name the decision separately from its effect.** If explaining why a write, request or other action happens takes a list of conditions, express the question as a side-effect-free predicate or value in the caller's vocabulary. Keep simple conditions inline.
- **What mistakes can the compiler prevent?** Let raw inputs represent conflicts so callers get useful errors. After validation, prefer types that make invalid combinations impossible. For example, a resolved ordering can be one of ID, creation, status entry, field date or legacy completion, with direction available only on date-based choices.

### Data Flow
- Before wiring a framework, identify the [decision](#decisions-and-types) and the ordinary Kotlin values needed to make it. Follow the [adapter boundaries](TOOL_DESIGN.md#feature-parity-across-adapters).
- During review, ask whether the decision can be evaluated with those values alone. If it needs callback order, mutable flags or a record of which getters ran, revisit where inputs are combined. See [CLI configuration](TOOL_DESIGN.md#cli-configuration).
- Use immutable structures and functional transforms (`map`, `filter`, `fold`)
- Avoid loops with `break`, `continue`, or mutable accumulators

## Constraints

### Scope
- Feature/bugfix: scope is any function touching changed lines
- Refactor: scope is any file touching changed lines
- Keep edits minimal; preserve behavior unless task changes it

### Minimal Surface
- Start new tools and APIs bare-bones: add a setting, option, or parameter only when a current caller sets it and a test exercises it. For tools that ship several adapters, a caller through any adapter counts for all of them; see [Tool Design](TOOL_DESIGN.md#feature-parity-across-adapters)
- Never leave a parameter, setting, or option that no caller uses
- When porting behavior, question output or options you cannot explain instead of preserving them by default

### Comments
- Refactor into code (names, structure, extracted functions)
- Keep only WHY that cannot be expressed in code

### Backward Compatibility
- Apply compatibility and deprecation rules to [supported APIs](TOOL_DESIGN.md#supported-api-boundaries). For implementation changes, update internal callers together and preserve the supported behavior they deliver.
- When introducing alternatives, test both old and new APIs
- Verify no regression explicitly

### API Deprecation
- New feature must be fully functional and tested before deprecating
- Deprecation annotation must include:
  1. Why (reason)
  2. What to use (replacement API)
  3. When removal (state "may be removed in next major version")
- Use `ReplaceWith` for IDE migration hints
- Remove only at major version boundaries

Example:
```kotlin
@Deprecated("Use newApi() instead. May be removed in next major version", ReplaceWith("newApi()"))
```

### Formatting
- Run `./gradlew formatKotlin -q --console=plain` to fix linting issues
- Use formatter over manual edits

### Tool Safety
- Prefer IDEA refactoring tools (extract function, rename, move) over manual edits when available
- IDEA tools preserve correctness through AST-aware transformations
- Manual edits risk breaking references/imports

## Common Mistakes

- Adding speculative configurability "for future adopters"
- Writing multiple tests before implementing any
- Feature first, tests second
- Batched `./gradlew check -q --console=plain` without seeing individual failures
- Redundant tests verifying same behavior
- Using shell scripts instead of Kotlin tests
- Not following existing test patterns in codebase
- Complex assertion chains without "chopping down"
- Testing structure/presence instead of actual behavior
- Manual edits without considering IDEA refactoring tools
