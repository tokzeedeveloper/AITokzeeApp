package live.videocall

import com.airbnb.epoxy.AsyncEpoxyController

class EarningsController : AsyncEpoxyController() {

  private val earningsList = mutableListOf<Earnings>()

  fun addRecentEarnings(transactions: List<Earnings>) {
    earningsList.addAll(transactions)
    requestModelBuild()
  }

  fun updateEarnings(earnings: Earnings) {
    val index = earningsList.indexOfFirst { it.id == earnings.id }
    if (index != -1) {
      earningsList[index] = earnings
    } else {
      earningsList.add(earnings)
    }
    requestModelBuild()
  }

  override fun buildModels() {
    earningsList.distinctBy { it.id }.forEach {
      earningsView {
        id(it.id)
        earnings(it)
      }
    }
  }
}
