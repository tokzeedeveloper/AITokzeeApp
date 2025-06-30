package live.buddy

import io.appwrite.services.Functions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import live.buddy.BuddyApp.Companion.client
import live.buddycall.chat.BuildConfig
import timber.log.Timber

object CallLogsSender {

  private val scope = CoroutineScope(SupervisorJob())

  fun sendTelegramMessage(header: String, subHeader: String) {
    scope.launch {
      try {
        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "67dec7bb003cb3743338",
            headers =
              mapOf(
                "message" to "$header %0A%0A$subHeader",
                "env" to if (BuildConfig.DEBUG) "dev" else "prod",
              ),
          )
        if (response.status == "failed" || response.responseStatusCode == 500L) {
          Timber.e("Could not send failure message to server")
          return@launch
        }
      } catch (exception: Exception) {
        Timber.e("Could not send failure message to server: ${exception.message}")
      }
    }
  }

  fun sendInCallRechargeTimeLeftMessage(header: String, subHeader: String) {
    scope.launch {
      try {
        val env = if (BuildConfig.DEBUG) "dev" else "prod"
        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "67bece8800198b548b26",
            headers =
              mapOf("message" to "$header %0A%0A$subHeader%0AEnv: $env", "chat-id" to "-4658587396"),
          )
        if (response.status == "failed" || response.responseStatusCode == 500L) {
          Timber.e("Could not send failure message to server")
          return@launch
        }
      } catch (exception: Exception) {
        Timber.e("Could not send failure message to server: ${exception.message}")
      }
    }
  }

  fun sendCriticalError(header: String, subHeader: String) {
    scope.launch {
      try {
        val env = if (BuildConfig.DEBUG) "dev" else "prod"
        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "67bece8800198b548b26",
            headers =
              mapOf("message" to "$header %0A%0A$subHeader%0AEnv: $env", "chat-id" to "-4809566597"),
          )
        if (response.status == "failed" || response.responseStatusCode == 500L) {
          Timber.e("Could not send failure message to server")
          return@launch
        }
      } catch (exception: Exception) {
        Timber.e("Could not send failure message to server: ${exception.message}")
      }
    }
  }

  fun loginMessage(header: String, subHeader: String) {
    scope.launch {
      try {
        val env = if (BuildConfig.DEBUG) "dev" else "prod"
        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "67bece8800198b548b26",
            headers =
              mapOf("message" to "$header %0A%0A$subHeader%0AEnv: $env", "chat-id" to "-4643575619"),
          )
        if (response.status == "failed" || response.responseStatusCode == 500L) {
          Timber.e("Could not send failure message to server")
          return@launch
        }
      } catch (exception: Exception) {
        Timber.e("Could not send failure message to server: ${exception.message}")
      }
    }
  }
}
