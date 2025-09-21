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

class PastBookingsActivity : AppCompatActivity() {

  private lateinit var rvBookings: EpoxyRecyclerView
  private lateinit var progressBar: ProgressBar
  private lateinit var tvNoBookings: TextView
  private lateinit var pastBookingsController: PastBookingsController

  companion object {
    fun start(context: Context) {
      context.startActivity(Intent(context, PastBookingsActivity::class.java))
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_past_bookings)
    WindowCompat.setDecorFitsSystemWindows(window, false)

    rvBookings = findViewById(R.id.rvBookings)
    progressBar = findViewById(R.id.progressBar)
    tvNoBookings = findViewById(R.id.tvNoBookings)

    findViewById<ImageView>(R.id.ivBack).setOnClickListener { finish() }
    fetchPastBookings()
  }

  private fun fetchPastBookings() {
    lifecycleScope.launch {
      try {
        val bookings =
          databases.listDocuments(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.bookingsCollectionID,
            queries =
              listOf(Query.equal("host_id", Storage.getUserId()), Query.orderDesc("\$updatedAt")),
          )
        val bookingsList = mutableListOf<Bookings>()
        bookings.documents.forEach {
          val appwriteTransaction = it.data.toJson()
          val host = Gson().fromJson(appwriteTransaction, Bookings::class.java)
          bookingsList.add(host)
        }
        Timber.i("live.videocall.Bookings: ${bookingsList.size}")

        pastBookingsController = PastBookingsController()
        rvBookings.apply { setControllerAndBuildModels(pastBookingsController) }
        pastBookingsController.addBookings(bookingsList)

        if (bookingsList.isEmpty()) {
          tvNoBookings.visible()
          progressBar.gone()
        }

        progressBar.gone()
      } catch (exception: Exception) {
        Timber.e(exception)
        shortToast("Error fetching past bookings: ${exception.message}")
      }
    }
  }
}
