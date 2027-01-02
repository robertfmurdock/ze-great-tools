package com.zegreatrob.tools.plugins

import com.zegreatrob.tools.archive.applyVerifiedArchivePublication
import com.zegreatrob.tools.archive.archiveAssignment
import com.zegreatrob.tools.archive.internal.releaseVersions
import org.gradle.api.Project
import java.io.File

class PlannedPublication internal constructor(
    private val assignment: PublicationAssignment,
    private val candidate: String,
    val checking: Boolean,
) {
    private val versions = assignment.releaseVersions(candidate)
    internal val plugins = versions.selectedPlugins()
    val selectsDashboard = versions.dashboardVersion() == candidate
    val hasAdditions = versions.hasCentral()

    fun assign(tools: Project) = tools.applyVerifiedArchivePublication(assignment)
}

fun Project.plannedPublication(root: File): PlannedPublication? {
    val tasks = setOf("checkRelease", "release", "releaseAndDistribute", "generatePublicationVersions")
    val assignment = archiveAssignment(archive, root, tasks) ?: return null
    val requested = (gradle.parent ?: gradle).startParameter.taskNames.single().removePrefix(":")
    return PlannedPublication(assignment, version.toString(), checking = requested == "checkRelease")
}
