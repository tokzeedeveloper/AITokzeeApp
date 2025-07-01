package com.bestiecall

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope

import com.tencent.mmkv.MMKV
import io.appwrite.Query
import kotlinx.coroutines.launch
import com.bestiecall.BestieApp.Companion.databases
import com.bestiecall.app.BytemaskConfig
import com.bestiecall.app.R
import timber.log.Timber

class GenderActivity : AppCompatActivity() {

  private var selectedGender = "male"

  private var btnContinue: ButtonLoading? = null

  companion object {
    fun start(context: android.content.Context) {
      val intent = Intent(context, GenderActivity::class.java)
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
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_gender)
    WindowCompat.setDecorFitsSystemWindows(window, false)

    findViewById<ImageView>(R.id.ivBack).setOnClickListener { finish() }

    initUI()
  }

  private fun initUI() {
    val maleLayout = findViewById<ConstraintLayout>(R.id.maleRoot)
    val femaleLayout = findViewById<ConstraintLayout>(R.id.femaleRoot)

    val maleTextView = findViewById<TextView>(R.id.tvMale)
    val femaleTextView = findViewById<TextView>(R.id.tvFemale)

    val ivCheckMale = findViewById<ImageView>(R.id.ivCheckMale)
    val ivCheckFemale = findViewById<ImageView>(R.id.ivCheckFemale)

    btnContinue = findViewById<ButtonLoading>(R.id.btnContinue)

    btnContinue?.enableWithAlpha()

    maleLayout.setOnClickListener {
      maleLayout.background =
        AppCompatResources.getDrawable(this, getSelectedBackgroundResource(true))
      maleTextView.setTextColor(Color.BLACK)
      ivCheckMale.visibility = View.VISIBLE

      femaleLayout.background =
        AppCompatResources.getDrawable(this, getSelectedBackgroundResource(false))
      femaleTextView.setTextColor(Color.WHITE)
      ivCheckFemale.visibility = View.GONE

      btnContinue?.enableWithAlpha()

      selectedGender = "male"
    }

    femaleLayout.setOnClickListener {
      femaleLayout.background =
        AppCompatResources.getDrawable(this, getSelectedBackgroundResource(true))
      femaleTextView.setTextColor(Color.BLACK)
      ivCheckFemale.visibility = View.VISIBLE

      maleLayout.background =
        AppCompatResources.getDrawable(this, getSelectedBackgroundResource(false))
      maleTextView.setTextColor(Color.WHITE)
      ivCheckMale.visibility = View.GONE

      btnContinue?.enableWithAlpha()

      selectedGender = "female"
    }

    btnContinue?.setOnClickListener {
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
            Timber.e("No document found to update gender for $userId")
            shortToast("No user found, please contact support")
          } else {
            updateUserGender(userId, selectedGender)
            LanguageActivity.start(this@GenderActivity)
            btnContinue?.setLoading(false)
            finish()
          }
        } catch (e: Exception) {
          shortToast("Something went wrong, please contact support")
          Timber.e(e)
          btnContinue?.setLoading(false)
        }
      }
    }
  }

  private suspend fun updateUserGender(userId: String, gender: String?) {
    if (gender.isNullOrEmpty()) {
      shortToast("Please select a gender to continue")
      return
    }

    databases.updateDocument(
      databaseId = BytemaskConfig.databaseID,
      collectionId = BytemaskConfig.usersCollectionID,
      documentId = userId,
      data = mapOf("gender" to gender),
    )
    MMKV.defaultMMKV().encode(Storage.GENDER, selectedGender)
    AnalyticsUserPropertiesWrapper.selectedGender(selectedGender.toString())
  }

  private fun getSelectedBackgroundResource(isSelected: Boolean): Int {
    return if (isSelected) R.drawable.language_border else R.drawable.language_border_disabled
  }
}
