package pravochat.server

import kotlinx.serialization.Serializable

@Serializable
data class MessageResponse(
    val isUser: Boolean,
    val text: String
)

