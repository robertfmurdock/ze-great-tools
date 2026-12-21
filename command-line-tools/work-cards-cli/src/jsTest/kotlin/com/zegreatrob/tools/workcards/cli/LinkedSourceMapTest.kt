package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import kotlin.test.Test

@JsModule("node:fs")
@JsNonModule
private external val fs: dynamic

class LinkedSourceMapTest {
    @Test
    fun linkedMapsResolveNextWorkCardToDistinctCliAndCoreFiles() = setup(object {
        val linked = js("process.env.LINKED_JS") as String
        val checkout = js("process.env.TOOLS_CHECKOUT") as String
        val sources = "src/commonMain/kotlin/com/zegreatrob/tools/workcards"
    }) exercise {
        listOf("command-line-tools-work-cards-cli", "tools-work-cards-core").map { module ->
            val map = JSON.parse<dynamic>(fs.readFileSync("$linked/$module.js.map", "utf8") as String)
            val source = (map.sources as Array<String>).single { it.endsWith("/NextWorkCard.kt") }
            fs.realpathSync("$linked/${map.sourceRoot ?: ""}/$source") as String
        }
    } verify { files ->
        files.assertIsEqualTo(
            listOf(
                "$checkout/command-line-tools/work-cards-cli/$sources/cli/NextWorkCard.kt",
                "$checkout/tools/work-cards-core/$sources/NextWorkCard.kt",
            ),
        )
    }
}
