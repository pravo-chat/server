package pravochat.server

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.stateIn
import kotlin.coroutines.CoroutineContext

interface FireStoreRepository {
    suspend fun getTitleText(): String?
}

fun interface TitleSource {
    fun titles(): Flow<Result<String?>>
}

class RepoFireStore(
    titleSource: TitleSource,
    coroutineContext: CoroutineContext = Dispatchers.IO
) : FireStoreRepository, AutoCloseable {

    private sealed interface TitleState {
        data object Pending : TitleState
        data class Ready(val value: String?) : TitleState
    }

    private val scope = CoroutineScope(coroutineContext + SupervisorJob())
    private val initialState: TitleState = TitleState.Pending
    private val titleState = titleSource
        .titles()
        .runningFold(initialState) { previous: TitleState, result: Result<String?> ->
            result.fold(
                onSuccess = { TitleState.Ready(it) },
                onFailure = { previous }
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, initialState)

    override suspend fun getTitleText(): String? {
        return titleState
            .filterIsInstance<TitleState.Ready>()
            .first()
            .value
    }

    override fun close() {
        scope.cancel()
    }
}
