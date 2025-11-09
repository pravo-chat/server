package pravochat.server

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
    private val titleState: MutableStateFlow<TitleState> = MutableStateFlow(TitleState.Pending)

    init {
        scope.launch {
            titleSource.titles().collect { result ->
                result
                    .onSuccess { data ->
                        titleState.value = TitleState.Ready(data)
                    }
                // onFailure -> keep previous title
            }
        }
    }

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
