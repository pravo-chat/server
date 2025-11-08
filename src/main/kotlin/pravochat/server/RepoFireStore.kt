package pravochat.server

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

interface FireStoreRepository {
    suspend fun fetchTitleText(): String?
}

class RepoFireStore(
    private val client: HttpClient,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : FireStoreRepository {

    companion object {
        private const val DOCUMENTS_URL =
            "https://firestore.googleapis.com/v1/projects/pravochat-397b6/databases/(default)/documents/Title"
    }

    @Serializable
    private data class FirestoreStringField(val stringValue: String)

    @Serializable
    private data class FirestoreTitleFields(
        @SerialName("Text") val text: FirestoreStringField
    )

    @Serializable
    private data class FirestoreDocument(
        val fields: FirestoreTitleFields
    )

    @Serializable
    private data class FirestoreDocumentsResponse(
        val documents: List<FirestoreDocument>
    )

    override suspend fun fetchTitleText(): String? {
        val rawResponse = client.get(DOCUMENTS_URL).bodyAsText()
        val document = runCatching {
            json.decodeFromString<FirestoreDocumentsResponse>(rawResponse).documents.firstOrNull()
        }.getOrNull()

        return document?.fields?.text?.stringValue
    }
}

