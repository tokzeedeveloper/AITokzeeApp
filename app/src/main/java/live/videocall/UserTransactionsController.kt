package live.videocall

import com.airbnb.epoxy.AsyncEpoxyController

class UserTransactionsController : AsyncEpoxyController() {

  private val transactionsList = mutableListOf<UserTransaction>()

  fun addRecentTransactions(transactions: List<UserTransaction>) {
    transactionsList.addAll(transactions)
    requestModelBuild()
  }

  override fun buildModels() {
    transactionsList.forEach {
      userTransactionsView {
        id(it.id)
        userTransaction(it)
      }
    }
  }
}
