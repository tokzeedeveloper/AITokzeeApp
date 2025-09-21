package live.videocall

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.tencent.mmkv.MMKV
import io.appwrite.ID
import io.appwrite.models.InputFile
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.databases
import live.videocall.BestieApp.Companion.storage
import live.videocall.IntroUtil.sendSupportEmailViaMailto
import live.videocall.chat.BuildConfig
import live.videocall.chat.BytemaskConfig
import live.videocall.chat.R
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
            context.startActivity(
                Intent(
                    context,
                    HostVerifyActivity::class.java
                ).putExtra("uploadAudioFile", uploadAudioFile)
            )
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

        findViewById<TextView>(R.id.tvContact).setOnClickListener {
            sendSupportEmailViaMailto(
                this,
                "Help Request - ${Storage.getUserPhoneNumber()}",
                """
                Name: ${Storage.getUserName()}
                Phone Number: ${Storage.getUserPhoneNumber()}
               
                Android Version: ${Build.VERSION.RELEASE}
                App Version: ${BuildConfig.VERSION_NAME}
                App Build: ${BuildConfig.VERSION_CODE}
                
                Please describe the issue you are facing.
        
            """
                    .trimIndent(),
            )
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
