package live.videocall

import androidx.annotation.Keep
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.ktx.Firebase
import timber.log.Timber

class BecomeHostManager {

  private val firestore = Firebase.firestore

  @Keep
  data class BecomeHostData(
    val ctaText: String = "",
    val header: String = "",
    val subHeader: String = "",
  )

  fun fetchBecomeHostDetails(callback: (becomeHostData: BecomeHostData) -> Unit) {
    val welcomeOffer = firestore.collection("become_super_bestie_layout")
    welcomeOffer
      .get()
      .addOnSuccessListener { documents ->
        val becomeHostData = documents.firstOrNull()?.toObject<BecomeHostData>()
        callback.invoke(becomeHostData ?: BecomeHostData())
      }
      .addOnFailureListener { Timber.e("Error fetching become host data: $it") }
  }
}
