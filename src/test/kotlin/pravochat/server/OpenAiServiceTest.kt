package pravochat.server

import com.aallam.openai.api.chat.ChatRole
import com.aallam.openai.client.OpenAI
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import pravochat.server.messagesholder.IdMessagesHolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import pravochat.server.repositories.ModelRepository

@OptIn(ExperimentalCoroutinesApi::class)
class OpenAiServiceTest {

    private val openAi: OpenAI = mockk()
    private val modelRepository: ModelRepository = mockk()
    private val messagesHolder: IdMessagesHolder = mockk()

    private fun service() = OpenAiServiceImpl(openAi, modelRepository, messagesHolder)

    @Test
    fun `returns success when openai replies with text`() = runTest {
        coEvery { modelRepository.getValue() } returns "gpt-4o-mini"
        coEvery { messagesHolder.getMessagesFor(any(), any()) } returns listOf(
            mockk { 
                every { content } returns "Вопрос"
                every { role } returns ChatRole.User
            }
        )
        coEvery { messagesHolder.addResponse(any(), any(), any()) } returns listOf(
            mockk { 
                every { content } returns "Вопрос"
                every { role } returns ChatRole.User
            },
            mockk { 
                every { content } returns "Ответ"
                every { role } returns ChatRole.Assistant
            }
        )
        coEvery { openAi.chatCompletion(any()) } returns completionWithContent("Ответ")

        val result = service().chat("request-id", "Вопрос")

        assertTrue(result.isSuccess)
        val messages = result.getOrNull()!!
        assertEquals(2, messages.size)
        assertEquals(MessageResponse(isUser = true, text = "Вопрос"), messages[0])
        assertEquals(MessageResponse(isUser = false, text = "Ответ"), messages[1])
        coVerify { openAi.chatCompletion(any()) }
        coVerify { messagesHolder.addResponse("request-id", "Вопрос", "Ответ") }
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
        coEvery { messagesHolder.getMessagesFor(any(), any()) } returns listOf(
            mockk { every { content } returns "Ты помощник" },
            mockk { every { content } returns "Вопрос" }
        )
        coEvery { openAi.chatCompletion(any()) } returns completionWithContent("")

        val result = service().chat("request-id", "Вопрос")

        assertTrue(result.isFailure)
        assertIs<IllegalStateException>(result.exceptionOrNull())
        coVerify { openAi.chatCompletion(any()) }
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

