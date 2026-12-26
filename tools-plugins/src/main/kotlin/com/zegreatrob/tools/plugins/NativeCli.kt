package com.zegreatrob.tools.plugins

import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.konan.target.HostManager
import org.jetbrains.kotlin.konan.target.KonanTarget

fun Project.nativeCliTarget(): KotlinNativeTarget? {
    val requested = nativeCliSelection() ?: return null
    val kotlin = extensions.getByType(KotlinMultiplatformExtension::class.java)
    return when (requested) {
        "linuxX64" -> kotlin.linuxX64()
        "", "macosArm64" -> kotlin.macosArm64()
        else -> error("Unsupported native CLI target: $requested")
    }
}

fun Project.nativeCliSelection(): String? = nativeCliSelection(
    providers.gradleProperty("nativeCli").orNull,
    providers.environmentVariable("GITHUB_ACTIONS").orNull == "true",
    (gradle.parent ?: gradle).startParameter.taskNames,
    HostManager.hostOrNull,
)

internal fun nativeCliSelection(
    requested: String?,
    githubActions: Boolean,
    tasks: List<String>,
    host: KonanTarget?,
): String? {
    if (requested != null) return requested
    if (githubActions || tasks.none { it.substringAfterLast(':') in setOf("check", "build") }) return null
    return when (host) {
        KonanTarget.MACOS_ARM64 -> "macosArm64"
        KonanTarget.LINUX_X64 -> "linuxX64"
        else -> null
    }
}
