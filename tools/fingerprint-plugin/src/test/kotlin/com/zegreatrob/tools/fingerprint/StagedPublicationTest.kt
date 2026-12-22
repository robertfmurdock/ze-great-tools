package com.zegreatrob.tools.fingerprint

import com.zegreatrob.minassert.assertIsEqualTo
import com.zegreatrob.testmints.setup
import com.zegreatrob.tools.Coordinate
import com.zegreatrob.tools.Role
import com.zegreatrob.tools.verifyStagedPublication
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class StagedPublicationTest {
    @TempDir
    lateinit var repository: File

    @Test
    fun `an advancing client still importing the previous platform fails staging verification`() = setup(object {
        val client = Coordinate("example", "client")
        val versions = mapOf(client to "2", Coordinate("example", "platform") to "2")
    }) {
        val directory = repository.resolve("example/client/2").apply { mkdirs() }
        directory.resolve("client-2.pom").writeText(
            """
            <project>
              <groupId>example</groupId><artifactId>client</artifactId><version>2</version>
              <dependencyManagement><dependencies><dependency>
                <groupId>example</groupId><artifactId>platform</artifactId><version>1</version>
                <type>pom</type><scope>import</scope>
              </dependency></dependencies></dependencyManagement>
            </project>
            """.trimIndent(),
        )
    } exercise {
        runCatching { repository.verifyStagedPublication(client, setOf(Role("pom", "")), versions) }
    } verify { result ->
        result.exceptionOrNull()?.message
            .assertIsEqualTo("example:client references example:platform:1, expected 2")
    }
}
