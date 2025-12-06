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

/**
 * Streaming chat endpoint for OpenAI.
 *
 * This route:
 * - accepts the same `id` and `text` query parameters as `/openai/chat`
 * - calls OpenAI with `stream = true`
 * - writes only the assistant text chunks into the HTTP response as they arrive
 *
 * The response is plain UTF‑8 text without JSON/SSE wrappers, so the frontend
 * can proxy it directly to something like Vercel AI SDK's `StreamingTextResponse`.
 */
fun Route.chatStreamingRoutes(openAI: OpenAI) {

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

        // Важно: plain text, без JSON, без SSE‑обёртки
        call.respondTextWriter(
            contentType = ContentType.Text.Plain.withCharset(Charset.forName("UTF-8"))
        ) {
            try {
                val request = chatCompletionRequest {
                    // For now we use a fixed model; you can wire this to ModelRepository if needed.
                    model = ModelId("gpt-4o")
                    messages {
                        user { content = text }
                    }
                    // Streaming is enabled by using chatCompletions(request)
                }

                val flow = openAI.chatCompletions(request)

                flow.collect { chunk: ChatCompletionChunk ->
                    val delta = chunk.choices.firstOrNull()?.delta?.content
                    if (!delta.isNullOrBlank()) {
                        write(delta)
                        flush()
                    }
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


