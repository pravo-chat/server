package pravochat.server

import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.FirestoreException
import com.google.cloud.firestore.ListenerRegistration
import com.google.cloud.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirestoreTitleSource(
    private val firestore: Firestore,
    private val collectionPath: String = "Title",
    private val fieldName: String = "text"
) : TitleSource {

    override fun titles(): Flow<Result<String?>> = callbackFlow {
        val registration: ListenerRegistration =
            firestore.collection(collectionPath)
                .addSnapshotListener { snapshots: QuerySnapshot?, error: FirestoreException? ->
                    val result: Result<String?> = when {
                        error != null -> Result.failure(error)
                        else -> {
                            val text = snapshots
                                ?.documents
                                ?.firstOrNull()
                                ?.getString(fieldName)
                            Result.success(text)
                        }
                    }
                    trySend(result)
                }
        awaitClose { registration.remove() }
    }
}

