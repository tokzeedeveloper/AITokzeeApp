package live.buddy

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.tencent.mmkv.MMKV
import io.appwrite.ID
import io.appwrite.models.InputFile
import kotlinx.coroutines.launch
import live.buddy.BuddyApp.Companion.databases
import live.buddy.BuddyApp.Companion.storage
import live.buddycall.chat.BytemaskConfig
import live.buddycall.chat.R
import org.json.JSONObject
import timber.log.Timber

class HostVerifyActivity : AppCompatActivity() {

  private var isUploading = false

  @Deprecated("Deprecated in Java")
  final override fun onBackPressed() {
    if (isUploading) {
      return
    }
    super.onBackPressed()
    finishAffinity()
  }

  companion object {
    fun start(context: Context) {
      context.startActivity(Intent(context, HostVerifyActivity::class.java))
    }

    fun startAndUpload(context: Context, uploadAudioFile: Boolean) {
      context.startActivity(Intent(context, HostVerifyActivity::class.java).putExtra("uploadAudioFile", uploadAudioFile))
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
    setContentView(R.layout.activity_host_verify)
    WindowCompat.setDecorFitsSystemWindows(window, true)

    if (intent.getBooleanExtra("uploadAudioFile", false)) {
        uploadAudioFile()
    }
  }

  private fun uploadAudioFile() {
    lifecycleScope.launch {
      try {
        isUploading = true
        val filePath = filesDir.absolutePath + "/${Storage.getUserId()}_voice_sample.wav"
        val hostID = Storage.getUserId()
        val fileUploadResult =
          storage.createFile(
            bucketId = BytemaskConfig.hostVoiceSampleBucketID,
            fileId = ID.unique(),
            file = InputFile.fromPath(filePath),
          )
        Timber.i("File uploaded: $fileUploadResult")
        Timber.i("Updating voice sample for host: $hostID")

        databases.updateDocument(
          databaseId = BytemaskConfig.databaseID,
          collectionId = BytemaskConfig.hostsCollectionID,
          documentId = hostID,
          data = mapOf("voice_sample" to fileUploadResult.name),
        )
        isUploading = true
      } catch (exception: Exception) {
        isUploading = true
        Timber.e("Error uploading voice sample: $exception")
      }
    }
  }

  override fun onResume() {
    super.onResume()
    lifecycleScope.launch {
      try {
        val host = UserManager.getCurrentHost()
        if (host.isVerified) {
          MMKV.defaultMMKV().encode(Storage.VERIFYING_HOST, false)
          MMKV.defaultMMKV().encode(Storage.IS_HOST, true)
          HostDashboard.start(this@HostVerifyActivity)
          finish()
          return@launch
        }
        Timber.i("Host: $host")
      } catch (e: Exception) {
        Timber.e(e)
      }
    }
  }
}
