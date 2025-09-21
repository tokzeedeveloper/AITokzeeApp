package live.videocall

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.airbnb.epoxy.EpoxyRecyclerView
import com.google.gson.Gson
import io.appwrite.Query
import io.appwrite.extensions.toJson
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.databases
import live.videocall.chat.BytemaskConfig
import live.videocall.chat.R
import timber.log.Timber

class TransactionsActivity : AppCompatActivity() {

  private lateinit var rvTransactions: EpoxyRecyclerView
  private lateinit var progressBar: ProgressBar
  private lateinit var tvNoTransactions: TextView
  private lateinit var userTransactionsController: UserTransactionsController

  companion object {
    fun start(context: Context) {
      context.startActivity(Intent(context, TransactionsActivity::class.java))
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_transactions)
    WindowCompat.setDecorFitsSystemWindows(window, false)

    rvTransactions = findViewById(R.id.rvTransactions)
    progressBar = findViewById(R.id.progressBar)
    tvNoTransactions = findViewById(R.id.tvNoTransactions)

    findViewById<ImageView>(R.id.ivBack).setOnClickListener { finish() }
    fetchRecentTransactions()
  }

  private fun fetchRecentTransactions() {
    lifecycleScope.launch {
      try {
        val transactions =
          databases.listDocuments(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.transactionsCollectionID,
            queries =
              listOf(Query.equal("user_id", Storage.getUserId()), Query.orderDesc("\$createdAt")),
          )

        val transactionsList = mutableListOf<UserTransaction>()
        transactions.documents.forEach {
          val appwriteTransaction = it.data.toJson()
          val host = Gson().fromJson(appwriteTransaction, UserTransaction::class.java)
          transactionsList.add(host)
        }
        Timber.i("Transactions: $transactionsList")

        userTransactionsController = UserTransactionsController()

        rvTransactions.apply { setControllerAndBuildModels(userTransactionsController) }
        userTransactionsController.addRecentTransactions(transactionsList)

        if (transactionsList.isEmpty()) {
          tvNoTransactions.visible()
          progressBar.gone()
        }

        progressBar.gone()
      } catch (exception: Exception) {
        Timber.e(exception)
        shortToast("Error fetching recent transactions: ${exception.message}")
      }
    }
  }
}
