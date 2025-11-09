package pravochat.server.stores

import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.FirestoreException
import com.google.cloud.firestore.ListenerRegistration
import com.google.cloud.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirestoreModelSource(
    private val firestore: Firestore,
    private val collectionPath: String = "OpenAiModel",
    private val fieldName: String = "Value"
) : ValueSource<String> {

    override fun values(): Flow<Result<String?>> = callbackFlow {
        val registration: ListenerRegistration =
            firestore.collection(collectionPath)
                .addSnapshotListener { snapshots: QuerySnapshot?, error: FirestoreException? ->
                    val result: Result<String?> = when {
                        error != null -> Result.failure(error)
                        else -> {
                            val model = snapshots
                                ?.documents
                                ?.firstOrNull()
                                ?.getString(fieldName)
                            Result.success(model)
                        }
                    }
                    trySend(result)
                }
        awaitClose { registration.remove() }
    }
}

