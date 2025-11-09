package pravochat.server.stores

import kotlinx.coroutines.flow.Flow

fun interface ValueSource<V> {
    fun values(): Flow<Result<V?>>
}

