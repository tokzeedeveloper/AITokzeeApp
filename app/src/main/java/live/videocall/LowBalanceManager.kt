package live.videocall

import androidx.annotation.Keep
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.ktx.Firebase
import timber.log.Timber

class LowBalanceManager {

  private val firestore = Firebase.firestore
  private var bestOffer: LowBalanceData? = null

  @Keep
  data class LowBalanceData(
    val coins: Long = 0,
    val id: Long = 0,
    val ctaText: String = "",
    val finalPrice: Long = 0,
    val initialPrice: Long = 0,
    val header: String = "",
    val subHeader: String = "",
    val type: String = "",
  )

  fun fetchLowBalanceData(callback: (lowBalanceData: LowBalanceData) -> Unit) {
    if (bestOffer != null) {
      callback.invoke(bestOffer!!)
      return
    }

    val welcomeOffer = firestore.collection("welcome-aka-low-balance")
    welcomeOffer
      .get()
      .addOnSuccessListener { documents ->
        val offers = mutableMapOf<String, LowBalanceData>()
        documents.forEach { document ->
          val offerItem = document.toObject<LowBalanceData>()
          offers[document.id] = offerItem
        }

        bestOffer = getNearestOffer(offers)
        if (bestOffer == null) {
          Timber.e("No offers found")
          return@addOnSuccessListener
        }
        callback.invoke(bestOffer!!)
      }
      .addOnFailureListener { Timber.e("Error fetching welcome offer: $it") }
  }

  private fun getNearestOffer(offers: Map<String, LowBalanceData>): LowBalanceData? {
    val amountSpent = Storage.getAmountSpent()
    var nearestOffer: LowBalanceData? = null
    var minStartAboveSpent = Int.MAX_VALUE
    var maxEnd = Int.MIN_VALUE

    val sortedOffers = offers.entries.sortedBy { it.value.coins }
    var highestRangeOffer = sortedOffers.lastOrNull()?.value

    for ((range, value) in offers) {
      val (start, end) = range.split("_").map { it.toInt() }
      if (amountSpent in start..end) {
        return value // Exact match
      }

      // Find the closest range that exceeds the amountSpent
      if (start in (amountSpent + 1)..<minStartAboveSpent) {
        minStartAboveSpent = start
        nearestOffer = value
      }

      // Track the highest range value
      if (end > maxEnd) {
        maxEnd = end
        highestRangeOffer = value
      }
    }

    return nearestOffer
      ?: highestRangeOffer // Return nearest exceeding range or highest range if no match
  }
}
