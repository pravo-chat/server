package pravochat.server

import com.aallam.openai.api.chat.chatCompletionRequest
import com.aallam.openai.api.chat.systemMessage
import com.aallam.openai.api.chat.userMessage
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import pravochat.server.repositories.ModelRepository
import pravochat.server.repositories.PromptRepository

interface OpenAiService {
    suspend fun chat(prompt: String): Result<String>
}

class OpenAiServiceImpl(
    private val openAI: OpenAI,
    private val modelRepository: ModelRepository,
    private val promptRepository: PromptRepository,
    private val fallbackModel: ModelId
) : OpenAiService {

    override suspend fun chat(prompt: String): Result<String> = runCatching {
        val modelId = modelRepository
            .getValue()
            ?.takeIf { it.isNotBlank() }
            ?.let(::ModelId)
            ?: fallbackModel

        val systemPrompt = promptRepository.getValue()?.takeIf { it.isNotBlank() }

        val request = chatCompletionRequest {
            this.model = modelId
            val baseMessages = mutableListOf(
                userMessage {
                    content = prompt
                }
            )
            if (systemPrompt != null) {
                baseMessages.add(
                    0,
                    systemMessage {
                        content = systemPrompt
                    }
                )
            }
            messages = baseMessages
        }

        val completion = openAI.chatCompletion(request)
        val message = completion.choices.firstOrNull()?.message
        val answer = message
            ?.content
            ?.takeIf { it.isNotBlank() }

        answer ?: throw IllegalStateException("OpenAI returned an empty response")
    }
}

object OpenAiServiceFactory {

    private const val DEFAULT_MODEL = "gpt-4o-mini"

    fun fromEnvironment(
        modelRepository: ModelRepository,
        promptRepository: PromptRepository
    ): OpenAiService {
        val apiKey = System.getenv("OPENAI_API_KEY")
        if (apiKey.isNullOrBlank()) {
            return UnavailableOpenAiService
        }
        val modelId = System.getenv("OPENAI_MODEL")
            ?.takeIf { it.isNotBlank() }
            ?.let(::ModelId)
            ?: ModelId(DEFAULT_MODEL)

        val openAI = OpenAI(apiKey)
        return OpenAiServiceImpl(openAI, modelRepository, promptRepository, modelId)
    }
}

object UnavailableOpenAiService : OpenAiService {
    override suspend fun chat(prompt: String): Result<String> =
        Result.failure(IllegalStateException("OpenAI API key is not configured"))
}

