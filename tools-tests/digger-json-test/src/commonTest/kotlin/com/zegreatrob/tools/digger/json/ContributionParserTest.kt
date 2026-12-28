@file:OptIn(ExperimentalUuidApi::class)

package com.zegreatrob.tools.digger.json

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.digger.model.Contribution
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlin.random.Random
import kotlin.test.Test
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class ContributionParserTest {
    @Test
    fun canRoundTripSuccessfully() = setup(object {
        val contribution = stubContribution()
    }) exercise {
        ContributionParser.parseContribution(contribution.toJsonString())
    } verify { result ->
        result.assertIsEqualTo(contribution)
    }

    @Test
    fun readingAnOldSummaryDoesNotInventAReleaseOrCommitList() = setup(object {
        val legacy = """{"lastCommit":"end","firstCommit":"start","authors":[],"commitCount":3}"""
    }) exercise {
        ContributionParser.parseContribution(legacy)
    } verify { summary ->
        val contribution = checkNotNull(summary)
        contribution.commitCount.assertIsEqualTo(3)
        contribution.previousTagName.assertIsEqualTo(null)
        contribution.previousTagCommit.assertIsEqualTo(null)
        contribution.commitIds.assertIsEqualTo(null)
        Json.parseToJsonElement(contribution.toJsonString()).assertIsEqualTo(Json.parseToJsonElement(legacy))
    }

    @Test
    fun willIgnoreExtraAttributes() = setup(object {
        val contribution = stubContribution()
        val jsonString = contribution.toJsonString()
        val jsonElement = Json.parseToJsonElement(jsonString)
        val augmentedJsonElement = buildJsonObject {
            jsonElement.jsonObject.forEach {
                put(it.key, it.value)
            }
            put("extraExtra", "readAllAboutIt")
        }
    }) exercise {
        ContributionParser.parseContribution(augmentedJsonElement.toString())
    } verify { result ->
        result.assertIsEqualTo(contribution)
    }

    @Test
    fun willTolerateMissingAttributes() = setup(object {
        val contribution = stubContribution()
        val jsonString = contribution.toJsonString()
        val jsonElement = Json.parseToJsonElement(jsonString)
        val notMandatoryAttributes = listOf(
            "dateTime",
            "firstCommitDateTime",
            "ease",
            "storyId",
            "storyIds",
            "semver",
            "label",
        )
        val augmentedJsonElement = buildJsonObject {
            jsonElement.jsonObject.forEach {
                if (it.key !in notMandatoryAttributes) {
                    put(it.key, it.value)
                }
            }
        }
    }) exercise {
        ContributionParser.parseContribution(augmentedJsonElement.toString())
    } verify { result ->
        result.assertIsEqualTo(
            contribution.copy(
                dateTime = null,
                firstCommitDateTime = null,
                ease = null,
                storyIds = emptyList(),
                semver = null,
                label = null,
            ),
        )
    }

    @Test
    fun storyIdsAreWrittenAsAnArrayBesideTheJoinedStoryId() = setup(object {
        val contribution = stubContribution().copy(storyIds = listOf("TOOL-10", "TOOL-9"))
    }) exercise {
        Json.parseToJsonElement(contribution.toJsonString()).jsonObject
    } verify { result ->
        result["storyId"]
            ?.jsonPrimitive
            ?.content
            .assertIsEqualTo("TOOL-10, TOOL-9")
        result["storyIds"]
            ?.jsonArray
            ?.map { it.jsonPrimitive.content }
            .assertIsEqualTo(listOf("TOOL-10", "TOOL-9"))
    }

    @Test
    fun outputWithoutStoryIdsReadsThemFromTheJoinedStoryId() = setup(object {
        val contribution = stubContribution().copy(storyIds = listOf("TOOL-10", "TOOL-9"))
        val olderOutput = buildJsonObject {
            Json.parseToJsonElement(contribution.toJsonString()).jsonObject
                .filterKeys { it != "storyIds" }
                .forEach { put(it.key, it.value) }
        }
    }) exercise {
        ContributionParser.parseContribution(olderOutput.toString())
    } verify { result ->
        result?.storyIds.assertIsEqualTo(listOf("TOOL-10", "TOOL-9"))
    }

    @Test
    fun canRoundTripListSuccessfully() = setup(object {
        val older = stubContribution()
        val newer = stubContribution().copy(
            previousTagName = older.tagName,
            previousTagCommit = older.lastCommit,
            commitCount = 3,
            firstCommit = "first",
            lastCommit = "last",
            commitIds = listOf("last", "middle", "first"),
        )
        val contributions = listOf(newer, older)
    }) exercise {
        ContributionParser.parseContributions(contributions.toJsonString())
    } verify { result ->
        result.assertIsEqualTo(contributions)
    }

    private fun stubContribution() = Contribution(
        lastCommit = "${Uuid.random()}",
        firstCommit = "${Uuid.random()}",
        authors = listOf("${Uuid.random()}"),
        dateTime =
        randomInstant(),
        firstCommitDateTime =
        randomInstant(),
        ease = Random.nextInt(),
        storyIds = listOf("${Uuid.random()}", "${Uuid.random()}"),
        semver = "${Uuid.random()}",
        label = "${Uuid.random()}",
        tagDateTime = randomInstant(),
        tagName = "${Uuid.random()}",
        commitCount = Random.nextInt(10),
    )

    private fun randomInstant() = Instant.fromEpochMilliseconds(
        epochMilliseconds =
        Random.nextLong(
            from = Instant.DISTANT_PAST.toEpochMilliseconds(),
            until = Instant.DISTANT_FUTURE.toEpochMilliseconds(),
        ),
    )
}
