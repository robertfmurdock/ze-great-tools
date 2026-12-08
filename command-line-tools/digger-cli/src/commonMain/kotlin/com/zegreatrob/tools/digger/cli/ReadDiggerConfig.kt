package com.zegreatrob.tools.digger.cli

import com.github.ajalt.clikt.core.CliktError
import com.zegreatrob.tools.cli.readFromFile
import com.zegreatrob.tools.digger.json.ConventionFileException
import com.zegreatrob.tools.digger.json.DiggerConfig
import com.zegreatrob.tools.digger.json.loadDiggerConfig

fun readDiggerConfig(directory: String): DiggerConfig = try {
    loadDiggerConfig { fileName -> readFromFile("$directory/$fileName") }
} catch (exception: ConventionFileException) {
    throw CliktError(exception.message)
}

fun <T> reportingInvalidPatterns(build: () -> T): T = try {
    build()
} catch (exception: RuntimeException) {
    throw CliktError(exception.message)
}
