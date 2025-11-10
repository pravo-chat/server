package pravochat.server

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.withCharset
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.text.Charsets
import pravochat.server.repositories.FireStoreRepository
import pravochat.server.repositories.ModelRepository
import pravochat.server.repositories.PromptRepository

class ApplicationTest {

    @Test
    fun `returns text when Firestore yields value`() = testApplication {
        application {
            module(
                repo = object : FireStoreRepository {
                    override suspend fun getValue(): String? = "Привет"
                    override fun close() = Unit
                },
                modelRepo = FakeModelRepository("gpt-test"),
                promptRepo = FakePromptRepository(null),
                openAiFactory = { _, _ -> FakeOpenAiService }
            )
        }

        val response = client.get("/text")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("Привет", response.bodyAsText())
        assertEquals(ContentType.Text.Plain.withCharset(Charsets.UTF_8), response.contentType())
    }

    @Test
    fun `returns BadGateway when Firestore missing text`() = testApplication {
        application {
            module(
                repo = object : FireStoreRepository {
                    override suspend fun getValue(): String? = null
                    override fun close() = Unit
                },
                modelRepo = FakeModelRepository("gpt-test"),
                promptRepo = FakePromptRepository(null),
                openAiFactory = { _, _ -> FakeOpenAiService }
            )
        }

        val response = client.get("/text")

        assertEquals(HttpStatusCode.BadGateway, response.status)
        val body = response.bodyAsText()
        val json = Json.parseToJsonElement(body)
        assertEquals("Поле Text не найдено в ответе Firestore", json.jsonObject["error"]?.toString()?.trim('"'))
        assertEquals(ContentType.Application.Json.withCharset(Charsets.UTF_8), response.contentType())
    }

    @Test
    fun `openai chat returns reply`() = testApplication {
        application {
            module(
                repo = object : FireStoreRepository {
                    override suspend fun getValue(): String? = "Привет"
                    override fun close() = Unit
                },
                modelRepo = FakeModelRepository("gpt-test"),
                promptRepo = FakePromptRepository("You are an assistant"),
                openAiFactory = { _, _ ->
                    object : OpenAiService {
                        override suspend fun chat(id: String, text: String): Result<List<MessageResponse>> =
                            Result.success(listOf(
                                MessageResponse(isUser = true, text = text),
                                MessageResponse(isUser = false, text = "Echo[$id]: $text")
                            ))
                    }
                }
            )
        }

        val response = client.get("/openai/chat?id=abc123&text=Hi")

        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        val json = Json.parseToJsonElement(body)
        // Verify we got an array with messages
        assert(json.toString().contains("\"isUser\":true"))
        assert(json.toString().contains("\"isUser\":false"))
        assert(json.toString().contains("Echo[abc123]: Hi"))
    }

    private object FakeOpenAiService : OpenAiService {
        override suspend fun chat(id: String, text: String): Result<List<MessageResponse>> =
            Result.failure(IllegalStateException("not used"))
    }

    private class FakeModelRepository(private val model: String?) : ModelRepository {
        override suspend fun getValue(): String? = model
        override fun close() = Unit
    }

    private class FakePromptRepository(private val prompt: String?) : PromptRepository {
        override suspend fun getValue(): String? = prompt
        override fun close() = Unit
    }
}

