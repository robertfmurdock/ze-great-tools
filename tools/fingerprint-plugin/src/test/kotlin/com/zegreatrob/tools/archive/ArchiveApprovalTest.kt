package com.zegreatrob.tools.archive

import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.DeliveryState
import com.zegreatrob.tools.archive.internal.releaseVersions
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.assertEquals

class ArchiveApprovalTest {
    @TempDir lateinit var root: File

    @Test
    fun `a retained release loses approval when delivery changes after planning`() = setup(object {
        val policy = ArchivePublication("libraries", "example")
        val output = root.resolve("build")
        val preview = output.resolve("planned/publication-fingerprints.tsv")
        val record = "publication-versions-v1\t1.0.0\nCentral\texample:lib\tselected\t1.0.0\t1.0.0\n"

        init {
            val pom = root.resolve("lib/build/publications/main/pom-default.xml")
            pom.parentFile.mkdirs()
            pom.writeText("<project><groupId>example</groupId><artifactId>lib</artifactId><version>1.0.0</version></project>")
            preview.parentFile.mkdirs()
            preview.writeText(
                "publication-fingerprints-v1\t1.0.0\tdefault\tcomplete\n" +
                    ":libraries\t:lib\tmain\texample\tlib\t1.0.0\tpom\t\t${pom.length()}\t${pom.digest()}\n",
            )
            val plan = policy.plan("2.0.0", preview, root, evidence(DeliveryState.SUCCESS))
            output.resolve("publication-plan.tsv").writeText(plan.record())
            val versions = policy.assignment(root, "2.0.0").releaseVersions("2.0.0")
            output.resolve("publication-versions.tsv").writeText(versions.record())
        }

        fun evidence(state: DeliveryState) = ArchiveEvidence.published(
            "1.0.0",
            preview.readText(),
            record,
            listOf(ArchiveDelivery("1.0.0", Channel.Central, "example:lib", state)),
        )
    }) exercise {
        runCatching { policy.assignment(root, "2.0.0").verifyRecord(root, "2.0.0", evidence(DeliveryState.FAILED)) }.exceptionOrNull()
    } verify { failure ->
        assertEquals("Release evidence changed since planning", failure?.message)
    }
}
