package pravochat.server

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class RepoFireStore(
    private val client: HttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val documentsUrl: String =
        "https://firestore.googleapis.com/v1/projects/pravochat-397b6/databases/(default)/documents/Title"
) {

    @Serializable
    private data class FirestoreStringField(val stringValue: String? = null)

    @Serializable
    private data class FirestoreTitleFields(
        @SerialName("Text") val text: FirestoreStringField? = null
    )

    @Serializable
    private data class FirestoreDocument(
        val fields: FirestoreTitleFields? = null
    )

    @Serializable
    private data class FirestoreDocumentsResponse(
        val documents: List<FirestoreDocument> = emptyList()
    )

    suspend fun fetchTitleText(): String? {
        val rawResponse = client.get(documentsUrl).bodyAsText()
        val document = runCatching {
            json.decodeFromString<FirestoreDocumentsResponse>(rawResponse).documents.firstOrNull()
        }.getOrNull()

        return document?.fields?.text?.stringValue
    }
}

