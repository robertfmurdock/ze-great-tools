package com.zegreatrob.tools.plugins

import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

fun Project.nativeCliTarget(): KotlinNativeTarget? {
    val requested = providers.gradleProperty("nativeCli").orNull ?: return null
    val kotlin = extensions.getByType(KotlinMultiplatformExtension::class.java)
    return when (requested) {
        "linuxX64" -> kotlin.linuxX64()
        "", "macosArm64" -> kotlin.macosArm64()
        else -> error("Unsupported native CLI target: $requested")
    }
}
