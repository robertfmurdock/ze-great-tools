package com.zegreatrob.tools.fingerprint

import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.logging.Logging
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import java.io.File
import java.util.concurrent.ConcurrentHashMap

internal fun Project.klibWarnings() = gradle.sharedServices.registerIfAbsent("fingerprintKlibWarnings", KlibWarnings::class.java) {
    it.parameters.root.set(rootDir)
}

internal abstract class KlibWarnings : BuildService<KlibWarnings.Parameters> {
    interface Parameters : BuildServiceParameters {
        val root: DirectoryProperty
    }

    private val inspected = ConcurrentHashMap.newKeySet<File>()

    fun inspect(file: File, owner: () -> String) {
        if (file.extension != "klib" || !inspected.add(file)) return
        val root = parameters.root.get().asFile.invariantSeparatorsPath
        if (file.containsKotlinSourceUnder(root)) {
            Logging.getLogger(KlibWarnings::class.java).warn(
                "KLIB checkout path in ${owner()} ${file.name} ($KLIB_STRINGS). Moving the checkout may change the bytes. " +
                    "Investigate -Xklib-relative-path-base and check source-map resolution if adopted.",
            )
        }
    }
}
