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

class ApplicationTest {

    @Test
    fun `returns text when Firestore yields value`() = testApplication {
        application {
            module(object : FireStoreRepository {
                override suspend fun fetchTitleText(): String? = "Привет"
            })
        }

        val response = client.get("/firestore/title/text")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("Привет", response.bodyAsText())
        assertEquals(ContentType.Text.Plain.withCharset(Charsets.UTF_8), response.contentType())
    }

    @Test
    fun `returns BadGateway when Firestore missing text`() = testApplication {
        application {
            module(object : FireStoreRepository {
                override suspend fun fetchTitleText(): String? = null
            })
        }

        val response = client.get("/firestore/title/text")

        assertEquals(HttpStatusCode.BadGateway, response.status)
        val body = response.bodyAsText()
        val json = Json.parseToJsonElement(body)
        assertEquals("Поле Text не найдено в ответе Firestore", json.jsonObject["error"]?.toString()?.trim('"'))
        assertEquals(ContentType.Application.Json.withCharset(Charsets.UTF_8), response.contentType())
    }
}

