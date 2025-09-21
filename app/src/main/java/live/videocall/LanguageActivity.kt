package live.videocall

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.airbnb.epoxy.EpoxyRecyclerView
import com.tencent.mmkv.MMKV
import io.appwrite.Query
import java.util.Locale
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.databases
import live.videocall.chat.BytemaskConfig
import live.videocall.chat.R
import timber.log.Timber

class LanguageActivity : AppCompatActivity() {

  private lateinit var languageController: LanguageController
  private var btnContinue: ButtonLoading? = null

  private var currentLanguageSelected: String? = null

  companion object {
    fun start(context: android.content.Context) {
      val intent = Intent(context, LanguageActivity::class.java)
      context.startActivity(intent)
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    btnContinue?.cleanUp()
    btnContinue?.clearAnimation()
    btnContinue = null
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    initializeUI()
  }

  private fun initializeUI() {
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_language)
    WindowCompat.setDecorFitsSystemWindows(window, false)

    findViewById<ImageView>(R.id.ivBack).setOnClickListener { finish() }

    setupLanguageController()
    setupContinueButton()
  }

  private fun setupLanguageController() {
    languageController = LanguageController { selectedLanguage ->
      currentLanguageSelected = selectedLanguage
      btnContinue?.enableWithAlpha()
      Timber.i("Selected Language: ${selectedLanguage.capitalize(Locale.ROOT)}")
    }

    findViewById<EpoxyRecyclerView>(R.id.rvLanguages).apply {
      setController(languageController)
      val languageList = Storage.getSupportedLanguages()
      val currentLanguage = Storage.getSelectedLanguage()
      if (currentLanguage.isNotEmpty()) {
        languageList.forEach {
          if (it.name.equals(currentLanguage, ignoreCase = true)) {
            it.isSelected = true
          }
        }
      }
      languageController.addList(languageList)
    }
  }

  private fun setupContinueButton() {
    btnContinue = findViewById(R.id.btnContinue)

    btnContinue?.setOnClickListener {
      if (currentLanguageSelected.isNullOrEmpty()) {
        shortToast("Please select a language to continue")
      } else {
        updateUserLanguageThenProceed()
      }
    }
  }

  private fun updateUserLanguageThenProceed() {
    lifecycleScope.launch {
      try {
        btnContinue?.setLoading(true)
        val userId = Storage.getUserId()
        val currentUser =
          databases.listDocuments(
            databaseId = BytemaskConfig.databaseID,
            collectionId = BytemaskConfig.usersCollectionID,
            queries = listOf(Query.equal("id", userId)),
          )

        if (currentUser.documents.isEmpty()) {
          Timber.e("No user found to update language: $userId")
          shortToast("No user found, please contact support")
        } else {
          updateUserLanguage(userId)
          Dashboard.start(this@LanguageActivity)
          finishAffinity()
        }
      } catch (e: Exception) {
        shortToast("Something went wrong, please contact support")
        btnContinue?.setLoading(false)
        Timber.e(e)
      }
    }
  }

  private suspend fun updateUserLanguage(userId: String) {
    databases.updateDocument(
      databaseId = BytemaskConfig.databaseID,
      collectionId = BytemaskConfig.usersCollectionID,
      documentId = userId,
      data = mapOf("language" to currentLanguageSelected, "advert_id" to Storage.getAdvertisingId()),
    )
    MMKV.defaultMMKV().encode(Storage.LANGUAGE, currentLanguageSelected)
    AnalyticsUserPropertiesWrapper.selectedLanguage(currentLanguageSelected.toString())
  }
}
