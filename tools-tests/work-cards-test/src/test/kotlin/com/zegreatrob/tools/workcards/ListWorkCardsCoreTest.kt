package com.zegreatrob.tools.workcards

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test

class ListWorkCardsCoreTest {
    @Test
    fun listsActiveCardsInNumericOrderWithTitleAndPath() = setup(object {
        val workspace = createTempDirectory("work-cards").toFile()
        val layout = WorkCardLayout(
            workspace,
            WorkCardLayout.DEFAULT_ACTIVE_DIRECTORY,
            WorkCardLayout.DEFAULT_ARCHIVED_DIRECTORY,
        )
        fun write(path: String, content: String) {
            workspace.resolve(path).apply { parentFile.mkdirs() }.writeText(content)
        }
    }) {
        write("agents.d/work/TOOL-100-last.md", "# Hundred")
        write("agents.d/work/TOOL-10-middle.md", "# Ten")
        write("agents.d/work/TOOL-9-first.md", "# Nine")
        write("agents.d/work/README.md", "# Ignore")
    } exercise {
        layout.listWorkCards(WorkCardListStatus.ACTIVE).toText(WorkCardListStatus.ACTIVE)
    } verifyAnd { report ->
        report.assertIsEqualTo(
            """**Active work cards (3)**
                |
                |- Nine · [`agents.d/work/TOOL-9-first.md`](agents.d/work/TOOL-9-first.md)
                |- Ten · [`agents.d/work/TOOL-10-middle.md`](agents.d/work/TOOL-10-middle.md)
                |- Hundred · [`agents.d/work/TOOL-100-last.md`](agents.d/work/TOOL-100-last.md)
            """.trimMargin(),
        )
    } teardown {
        workspace.deleteRecursively()
    }
}
