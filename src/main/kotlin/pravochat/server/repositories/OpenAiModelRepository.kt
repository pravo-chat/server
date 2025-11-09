package pravochat.server.repositories

import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext
import pravochat.server.stores.ModelSource

typealias ModelRepository = ValueRepository<String>

class RepoModel(
    modelSource: ModelSource,
    coroutineContext: CoroutineContext = Dispatchers.IO
) : FlowValueRepository<String>(modelSource, coroutineContext)

