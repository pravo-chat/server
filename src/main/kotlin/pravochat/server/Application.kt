package pravochat.server

import com.google.cloud.firestore.FirestoreOptions
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.withCharset
import io.ktor.serialization.kotlinx.json.json
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.response.respond
import io.ktor.server.response.respondOutputStream
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlin.text.Charsets
import kotlinx.serialization.json.Json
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
    embeddedServer(Netty, port = 8081) {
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

    install(CORS) {
        // Разрешить любые домены (для продакшена укажите конкретные домены)
        anyHost()
        
        // Разрешить основные HTTP методы
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Options)
        allowMethod(HttpMethod.Patch)
        
        // Разрешить заголовки
        allowHeader(HttpHeaders.ContentType)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.AccessControlAllowOrigin)
        
        // Разрешить credentials (cookies, authorization headers)
        allowCredentials = true
        
        // Максимальное время жизни preflight запроса (в секундах)
        maxAgeInSeconds = 86400 // 24 часа
    }

    val openAi = openAiFactory(modelRepo, promptRepo)
    val streamingOpenAI = createOpenAIFromEnvironment()

    routing {
        get("/text") {
            val text = repo.getValue()

            text?.let {
                call.respondText(it, ContentType.Text.Plain)
            } ?: call.respondText(
                status = HttpStatusCode.BadGateway,
                text = """{"error":"Поле Text не найдено в ответе Firestore"}""",
                contentType = ContentType.Application.Json.withCharset(Charsets.UTF_8)
            )
        }

        get("/openai/chat") {
            val id = call.request.queryParameters["id"]
            val text = call.request.queryParameters["text"]

            if (id.isNullOrBlank()) {
                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = """{"error":"Query parameter 'id' is required"}"""
                )
                return@get
            }

            if (text.isNullOrBlank()) {
                call.respond(
                    status = HttpStatusCode.BadRequest,
                    message = """{"error":"Query parameter 'text' is required"}"""
                )
                return@get
            }

            openAi.chat(id, text)
                .onSuccess { messages ->
                    call.respond(messages)
                }
                .onFailure { error ->
                    call.respond(
                        status = HttpStatusCode.ServiceUnavailable,
                        message = mapOf("error" to (error.message ?: "OpenAI request failed"))
                    )
                }
        }

        // Стримовый эндпоинт: /openai/chat/stream
        // Регистрируем его только если OpenAI клиент доступен.
        streamingOpenAI?.let { client ->
            chatStreamingRoutes(
                openAI = client,
                modelRepository = modelRepo,
                promptRepository = promptRepo
            )
        }
    }
}

private fun defaultOpenAiFactory(
    modelRepository: ModelRepository,
    promptRepository: PromptRepository
): OpenAiService = OpenAiServiceFactory.fromEnvironment(modelRepository, promptRepository)
