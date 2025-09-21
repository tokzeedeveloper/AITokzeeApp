package live.videocall

import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.firestore.ktx.toObject
import com.google.firebase.ktx.Firebase
import com.tencent.mmkv.MMKV
import timber.log.Timber

class PackagesManager {

  private val firestore = Firebase.firestore

  fun fetchPackages(callback: (packages: List<Package>) -> Unit) {
    val rechargeCount = MMKV.defaultMMKV().decodeLong(Storage.RECHARGE_COUNT, 0)

    if (rechargeCount.toInt() == 0) {
      val packages = firestore.collection("offers-new-user")
      packages
        .get()
        .addOnSuccessListener { documents ->
          val packageList = mutableListOf<Package>()
          for (document in documents) {
            val packageItem = document.toObject<Package>()
            packageList.add(packageItem)
            Timber.i("Package: $packageItem")
          }
          callback(packageList.sortedBy { it.coins })
        }
        .addOnFailureListener { Timber.e("Error fetching packages: $it") }
      return
    }

    val packages = firestore.collection("offers-old-users")
    packages
      .get()
      .addOnSuccessListener { documents ->
        val packageList = mutableListOf<Package>()
        for (document in documents) {
          val packageItem = document.toObject<Package>()
          packageList.add(packageItem)
          Timber.i("Package: $packageItem")
        }
        callback(packageList.sortedBy { it.coins })
      }
      .addOnFailureListener { Timber.e("Error fetching packages: $it") }
  }
}
