package pravochat.server

import com.google.cloud.firestore.FirestoreOptions
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.withCharset
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.request.receive
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlin.text.Charsets
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import pravochat.server.repositories.FireStoreRepository
import pravochat.server.repositories.ModelRepository
import pravochat.server.repositories.PromptRepository
import pravochat.server.repositories.RepoFireStore
import pravochat.server.repositories.RepoModel
import pravochat.server.repositories.RepoPrompt
import pravochat.server.stores.FirestoreModelSource
import pravochat.server.stores.FirestorePromptSource
import pravochat.server.stores.FirestoreTitleSource

private val firestore by lazy { FirestoreOptions.getDefaultInstance().service }
private val defaultTitleRepository: FireStoreRepository by lazy {
    RepoFireStore(FirestoreTitleSource(firestore))
}
private val defaultModelRepository: ModelRepository by lazy {
    RepoModel(FirestoreModelSource(firestore))
}
private val defaultPromptRepository: PromptRepository by lazy {
    RepoPrompt(FirestorePromptSource(firestore))
}

fun main() {
    embeddedServer(Netty, port = 8080) {
        module()
    }.start(wait = true)
}

fun Application.module(
    repo: FireStoreRepository = defaultTitleRepository,
    modelRepo: ModelRepository = defaultModelRepository,
    promptRepo: PromptRepository = defaultPromptRepository,
    openAiFactory: (ModelRepository, PromptRepository) -> OpenAiService = ::defaultOpenAiFactory
) {
    install(ContentNegotiation) {
        json(Json {
            ignoreUnknownKeys = true
        })
    }

    val openAi = openAiFactory(modelRepo, promptRepo)

    routing {
        get("/firestore/title/text") {
            val text = repo.getValue()

            text?.let {
                call.respondText(it, ContentType.Text.Plain)
            } ?: call.respondText(
                status = HttpStatusCode.BadGateway,
                text = """{"error":"Поле Text не найдено в ответе Firestore"}""",
                contentType = ContentType.Application.Json.withCharset(Charsets.UTF_8)
            )
        }

        post("/openai/chat") {
            val request = call.receive<ChatRequest>()

            openAi.chat(request.prompt)
                .onSuccess { reply ->
                    call.respond(ChatResponse(reply))
                }
                .onFailure { error ->
                    call.respond(
                        status = HttpStatusCode.ServiceUnavailable,
                        message = ChatErrorResponse(error.message ?: "OpenAI request failed")
                    )
                }
        }
    }
}

@Serializable
data class ChatRequest(val prompt: String)

@Serializable
data class ChatResponse(val reply: String)

@Serializable
data class ChatErrorResponse(val error: String)

private fun defaultOpenAiFactory(
    modelRepository: ModelRepository,
    promptRepository: PromptRepository
): OpenAiService = OpenAiServiceFactory.fromEnvironment(modelRepository, promptRepository)
