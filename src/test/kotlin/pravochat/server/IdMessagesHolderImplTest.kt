package pravochat.server

import kotlinx.coroutines.test.runTest
import pravochat.server.messagesholder.IdMessagesHolder
import pravochat.server.messagesholder.IdMessagesHolderImpl
import pravochat.server.repositories.PromptRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class IdMessagesHolderImplTest {

    private val prompt = "Ты — помощник"

    private fun holder(maxConversations: Int = 10): IdMessagesHolder {
        val promptRepository = object : PromptRepository {
            override suspend fun getValue(): String = prompt
            override fun close() {}
        }
        return IdMessagesHolderImpl(promptRepository, maxConversations)
    }

    @Test
    fun `adds system message for new conversation`() = runTest {
        val messages = holder().addResponse("chat-1", "Привет", "Здравствуйте")

        assertEquals(listOf(prompt, "Привет", "Здравствуйте"), messages.mapNotNull { it.content })
    }

    @Test
    fun `appends messages for existing conversation`() = runTest {
        val holder = holder()

        holder.addResponse("chat-1", "Привет", "Здравствуйте")
        val messages = holder.addResponse("chat-1", "Как дела?", "Все отлично")

        assertEquals(
            listOf(prompt, "Привет", "Здравствуйте", "Как дела?", "Все отлично"),
            messages.mapNotNull { it.content }
        )
    }

    @Test
    fun `evicts oldest conversation when capacity exceeded`() = runTest {
        val holder = holder()

        // Fill cache with 10 conversations: chat-1 to chat-10
        repeat(10) { index ->
            holder.addResponse("chat-${index + 1}", "Вопрос ${index + 1}", "Ответ ${index + 1}")
        }

        // Now cache has: chat-1 (oldest) ... chat-10 (newest)
        // Adding chat-11 should evict chat-1
        holder.addResponse("chat-11", "Новый вопрос", "Новый ответ")

        // Now cache has: chat-2 (oldest) ... chat-10, chat-11 (newest)
        
        // chat-1 was evicted, so adding to it should create new conversation
        val recreatedMessages = holder.addResponse("chat-1", "Снова здесь", "И снова ответ")
        assertEquals(listOf(prompt, "Снова здесь", "И снова ответ"), recreatedMessages.mapNotNull { it.content })
        
        // But now cache should be: chat-3 (oldest) ... chat-10, chat-11, chat-1 (newest)
        // chat-2 was evicted when we added chat-1 back!
        
        // So chat-2 should now be recreated
        val chat2Messages = holder.addResponse("chat-2", "Дополняем", "Ответ 2.2")
        
        // chat-2 was evicted, so it should be size 3 (system + 2 new messages)
        assertEquals(3, chat2Messages.size)
    }

    @Test
    fun `keeps separate conversation history for different ids`() = runTest {
        val holder = holder()

        // Add messages to id-1
        holder.addResponse("id-1", "Первый вопрос", "Первый ответ")
        holder.addResponse("id-1", "Второй вопрос", "Второй ответ")

        // Add messages to id-2
        holder.addResponse("id-2", "Вопрос от второго", "Ответ второму")

        // Add messages to id-3
        holder.addResponse("id-3", "Вопрос от третьего", "Ответ третьему")

        // Check that id-1 has its own history (5 messages: system + 2 pairs)
        val id1Messages = holder.addResponse("id-1", "Третий вопрос", "Третий ответ")
        assertEquals(7, id1Messages.size) // system + 3 user-assistant pairs
        assertEquals(
            listOf(prompt, "Первый вопрос", "Первый ответ", "Второй вопрос", "Второй ответ", "Третий вопрос", "Третий ответ"),
            id1Messages.mapNotNull { it.content }
        )

        // Check that id-2 has its own history (4 messages: system + 1 pair + new user message)
        val id2Messages = holder.getMessagesFor("id-2", "Ещё вопрос")
        assertEquals(4, id2Messages.size) // system + original pair + new user message
        assertEquals(
            listOf(prompt, "Вопрос от второго", "Ответ второму", "Ещё вопрос"),
            id2Messages.mapNotNull { it.content }
        )

        // Check that id-3 has its own history (4 messages: system + 1 pair + new user message)
        val id3Messages = holder.getMessagesFor("id-3", "Ещё один")
        assertEquals(4, id3Messages.size)
        assertEquals(
            listOf(prompt, "Вопрос от третьего", "Ответ третьему", "Ещё один"),
            id3Messages.mapNotNull { it.content }
        )
    }

    @Test
    fun `getMessagesFor does not modify conversation history`() = runTest {
        val holder = holder()

        // Add initial message
        holder.addResponse("id-1", "Первый", "Ответ")

        // Call getMessagesFor multiple times
        val messages1 = holder.getMessagesFor("id-1", "Второй")
        val messages2 = holder.getMessagesFor("id-1", "Третий")

        // Both should have the same base (system + first pair) but different user message
        assertEquals(4, messages1.size) // system + first pair + "Второй"
        assertEquals(4, messages2.size) // system + first pair + "Третий"

        assertEquals(listOf(prompt, "Первый", "Ответ", "Второй"), messages1.mapNotNull { it.content })
        assertEquals(listOf(prompt, "Первый", "Ответ", "Третий"), messages2.mapNotNull { it.content })

        // Actual conversation should still have only the original message
        val actualMessages = holder.getMessagesFor("id-1", "Четвёртый")
        assertEquals(4, actualMessages.size) // system + first pair + "Четвёртый"
        assertEquals(listOf(prompt, "Первый", "Ответ", "Четвёртый"), actualMessages.mapNotNull { it.content })
    }

    @Test
    fun `stores exactly 10 different conversations`() = runTest {
        val holder = holder(maxConversations = 10)

        // Add 10 different conversations
        repeat(10) { index ->
            holder.addResponse("user-$index", "Вопрос $index", "Ответ $index")
        }

        // All 10 should be in memory - check by adding more messages to each
        repeat(10) { index ->
            val messages = holder.addResponse("user-$index", "Ещё вопрос", "Ещё ответ")
            // Should have 5 messages: system + 2 pairs
            assertEquals(5, messages.size, "user-$index should still be in cache")
        }

        // Add 11th conversation - should evict user-0
        holder.addResponse("user-10", "Новый", "Новый ответ")

        // user-0 should be evicted and recreated
        val user0Messages = holder.addResponse("user-0", "Пересоздан", "Ответ")
        assertEquals(3, user0Messages.size) // system + 1 pair (new conversation)
        assertEquals(listOf(prompt, "Пересоздан", "Ответ"), user0Messages.mapNotNull { it.content })
    }

    @Test
    fun `new id gets system message with prompt`() = runTest {
        val holder = holder()

        val messages = holder.getMessagesFor("new-id", "Привет")

        // Should have system message + user message
        assertEquals(2, messages.size)
        assertEquals(prompt, messages[0].content)
        assertEquals("Привет", messages[1].content)
    }

    @Test
    fun `existing id does not get duplicate system message`() = runTest {
        val holder = holder()

        // First call - creates conversation with system message
        holder.addResponse("id-1", "Первый", "Ответ")

        // Second call - should not add another system message
        val messages = holder.addResponse("id-1", "Второй", "Ответ")

        // Count system messages (should be only 1)
        val systemMessageCount = messages.count { it.content == prompt }
        assertEquals(1, systemMessageCount, "Should have exactly one system message")

        // Total: system + 2 pairs = 5 messages
        assertEquals(5, messages.size)
    }
}


