package com.zegreatrob.tools.archive

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.DeliveryState
import org.junit.jupiter.api.Test

class GitHubStatusesTest {
    @Test
    fun `only a deferral belonging to the verified archive format distinguishes an unattempted submission`() = setup(object {
        val pages = """
            [[
              {"context":"distribution/1.0.1/Portal/a","state":"pending","description":"Awaiting first submission"},
              {"context":"distribution/1.0.1/Portal/b","state":"pending","description":"Deferred by Tools quota pause"},
              {"context":"distribution/1.0.1/Portal/c","state":"pending","description":"Awaiting first submission again"}
            ]]
        """.trimIndent()
    }) exercise {
        githubStatuses("1.0.1", pages) to selectiveStatuses("1.0.1", pages)
    } verify { (centralArchive, selectiveArchive) ->
        val plugins = listOf("a", "b", "c")
        plugins.map { centralArchive.getValue(Channel.Portal)[it] }
            .assertIsEqualTo(listOf(DeliveryState.PENDING, DeliveryState.DEFERRED, DeliveryState.PENDING))
        plugins.map { selectiveArchive["Portal/$it"] }
            .assertIsEqualTo(listOf(DeliveryState.DEFERRED, DeliveryState.PENDING, DeliveryState.PENDING))
    }

    @Test
    fun `a newer attempt consumes only its own clearance across status pages at a shared commit`() = setup(object {
        val pages = """
            [
              [
                {"context":"distribution/1.0.10/Portal/example.first","state":"success"},
                {"context":"distribution/1.0.1/Portal/example.first","state":"pending"},
                {"context":"distribution/1.0.1/Portal","state":"success"}
              ],[
                {"context":"distribution/1.0.1/Portal/example.first","state":"pending","description":"Tools Portal retry cleared"},
                {"context":"distribution/1.0.1/Portal/example.second","state":"pending","description":"Tools Portal retry cleared"},
                {"context":"distribution/1.0.1/Central","state":"pending","description":"Deferred by Tools quota pause"},
                {"context":"distribution/1.0.1/Central/example:lib","state":"failure"}
              ]
            ]
        """.trimIndent()
    }) exercise {
        githubStatuses("1.0.1", pages)
    } verify { history ->
        val portal = history.getValue(Channel.Portal)
        portal["example.first"].assertIsEqualTo(DeliveryState.PENDING)
        portal["example.second"].assertIsEqualTo(DeliveryState.CLEARED)
        portal["example.third"].assertIsEqualTo(DeliveryState.SUCCESS)
        val central = history.getValue(Channel.Central)
        central["example:lib"].assertIsEqualTo(DeliveryState.FAILED)
        central["example:other"].assertIsEqualTo(DeliveryState.DEFERRED)
    }

    @Test
    fun `incomplete status reads cannot authorize reuse`() = setup(object {
        val missingPages = "[]"
        val missingState = """
            [[{"context":"distribution/1.0.1/Portal","state":"success"}],
             [{"context":"distribution/1.0.1/Portal/example.first"}]]
        """.trimIndent()
    }) exercise {
        listOf(missingPages, missingState).map {
            runCatching { githubStatuses("1.0.1", it) }.exceptionOrNull()?.message
        }
    } verify { failures ->
        failures.assertIsEqualTo(
            listOf("Incomplete GitHub status response for 1.0.1", "Invalid GitHub status for distribution/1.0.1/Portal/example.first"),
        )
    }
}
