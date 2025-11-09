package pravochat.server

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import pravochat.server.repositories.RepoModel
import pravochat.server.stores.ModelSource

@OptIn(ExperimentalCoroutinesApi::class)
class RepoModelTest {

    @Test
    fun `getModelId returns value when snapshot present`() = runTest {
        val source = FakeModelSource()
        val repo = RepoModel(source, coroutineContext)

        source.emit(Result.success("gpt-4o"))
        advanceUntilIdle()

        assertEquals("gpt-4o", repo.getValue())
        repo.close()
    }

    @Test
    fun `getModelId returns null when snapshot empty`() = runTest {
        val source = FakeModelSource()
        val repo = RepoModel(source, coroutineContext)

        source.emit(Result.success(null))
        advanceUntilIdle()

        assertNull(repo.getValue())
        repo.close()
    }

    private class FakeModelSource : ModelSource {
        private val updates = MutableSharedFlow<Result<String?>>(replay = 1)

        override fun values(): Flow<Result<String?>> = updates

        suspend fun emit(result: Result<String?>) {
            updates.emit(result)
        }
    }
}

