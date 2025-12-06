package pravochat.server

import com.aallam.openai.api.chat.ChatCompletionChunk
import com.aallam.openai.api.chat.chatCompletionRequest
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.withCharset
import io.ktor.server.application.call
import io.ktor.server.response.respond
import io.ktor.server.response.respondTextWriter
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import java.nio.charset.Charset
import kotlinx.coroutines.flow.collect
import pravochat.server.messagesholder.IdMessagesHolder
import pravochat.server.messagesholder.IdMessagesHolderImpl
import pravochat.server.repositories.ModelRepository
import pravochat.server.repositories.PromptRepository

/**
 * Streaming chat endpoint for OpenAI.
 *
 * Поведение максимально приближено к обычному `/openai/chat`:
 * - используется актуальная модель из `ModelRepository`,
 * - используется тот же промпт и история сообщений через `IdMessagesHolder`,
 * - в ответ стримятся только текстовые чанки ассистента.
 *
 * Ответ: обычный `text/plain; charset=utf-8` без JSON/SSE-обёртки.
 */
fun Route.chatStreamingRoutes(
    openAI: OpenAI,
    modelRepository: ModelRepository,
    promptRepository: PromptRepository
) {
    // Разделяем тот же подход с историей диалога и промптом, что и обычный чат
    val messagesHolder: IdMessagesHolder = IdMessagesHolderImpl(promptRepository)

    // Новый стримовый эндпоинт
    get("/openai/chat/stream") {
        val sessionId = call.request.queryParameters["id"]
        val text = call.request.queryParameters["text"]

        if (sessionId.isNullOrBlank() || text.isNullOrBlank()) {
            call.respond(
                HttpStatusCode.BadRequest,
                "Missing 'id' or 'text' parameter"
            )
            return@get
        }

        val model = modelRepository.getValue()
            ?.takeIf { it.isNotBlank() }
            ?: run {
                call.respond(
                    HttpStatusCode.ServiceUnavailable,
                    "OpenAI model is not configured"
                )
                return@get
            }

        // Важно: plain text, без JSON, без SSE‑обёртки
        call.respondTextWriter(
            contentType = ContentType.Text.Plain.withCharset(Charset.forName("UTF-8"))
        ) {
            try {
                // История + новое пользовательское сообщение с учётом промпта
                val messages = messagesHolder.getMessagesFor(sessionId, text)

                val request = chatCompletionRequest {
                    this.model = ModelId(model)
                    this.messages = messages
                    // Streaming включается использованием chatCompletions(request)
                }

                val fullResponse = StringBuilder()
                val flow = openAI.chatCompletions(request)

                flow.collect { chunk: ChatCompletionChunk ->
                    val delta = chunk.choices.firstOrNull()?.delta?.content
                    if (!delta.isNullOrBlank()) {
                        fullResponse.append(delta)
                        write(delta)
                        flush()
                    }
                }

                // После успешного завершения стрима обновляем историю диалога
                if (fullResponse.isNotEmpty()) {
                    messagesHolder.addResponse(sessionId, text, fullResponse.toString())
                }
            } catch (e: Exception) {
                // В логах увидишь причину
                e.printStackTrace()
                write("\n[Ошибка сервера: ${e.message}]")
                flush()
            }
        }
    }
}



