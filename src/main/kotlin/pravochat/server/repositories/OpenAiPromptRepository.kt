package pravochat.server.repositories

import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext
import pravochat.server.stores.PromptSource

typealias PromptRepository = ValueRepository<String>

class RepoPrompt(
    promptSource: PromptSource,
    coroutineContext: CoroutineContext = Dispatchers.IO
) : FlowValueRepository<String>(promptSource, coroutineContext)

