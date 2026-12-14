package com.zegreatrob.tools.workcards.cli

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import com.zegreatrob.tools.workcards.TestWorkspace

class ListWorkCardFieldsSettingsFileCliTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun configure(fields: List<Field>) {
        workspace.writeSettingsFile("fields" to fields.joinToString(", ", "[", "]") { it.toJson() })
    }

    override fun list(): String = runPackagedCli(workspace, "list").stdout.trimEnd()

    override fun listFiltered(field: String, value: String): String = runPackagedCli(workspace, "list", "--filter-field", field, "--filter-value", value).stdout.trimEnd()

    override fun filterFailure(field: String, value: String): String = runPackagedCli(workspace, "list", "--filter-field", field, "--filter-value", value).let {
        if (it.exitCode == 0) "" else it.stderr
    }
}
