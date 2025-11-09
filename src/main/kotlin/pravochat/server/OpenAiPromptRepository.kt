package pravochat.server

import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext

typealias PromptRepository = ValueRepository<String>
typealias PromptSource = ValueSource<String>

class RepoPrompt(
    promptSource: PromptSource,
    coroutineContext: CoroutineContext = Dispatchers.IO
) : FlowValueRepository<String>(promptSource, coroutineContext)

