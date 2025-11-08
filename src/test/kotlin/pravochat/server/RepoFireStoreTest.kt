package pravochat.server

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RepoFireStoreTest {

    @Test
    fun `fetchTitleText returns string when document present`() = runTest {
        val client = mockHttpClient(
            """
            {
              "documents": [
                {
                  "fields": {
                    "Text": {
                      "stringValue": "Право чат"
                    }
                  }
                }
              ]
            }
            """.trimIndent()
        )

        val repo = RepoFireStore(client)

        val result = repo.fetchTitleText()

        assertEquals("Право чат", result)
    }

    @Test
    fun `fetchTitleText returns null when documents empty`() = runTest {
        val client = mockHttpClient(
            """
            {
              "documents": []
            }
            """.trimIndent()
        )

        val repo = RepoFireStore(client)

        val result = repo.fetchTitleText()

        assertNull(result)
    }

    private fun mockHttpClient(responseBody: String): HttpClient =
        HttpClient(MockEngine) {
            engine {
                addHandler {
                    respond(
                        content = responseBody,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    )
                }
            }
        }
}

