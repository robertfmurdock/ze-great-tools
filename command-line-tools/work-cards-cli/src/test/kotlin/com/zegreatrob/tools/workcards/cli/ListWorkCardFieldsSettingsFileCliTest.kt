package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import java.io.File

class ListWorkCardFieldsSettingsFileCliTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: File

    override fun configure(fields: List<Field>) {
        workspace.writeSettingsFile("fields" to fields.joinToString(", ", "[", "]") { it.toJson() })
    }

    override fun list(): String = runPackagedCli(workspace, "list").stdout.trimEnd()
}
