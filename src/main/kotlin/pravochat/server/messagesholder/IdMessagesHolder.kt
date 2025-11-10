package pravochat.server.messagesholder

import com.aallam.openai.api.chat.ChatMessage
import com.aallam.openai.api.chat.systemMessage
import com.aallam.openai.api.chat.userMessage
import com.aallam.openai.api.chat.assistantMessage
import pravochat.server.repositories.PromptRepository

interface IdMessagesHolder {
    suspend fun getMessagesFor(id: String, text: String): List<ChatMessage>
    suspend fun addResponse(id: String, text: String, modelResponse: String): List<ChatMessage>
}

class IdMessagesHolderImpl @JvmOverloads constructor(
    private val promptRepository: PromptRepository,
    private val capacity: Int = DEFAULT_CAPACITY
) : IdMessagesHolder {

    init {
        require(capacity > 0) { "capacity must be greater than 0" }
    }

    private val conversations = object : LinkedHashMap<String, MutableList<ChatMessage>>(capacity, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, MutableList<ChatMessage>>?): Boolean {
            return size > capacity
        }
    }

    override suspend fun getMessagesFor(id: String, text: String): List<ChatMessage> {
        val conversation = conversationFor(id)
        return buildList {
            addAll(conversation)
            add(userMessage { content = text })
        }
    }

    override suspend fun addResponse(
        id: String,
        text: String,
        modelResponse: String
    ): List<ChatMessage> {
        val conversation = conversationFor(id)

        conversation += userMessage { content = text }
        conversation += assistantMessage { content = modelResponse }

        return conversation.toList()
    }

    private suspend fun conversationFor(id: String): MutableList<ChatMessage> {
        val existing = conversations[id]
        if (existing != null) {
            return existing
        }

        val conversation = mutableListOf<ChatMessage>()
        val prompt = promptRepository.getValue()
        if (prompt?.isNotBlank() == true) {
            conversation += systemMessage { content = prompt }
        }
        conversations[id] = conversation

        return conversation
    }

    private companion object {
        const val DEFAULT_CAPACITY = 10
    }
}