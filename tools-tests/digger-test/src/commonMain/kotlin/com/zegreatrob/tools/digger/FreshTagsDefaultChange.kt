package com.zegreatrob.tools.digger

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.tools.cli.writeToFile
import com.zegreatrob.tools.digger.core.DiggerCore

internal fun String.freshTagsDefaultChangeWarnings() = lines().count { DiggerCore.FRESH_TAGS_DEFAULT_CHANGE in it }

/** Each explicit choice, from the settings file and from the adapter, must silence the default change warning. */
internal fun SetupWithOverrides.outputsWithExplicitFreshTags(projectDir: String, setupWithDefaults: () -> Unit, run: () -> String): List<String> {
    """{"requireFreshTags":false}""".writeToFile("$projectDir/.digger")
    setupWithDefaults()
    val fromFile = run()
    "{}".writeToFile("$projectDir/.digger")
    setupWithOverrides(requireFreshTags = false)
    return listOf(fromFile, run())
}

internal fun List<String>.assertNoFreshTagsDefaultChangeWarnings() = map { it.freshTagsDefaultChangeWarnings() }
    .assertIsEqualTo(List(size) { 0 }, joinToString("\n---\n"))
