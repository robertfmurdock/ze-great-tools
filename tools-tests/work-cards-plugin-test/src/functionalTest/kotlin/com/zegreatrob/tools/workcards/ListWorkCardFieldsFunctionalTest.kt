package com.zegreatrob.tools.workcards

import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Field
import com.zegreatrob.tools.workcards.ListWorkCardFieldsTestSpec.Listing

class ListWorkCardFieldsFunctionalTest : ListWorkCardFieldsTestSpec {
    override lateinit var workspace: TestWorkspace

    override fun configure(fields: List<Field>) {
        writeCard("settings.gradle.kts", "")
        writeCard("build.gradle.kts", fieldsBuildScript(fields))
    }

    override fun sortedListing(status: String, sort: String, direction: String?): Listing = workCardsRunner(
        workspace,
        "listWorkCards",
        "--warn",
        "--card-status=$status",
        "--sort=$sort",
        *listOfNotNull(direction?.let { "--direction=$it" }).toTypedArray(),
    ).build().output.listing()

    override fun orderedListing(status: String, completion: String, direction: String?): Listing = workCardsRunner(
        workspace,
        "listWorkCards",
        "--warn",
        "--card-status=$status",
        "--completion=$completion",
        *listOfNotNull(direction?.let { "--direction=$it" }).toTypedArray(),
    ).build().output.listing()

    private fun String.listing(): Listing {
        val (warnings, report) = trimEnd().lines().partition { it.startsWith("WARNING: ") }
        return Listing(report.joinToString("\n"), warnings.map { it.removePrefix("WARNING: ") })
    }

    override fun list(): String = workCardsRunner(workspace, "listWorkCards", "-q").build().output.trimEnd()

    override fun listFiltered(field: String, value: String, operator: String?): String = filtered(field, value, operator).build().output.trimEnd()

    override fun filterFailure(field: String, value: String, operator: String?): String = filtered(field, value, operator).buildAndFail().output

    private fun filtered(field: String, value: String, operator: String?) = workCardsRunner(
        workspace,
        "listWorkCards",
        "-q",
        "--filter-field=$field",
        "--filter-value=$value",
        *listOfNotNull(operator?.let { "--filter-operator=$it" }).toTypedArray(),
    )

    private fun fieldsBuildScript(fields: List<Field>) = (
        listOf("plugins { id(\"com.zegreatrob.tools.work-cards\") }", "workCards {") +
            fields.map { field ->
                "    field(\"${field.name}\") { " +
                    listOfNotNull(
                        field.section?.let { "section.set(${it.kotlinString()})" },
                        field.pattern?.let { "pattern.set(${it.kotlinString()})" },
                        field.frontmatterKey?.let { "frontmatterKey.set(${it.kotlinString()})" },
                        field.missing?.let { "missing.set(${it.kotlinString()})" },
                    ).joinToString("; ") + " }"
            } +
            listOf("}")
        ).joinToString("\n")

    private fun String.kotlinString() = "\"" + replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
}
