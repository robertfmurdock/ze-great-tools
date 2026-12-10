package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import java.io.File

class ListWorkCardFieldsFunctionalTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: File

    override fun configure(fields: List<Field>) {
        writeCard("settings.gradle.kts", "")
        writeCard("build.gradle.kts", fieldsBuildScript(fields))
    }

    override fun list(): String = workCardsRunner(workspace, "listWorkCards", "-q").build().output.trimEnd()

    private fun fieldsBuildScript(fields: List<Field>) = (
        listOf("plugins { id(\"com.zegreatrob.tools.work-cards\") }", "workCards {") +
            fields.map { field ->
                "    field(\"${field.name}\") { " +
                    "section.set(${field.section.kotlinString()}); " +
                    "pattern.set(${field.pattern.kotlinString()}); " +
                    "missing.set(${field.missing.kotlinString()}) }"
            } +
            listOf("}")
        ).joinToString("\n")

    private fun String.kotlinString() = "\"" + replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
}
