package pravochat.server.stores

import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.FirestoreException
import com.google.cloud.firestore.ListenerRegistration
import com.google.cloud.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirestorePromptSource(
    private val firestore: Firestore,
    private val collectionPath: String = "OpenAiPrompt",
    private val fieldName: String = "Value"
) : ValueSource<String> {

    override fun values(): Flow<Result<String?>> = callbackFlow {
        val registration: ListenerRegistration =
            firestore.collection(collectionPath)
                .addSnapshotListener { snapshots: QuerySnapshot?, error: FirestoreException? ->
                    val result: Result<String?> = when {
                        error != null -> Result.failure(error)
                        else -> {
                            val prompt = snapshots
                                ?.documents
                                ?.firstOrNull()
                                ?.getString(fieldName)
                            Result.success(prompt)
                        }
                    }
                    trySend(result)
                }
        awaitClose { registration.remove() }
    }
}

