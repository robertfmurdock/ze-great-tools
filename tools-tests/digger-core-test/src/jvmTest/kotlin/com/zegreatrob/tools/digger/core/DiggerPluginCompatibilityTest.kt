package com.zegreatrob.tools.digger.core

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.adapter.git.GitAdapter
import kotlin.test.Test

/** Applying a newer Tagger alongside an older Digger can upgrade digger-core alone. */
class DiggerPluginCompatibilityTest {
    @Test
    fun previousPluginCanConstructTheReportReader() = setup(object {
        val git = GitAdapter(".")
        val warn: (String) -> Unit = {}
    }) exercise {
        DiggerCore::class.java.getConstructor(
            String::class.java,
            GitAdapter::class.java,
            MessageDigger::class.java,
            Function1::class.java,
            Regex::class.java,
            Boolean::class.javaPrimitiveType,
            Boolean::class.javaObjectType,
            String::class.java,
        ).newInstance("sample", git, MessageDigger(), warn, Regex(".*"), false, false, null)
    } verify { reader ->
        reader.javaClass.assertIsEqualTo(DiggerCore::class.java)
    }
}
