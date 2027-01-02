package com.zegreatrob.tools

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import org.junit.jupiter.api.Test

class PublicationPlanTest {
    @Test
    fun `a compiled Fingerprint caller recovers only the deferred dependent plugin`() = setup(object {
        val references = mapOf("consumer" to setOf("producer"), "unrelated" to emptySet())
    }) exercise {
        compatibility.remainingPlugins("producer", references, accepted = "producer")
    } verify { due ->
        due.assertIsEqualTo(setOf("consumer"))
    }

    @Test
    fun `a processor change advances the platform and plugin across builds but retains the other platform input`() = setup(object {
        val plugin = Coordinate("example", "plugin")
        val platform = Coordinate("example", "platform")
        val processor = Coordinate("example", "processor")
        val library = Coordinate("example", "library")
        val implementation = PublicationOwner(":plugins", ":feature", "pluginMaven")
        val bom = PublicationOwner(":libraries", ":platform", "bom")
        val tool = PublicationOwner(":libraries", ":processor", "jvm")
        val api = PublicationOwner(":libraries", ":library", "jvm")
        val previous = mapOf(plugin to "2", platform to "2", processor to "2", library to "1")
        val candidates = mapOf(
            plugin to Candidate(implementation, setOf(platform)),
            platform to Candidate(bom, setOf(processor, library)),
            processor to Candidate(tool, changedFiles = setOf(Role("jar", ""))),
            library to Candidate(api),
        )
    }) exercise {
        planPublications(candidates, previous, "3")
    } verify { plan ->
        plan.assertIsEqualTo(
            mapOf(
                plugin to Assignment(implementation, "3", PublicationAction.ADVANCE, "references example:platform"),
                platform to Assignment(bom, "3", PublicationAction.ADVANCE, "references example:processor"),
                processor to Assignment(tool, "3", PublicationAction.ADVANCE, "files jar"),
                library to Assignment(api, "1", PublicationAction.RETAIN, "unchanged"),
            ),
        )
    }
}
