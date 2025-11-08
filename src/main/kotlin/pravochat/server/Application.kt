package pravochat.server

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val httpClient = HttpClient(CIO)
private val json = Json { ignoreUnknownKeys = true }

@Serializable
private data class FirestoreStringField(val stringValue: String? = null)

@Serializable
private data class FirestoreTitleFields(
    @SerialName("Text") val text: FirestoreStringField? = null
)

@Serializable
private data class FirestoreDocument(
    val name: String? = null,
    val fields: FirestoreTitleFields? = null
)

@Serializable
private data class FirestoreDocumentsResponse(
    val documents: List<FirestoreDocument> = emptyList()
)

fun main() {
    embeddedServer(Netty, port = 8080, module = Application::module).start(wait = true)
}

fun Application.module() {
    routing {
        get("/hello") {
            call.respondText("Hello from Pravochat!", ContentType.Text.Plain)
        }
        get("/firestore/title") {
            val response = httpClient
                .get("https://firestore.googleapis.com/v1/projects/pravochat-397b6/databases/(default)/documents/Title")
                .bodyAsText()
            call.respondText(response, ContentType.Application.Json)
        }
        get("/firestore/title/text") {
            val rawResponse = httpClient
                .get("https://firestore.googleapis.com/v1/projects/pravochat-397b6/databases/(default)/documents/Title")
                .bodyAsText()

            val document = runCatching {
                json.decodeFromString<FirestoreDocumentsResponse>(rawResponse).documents.firstOrNull()
            }.getOrNull()

            val text = document?.fields?.text?.stringValue

            if (text != null) {
                call.respondText(text, ContentType.Text.Plain)
            } else {
                call.respondText(
                    "Поле Text не найдено в ответе Firestore",
                    ContentType.Text.Plain,
                    HttpStatusCode.NotFound
                )
            }
        }
    }
}

