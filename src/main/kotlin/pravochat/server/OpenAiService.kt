package pravochat.server

import com.aallam.openai.api.chat.chatCompletionRequest
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import pravochat.server.messagesholder.IdMessagesHolder
import pravochat.server.messagesholder.IdMessagesHolderImpl
import pravochat.server.repositories.ModelRepository
import pravochat.server.repositories.PromptRepository

interface OpenAiService {
    suspend fun chat(id: String, text: String): Result<String>
}

class OpenAiServiceImpl(
    private val openAI: OpenAI,
    private val modelRepository: ModelRepository,
    private val messagesHolder: IdMessagesHolder
) : OpenAiService {

    override suspend fun chat(id: String, text: String): Result<String> {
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
            messagesHolder.addResponse(id, text, response)
            
            response
        }
    }
}

object OpenAiServiceFactory {

    fun fromEnvironment(
        modelRepository: ModelRepository,
        promptRepository: PromptRepository
    ): OpenAiService {
        val apiKey = System.getenv("OPENAI_API_KEY")
        if (apiKey.isNullOrBlank()) {
            return UnavailableOpenAiService
        }

        val openAI = OpenAI(apiKey)
        val messagesHolder = IdMessagesHolderImpl(promptRepository)
        return OpenAiServiceImpl(openAI, modelRepository, messagesHolder)
    }
}

object UnavailableOpenAiService : OpenAiService {
    override suspend fun chat(id: String, text: String): Result<String> =
        Result.failure(IllegalStateException("OpenAI API key is not configured"))
}

