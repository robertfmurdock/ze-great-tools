package com.zegreatrob.tools.digger.core

import com.zegreatrob.tools.InternalToolsApi

@InternalToolsApi
class MessageDigger(
    majorRegex: Regex = Defaults.majorRegex,
    minorRegex: Regex = Defaults.minorRegex,
    patchRegex: Regex = Defaults.patchRegex,
    noneRegex: Regex = Defaults.noneRegex,
    storyIdRegex: Regex = Defaults.storyIdRegex,
    easeRegex: Regex = Defaults.easeRegex,
    versionRegex: Regex? = null,
    versionRegexScope: String? = null,
    internal val revertRegex: Regex? = null,
) {
    init {
        if (!storyIdRegex.pattern.contains("?<storyId>")) {
            throw RuntimeException("StoryIdRegex must include a storyId group. The regex was: ${storyIdRegex.pattern}")
        }
        if (!easeRegex.pattern.contains("?<ease>")) {
            throw RuntimeException("EaseRegex must include an ease group. The regex was: ${easeRegex.pattern}")
        }
        if (versionRegex != null && !versionRegex.pattern.containsAllSemverGroups()) {
            throw RuntimeException(
                "VersionRegex must include groups named 'major', 'minor', 'patch', and 'none'. The regex was: ${versionRegex.pattern}",
            )
        }
    }

    @Suppress("RegExpRedundantEscape")
    object Defaults {
        val majorRegex = Regex("\\[major\\]", RegexOption.IGNORE_CASE)
        val minorRegex = Regex("\\[minor\\]", RegexOption.IGNORE_CASE)
        val patchRegex = Regex("\\[patch\\]", RegexOption.IGNORE_CASE)
        val noneRegex = Regex("\\[none\\]", RegexOption.IGNORE_CASE)
        val storyIdRegex = Regex("(?<!\\n[^\\n]{0,100000})\\[(?<storyId>.*?)\\]")
        val easeRegex = Regex("-(?<ease>[1-5])-")
    }

    internal val classifier = CommitSubjectClassifier(majorRegex, minorRegex, patchRegex, noneRegex, versionRegex, versionRegexScope)

    private val unifiedTokenRegex = if (classifier.matchFullMessage) {
        classifier.unifiedPattern
    } else {
        versionRegex?.forMessages()
    }

    private val semverTokens = if (unifiedTokenRegex == null) {
        classifier.individualPatterns.map { (_, regex) -> TokenKind.Semver to regex.forMessages() }
    } else {
        emptyList()
    }

    private val tokenRegexes = semverTokens + listOf(
        TokenKind.StoryId to storyIdRegex.forMessages(),
        TokenKind.Ease to easeRegex.forMessages(),
        TokenKind.CoAuthor to coAuthorRegex,
    )

    fun digIntoMessage(input: String) = digIntoMessage(input, classifier.classify(input))

    internal fun digIntoMessage(input: String, semver: SemverType?): MessageDigResult {
        val tokens = tokens(input)
        return MessageDigResult(
            coauthors = tokens.values(TokenKind.CoAuthor, "coAuthors").toList(),
            semver = semver,
            storyIds = tokens.values(TokenKind.StoryId, "storyId").distinct().toList(),
            ease = tokens.values(TokenKind.Ease, "ease").firstOrNull()?.toIntOrNull(),
        )
    }

    private fun tokens(input: String): List<Token> {
        val semver = unifiedTokenRegex?.semverRanges(input).orEmpty()
        return generateSequence(firstToken(input, 0, semver)) { firstToken(input, it.range.last + 1, semver) }.toList()
    }

    private fun firstToken(input: String, from: Int, semverRanges: List<IntRange>): Token? {
        val candidates = tokenRegexes.mapNotNull { (kind, regex) ->
            regex.findAll(input, from).firstOrNull { it.value.isNotEmpty() }?.let { Token(kind, it.range, it) }
        }
        val semver = semverRanges.filter { it.first >= from }.map { Token(TokenKind.Semver, it, null) }
        val relevantSemver = semver.filterNot { span -> candidates.any { it.kind != TokenKind.Semver && span.range.strictlyContains(it.range) } }
        return (candidates.filterNot { token -> relevantSemver.any { token.range.contains(it.range) } } + relevantSemver)
            .minWithOrNull(compareBy({ it.range.first }, { it.kind.ordinal }))
    }
}

private enum class TokenKind { Semver, StoryId, Ease, CoAuthor }

private data class Token(val kind: TokenKind, val range: IntRange, val match: MatchResult?)

private fun IntRange.contains(other: IntRange) = first <= other.first && last >= other.last

private fun IntRange.strictlyContains(other: IntRange) = contains(other) && this != other

private val coAuthorRegex = Regex("Co-authored-by: .* <(?<coAuthors>.*)>", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))

private fun List<Token>.values(kind: TokenKind, group: String) = asSequence()
    .filter { it.kind == kind }
    .mapNotNull { it.match?.groups?.get(group)?.value }

private fun Regex.forMessages() = Regex(pattern, options + RegexOption.IGNORE_CASE + RegexOption.MULTILINE)

internal fun List<SemverType>.highestPrioritySemver() = maxOrNull()
