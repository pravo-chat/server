package pravochat.server

import com.aallam.openai.client.OpenAI
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import pravochat.server.repositories.ModelRepository
import pravochat.server.repositories.PromptRepository

@OptIn(ExperimentalCoroutinesApi::class)
class OpenAiServiceTest {

    private val openAi: OpenAI = mockk()
    private val modelRepository: ModelRepository = mockk()
    private val promptRepository: PromptRepository = mockk()

    private fun service() = OpenAiServiceImpl(openAi, modelRepository, promptRepository)

    @Test
    fun `returns success when openai replies with text`() = runTest {
        coEvery { modelRepository.getValue() } returns "gpt-4o-mini"
        coEvery { promptRepository.getValue() } returns "Ты помощник"
        coEvery { openAi.chatCompletion(any()) } returns completionWithContent("Ответ")

        val result = service().chat("request-id", "Вопрос")

        assertTrue(result.isSuccess)
        assertEquals("Ответ", result.getOrNull())
        coVerify { openAi.chatCompletion(any()) }
    }

    @Test
    fun `returns failure when model missing`() = runTest {
        coEvery { modelRepository.getValue() } returns null

        val result = service().chat("request-id", "Вопрос")

        assertTrue(result.isFailure)
        assertIs<IllegalStateException>(result.exceptionOrNull())
        coVerify(exactly = 0) { openAi.chatCompletion(any()) }
    }

    @Test
    fun `returns failure when openai answer empty`() = runTest {
        coEvery { modelRepository.getValue() } returns "gpt-4o-mini"
        coEvery { promptRepository.getValue() } returns "Ты помощник"
        coEvery { openAi.chatCompletion(any()) } returns completionWithContent("")

        val result = service().chat("request-id", "Вопрос")

        assertTrue(result.isFailure)
        assertIs<IllegalStateException>(result.exceptionOrNull())
        coVerify { openAi.chatCompletion(any()) }
    }

    @Test
    fun `returns failure when prompt missing`() = runTest {
        coEvery { modelRepository.getValue() } returns "gpt-4o-mini"
        coEvery { promptRepository.getValue() } returns null

        val result = service().chat("request-id", "Вопрос")

        assertTrue(result.isFailure)
        assertIs<Exception>(result.exceptionOrNull())
        coVerify(exactly = 0) { openAi.chatCompletion(any()) }
    }

    private fun completionWithContent(content: String?): com.aallam.openai.api.chat.ChatCompletion {
        val message = mockk<com.aallam.openai.api.chat.ChatMessage> {
            every { this@mockk.content } returns content
        }
        val choice = mockk<com.aallam.openai.api.chat.ChatChoice> {
            every { this@mockk.message } returns message
        }
        return mockk {
            every { choices } returns listOf(choice)
        }
    }
}

