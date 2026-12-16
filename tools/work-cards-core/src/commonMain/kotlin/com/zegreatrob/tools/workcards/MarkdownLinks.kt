package com.zegreatrob.tools.workcards

private val inlineLink = Regex("""\]\((?:<([^\s>]+)>|([^\s<>)]+))\)""")

internal fun String.linkDestinations() = inlineLink.findAll(this).map { match ->
    val (bracketed, bare) = match.destructured
    bracketed.ifEmpty { bare }
}
