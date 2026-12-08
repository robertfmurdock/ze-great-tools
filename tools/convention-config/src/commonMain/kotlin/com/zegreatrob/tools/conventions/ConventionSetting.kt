package com.zegreatrob.tools.conventions

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialInfo

/**
 * Documents a convention-file setting on its serializable property, so the parser's descriptor also
 * describes the file schema.
 *
 * @param requiredGroups named groups (`(?<name>...)`) the setting's regex must declare.
 */
@OptIn(ExperimentalSerializationApi::class)
@SerialInfo
@Target(AnnotationTarget.PROPERTY)
annotation class ConventionSetting(val description: String, val requiredGroups: Array<String> = [])
