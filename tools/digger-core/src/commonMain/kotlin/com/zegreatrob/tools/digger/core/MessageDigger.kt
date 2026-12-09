package com.zegreatrob.tools.digger.core

class MessageDigger(
    majorRegex: Regex = Defaults.majorRegex,
    minorRegex: Regex = Defaults.minorRegex,
    patchRegex: Regex = Defaults.patchRegex,
    noneRegex: Regex = Defaults.noneRegex,
    storyIdRegex: Regex = Defaults.storyIdRegex,
    easeRegex: Regex = Defaults.easeRegex,
    versionRegex: Regex? = null,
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
        val storyIdRegex = Regex("\\[(?<storyId>.*?)\\]")
        val easeRegex = Regex("-(?<ease>[1-5])-")
    }

    private val semverRegexes = listOf(
        SemverType.Major to majorRegex,
        SemverType.Minor to minorRegex,
        SemverType.Patch to patchRegex,
        SemverType.None to noneRegex,
    ).map { (type, regex) -> type to regex.forMessages() }

    private val unifiedRegex = versionRegex?.forMessages()

    private val tokenRegexes = (if (unifiedRegex == null) semverRegexes.map { (_, regex) -> TokenKind.Semver to regex } else emptyList()) +
        listOf(
            TokenKind.StoryId to storyIdRegex.forMessages(),
            TokenKind.Ease to easeRegex.forMessages(),
            TokenKind.CoAuthor to coAuthorRegex,
        )

    fun digIntoMessage(input: String): MessageDigResult {
        val tokens = tokens(input)
        return MessageDigResult(
            coauthors = tokens.values(TokenKind.CoAuthor, "coAuthors").toList(),
            semver = semverOf(input.subject()),
            storyId = tokens.values(TokenKind.StoryId, "storyId").firstOrNull(),
            ease = tokens.values(TokenKind.Ease, "ease").firstOrNull()?.toIntOrNull(),
        )
    }

    private fun semverOf(subject: String) = if (unifiedRegex != null) {
        unifiedRegex.highestSemverGroup(subject)
    } else {
        individualSemverOf(subject)
    }

    private fun individualSemverOf(subject: String) = semverRegexes
        .filter { (_, regex) -> regex.containsMatchIn(subject) }
        .maxOfOrNull { (type, _) -> type }

    private fun tokens(input: String): List<Token> {
        val semver = unifiedRegex?.semverRanges(input).orEmpty()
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

private fun String.subject() = lineSequence().firstOrNull()?.trim().orEmpty()

private fun Regex.forMessages() = Regex(pattern, options + RegexOption.IGNORE_CASE + RegexOption.MULTILINE)

fun List<SemverType>.highestPrioritySemver() = maxOrNull()
