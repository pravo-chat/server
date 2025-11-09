package pravochat.server

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import pravochat.server.repositories.RepoFireStore
import pravochat.server.stores.TitleSource

@OptIn(ExperimentalCoroutinesApi::class)
class RepoFireStoreTest {

    @Test
    fun `getTitleText returns string when snapshot present`() = runTest {
        val source = FakeTitleSource()
        val repo = RepoFireStore(source, coroutineContext)

        source.emit(Result.success("Право чат"))
        advanceUntilIdle()

        assertEquals("Право чат", repo.getValue())
        repo.close()
    }

    @Test
    fun `getTitleText returns null when snapshot empty`() = runTest {
        val source = FakeTitleSource()
        val repo = RepoFireStore(source, coroutineContext)

        source.emit(Result.success(null))
        advanceUntilIdle()

        assertNull(repo.getValue())
        repo.close()
    }

    @Test
    fun `getTitleText updates cached value on subsequent snapshots`() = runTest {
        val source = FakeTitleSource()
        val repo = RepoFireStore(source, coroutineContext)

        source.emit(Result.success("Старый заголовок"))
        advanceUntilIdle()
        assertEquals("Старый заголовок", repo.getValue())

        source.emit(Result.success("Новый заголовок"))
        advanceUntilIdle()
        assertEquals("Новый заголовок", repo.getValue())

        repo.close()
    }

    private class FakeTitleSource : TitleSource {
        private val updates = MutableSharedFlow<Result<String?>>(replay = 1)

        override fun values(): Flow<Result<String?>> = updates

        suspend fun emit(result: Result<String?>) {
            updates.emit(result)
        }
    }
}


