package com.zegreatrob.tools.fingerprint

import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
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
    private var adviceReported = false

    fun inspect(file: File, warnings: FingerprintWarnings, owner: () -> String) {
        if (file.extension != "klib" || !inspected.add(file)) return
        val root = parameters.root.get().asFile.invariantSeparatorsPath
        if (file.containsKotlinSourceUnder(root)) {
            report(warnings, "KLIB checkout path in ${owner()} ${file.name} ($KLIB_STRINGS).")
        }
    }

    @Synchronized
    private fun report(warnings: FingerprintWarnings, finding: String) {
        val advice = if (adviceReported) {
            ""
        } else {
            " Moving the checkout may change the bytes. " +
                "Investigate -Xklib-relative-path-base and check source-map resolution if adopted."
        }
        adviceReported = true
        warnings.report(finding + advice)
    }
}
