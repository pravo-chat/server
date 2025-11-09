package pravochat.server

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlin.coroutines.CoroutineContext

interface ValueRepository<V> : AutoCloseable {
    suspend fun getValue(): V?
}

fun interface ValueSource<V> {
    fun values(): Flow<Result<V?>>
}

open class FlowValueRepository<V>(
    valueSource: ValueSource<V>,
    coroutineContext: CoroutineContext = Dispatchers.IO
) : ValueRepository<V> {

    private sealed interface ValueState<out V> {
        data object Pending : ValueState<Nothing>
        data class Ready<V>(val value: V?) : ValueState<V>
    }

    private val scope = CoroutineScope(coroutineContext + SupervisorJob())
    private val initialState: ValueState<V> = ValueState.Pending
    private val state: SharedFlow<ValueState<V>> = valueSource
        .values()
        .runningFold(initialState) { previous: ValueState<V>, result: Result<V?> ->
            result.fold(
                onSuccess = { ValueState.Ready(it) },
                onFailure = { previous }
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, initialState)

    override suspend fun getValue(): V? {
        return state
            .filterIsInstance<ValueState.Ready<V>>()
            .first()
            .value
    }

    override fun close() {
        scope.cancel()
    }
}

typealias FireStoreRepository = ValueRepository<String>
typealias TitleSource = ValueSource<String>

class RepoFireStore(
    titleSource: TitleSource,
    coroutineContext: CoroutineContext = Dispatchers.IO
) : FlowValueRepository<String>(titleSource, coroutineContext)
