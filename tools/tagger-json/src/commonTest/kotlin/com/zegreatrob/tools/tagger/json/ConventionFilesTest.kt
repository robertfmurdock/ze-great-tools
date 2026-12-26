package com.zegreatrob.tools.tagger.json

import kotlin.test.Test
import kotlin.test.assertEquals

class ConventionFilesTest {
    @Test
    fun explicitFalseOverridesSharedTagConflictFailure() {
        val files = mapOf(".zgt" to """{"failOnTagConflict":true}""")

        val shared = loadConventionConfig(files::get)
        val overridden = decodeTaggerFile("""{"failOnTagConflict":false}""").orElse(shared)

        assertEquals(true, shared.failOnTagConflict)
        assertEquals(false, overridden.failOnTagConflict)
    }

    @Test
    fun diggerFileOverridesSharedMinorRegex() {
        val files = mapOf(
            ".digger" to """{"minorRegex":"feat:"}""",
            ".zgt" to """{"minorRegex":"bug:"}""",
        )

        val config = loadConventionConfig(files::get)

        assertEquals("feat:", config.minorRegex)
    }

    @Test
    fun zegreattoolsIsASharedFile() = assertSharedFileAlias(".zegreattools")

    @Test
    fun zgtIsASharedFile() = assertSharedFileAlias(".zgt")

    private fun assertSharedFileAlias(fileName: String) {
        val files = mapOf(fileName to """{"minorRegex":"feat:"}""")

        val config = loadConventionConfig(files::get)

        assertEquals("feat:", config.minorRegex)
    }
}
