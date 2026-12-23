package com.zegreatrob.tools.fingerprint

import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal fun Project.klibWarnings() = gradle.sharedServices.registerIfAbsent("fingerprintKlibWarnings", KlibWarnings::class.java) {
    it.parameters.root.set(rootDir)
}

internal abstract class KlibWarnings : BuildService<KlibWarnings.Parameters> {
    interface Parameters : BuildServiceParameters {
        val root: DirectoryProperty
    }

    private val findings = ConcurrentHashMap<File, Finding>()
    private var adviceReported = false

    fun inspect(file: File, warnings: FingerprintWarnings, owner: () -> String) {
        if (file.extension != "klib") return
        val inspected = findings.computeIfAbsent(file) { Finding(message(file, owner)) }
        val message = inspected.message ?: return
        // Once per build is enough to inform, but every task that reads the file must fail when warnings are errors.
        if (inspected.reported.compareAndSet(false, true)) {
            report(warnings, message)
        } else if (warnings.escalate) {
            warnings.report(message)
        }
    }

    private fun message(file: File, owner: () -> String): String? {
        val root = parameters.root.get().asFile.invariantSeparatorsPath
        return if (file.containsKotlinSourceUnder(root)) "KLIB checkout path in ${owner()} ${file.name} ($KLIB_STRINGS)." else null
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

    private class Finding(val message: String?) {
        val reported = AtomicBoolean(false)
    }
}
