package pravochat.server

import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

typealias ModelRepository = ValueRepository<String>
typealias ModelSource = ValueSource<String>

class RepoModel(
    modelSource: ModelSource,
    coroutineContext: CoroutineContext = Dispatchers.IO
) : FlowValueRepository<String>(modelSource, coroutineContext)
