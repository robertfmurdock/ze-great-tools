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

    private val semverTokenRegexes = unifiedRegex?.let(::listOf) ?: semverRegexes.map { (_, regex) -> regex }

    private val tokenRegexes = semverTokenRegexes.map { TokenKind.Semver to it } +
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

    private fun tokens(input: String) = generateSequence(firstToken(input, 0)) { firstToken(input, it.match.range.last + 1) }
        .toList()

    private fun firstToken(input: String, from: Int) = tokenRegexes
        .mapNotNull { (kind, regex) -> regex.firstNonEmptyMatch(input, from)?.let { Token(kind, it) } }
        .minWithOrNull(compareBy({ it.match.range.first }, { it.kind.ordinal }))
}

private enum class TokenKind { Semver, StoryId, Ease, CoAuthor }

private data class Token(val kind: TokenKind, val match: MatchResult)

private val coAuthorRegex = Regex("Co-authored-by: .* <(?<coAuthors>.*)>", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE))

private fun List<Token>.values(kind: TokenKind, group: String) = asSequence()
    .filter { it.kind == kind }
    .mapNotNull { it.match.groups[group]?.value }

private fun Regex.firstNonEmptyMatch(input: String, from: Int) = findAll(input, from).firstOrNull { it.value.isNotEmpty() }

private fun String.subject() = lineSequence().firstOrNull()?.trim().orEmpty()

private fun Regex.forMessages() = Regex(cleaned(), options + RegexOption.IGNORE_CASE + RegexOption.MULTILINE)

private fun Regex.cleaned(): String {
    val first = pattern.firstOrNull()
    val last = pattern.lastIndexOf("/")
    return if (first == '/') {
        pattern.substring(1, last)
    } else {
        pattern
    }
}

fun List<SemverType>.highestPrioritySemver() = maxOrNull()
