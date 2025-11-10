package pravochat.server

import com.aallam.openai.api.chat.chatCompletionRequest
import com.aallam.openai.api.chat.systemMessage
import com.aallam.openai.api.chat.userMessage
import com.aallam.openai.api.model.ModelId
import com.aallam.openai.client.OpenAI
import pravochat.server.repositories.ModelRepository
import pravochat.server.repositories.PromptRepository

interface OpenAiService {
    suspend fun chat(id: String, text: String): Result<String>
}

class OpenAiServiceImpl(
    private val openAI: OpenAI,
    private val modelRepository: ModelRepository,
    private val promptRepository: PromptRepository
) : OpenAiService {

    override suspend fun chat(id: String, text: String): Result<String> {
        val model = modelRepository.getValue()
            ?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("OpenAI model is not configured"))
        val modelId = ModelId(model)

        val systemPrompt = promptRepository.getValue()?.takeIf { it.isNotBlank() } ?: return Result.failure(Exception("Prompt not found."))

        val request = chatCompletionRequest {
            this.model = modelId
            messages = buildList {
                systemPrompt.let { prompt ->
                    add(
                        systemMessage {
                            content = prompt
                        }
                    )
                }
                add(
                    userMessage {
                        content = text
                    }
                )
            }
        }

        return runCatching {
            val completion = openAI.chatCompletion(request)
            completion.choices
                .firstOrNull()
                ?.message
                ?.content
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("OpenAI returned an empty response")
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
        return OpenAiServiceImpl(openAI, modelRepository, promptRepository)
    }
}

object UnavailableOpenAiService : OpenAiService {
    override suspend fun chat(id: String, text: String): Result<String> =
        Result.failure(IllegalStateException("OpenAI API key is not configured"))
}

