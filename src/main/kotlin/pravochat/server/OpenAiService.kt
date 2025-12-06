package pravochat.server

import com.aallam.openai.api.chat.chatCompletionRequest
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import pravochat.server.messagesholder.IdMessagesHolder
import pravochat.server.messagesholder.IdMessagesHolderImpl
import pravochat.server.repositories.ModelRepository
import pravochat.server.repositories.PromptRepository

interface OpenAiService {
    suspend fun chat(id: String, text: String): Result<List<MessageResponse>>
}

class OpenAiServiceImpl(
    private val openAI: OpenAI,
    private val modelRepository: ModelRepository,
    private val messagesHolder: IdMessagesHolder
) : OpenAiService {

    override suspend fun chat(id: String, text: String): Result<List<MessageResponse>> {
        val model = modelRepository.getValue()
            ?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("OpenAI model is not configured"))
        val modelId = ModelId(model)

        return runCatching {
            // Get conversation history for this id with the new user message
            val messages = messagesHolder.getMessagesFor(id, text)
            
            val request = chatCompletionRequest {
                this.model = modelId
                this.messages = messages
            }

            val completion = openAI.chatCompletion(request)
            val response = completion.choices
                .firstOrNull()
                ?.message
                ?.content
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("OpenAI returned an empty response")
            
            // Update conversation history with the user message and assistant response
            val allMessages = messagesHolder.addResponse(id, text, response)
            
            // Convert ChatMessage to MessageResponse, excluding system messages
            allMessages.mapNotNull { chatMessage ->
                val content = chatMessage.content ?: return@mapNotNull null
                when (chatMessage.role.role) {
                    "user" -> MessageResponse(isUser = true, text = content)
                    "assistant" -> MessageResponse(isUser = false, text = content)
                    else -> null // Skip system messages
                }
            }
        }
    }
}

/**
 * Create a low-level OpenAI client from the `OPENAI_API_KEY` environment variable.
 *
 * Returns null if the key is not configured or blank.
 */
fun createOpenAIFromEnvironment(): OpenAI? {
    val apiKey = System.getenv("OPENAI_API_KEY")
    if (apiKey.isNullOrBlank()) return null
    return OpenAI(apiKey)
}

object OpenAiServiceFactory {

    fun fromEnvironment(
        modelRepository: ModelRepository,
        promptRepository: PromptRepository
    ): OpenAiService {
        val openAI = createOpenAIFromEnvironment() ?: return UnavailableOpenAiService
        val messagesHolder = IdMessagesHolderImpl(promptRepository)
        return OpenAiServiceImpl(openAI, modelRepository, messagesHolder)
    }
}

object UnavailableOpenAiService : OpenAiService {
    override suspend fun chat(id: String, text: String): Result<List<MessageResponse>> =
        Result.failure(IllegalStateException("OpenAI API key is not configured"))
}

