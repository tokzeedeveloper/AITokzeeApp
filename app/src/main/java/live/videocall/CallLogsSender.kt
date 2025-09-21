package live.videocall

import io.appwrite.services.Functions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.client
import live.videocall.chat.BuildConfig
import timber.log.Timber

object CallLogsSender {

  private val scope = CoroutineScope(SupervisorJob())

  fun sendTelegramMessage(header: String, subHeader: String) {
    scope.launch {
      try {
        val functions = Functions(client)
        val response =
          functions.createExecution(
            functionId = "6828c963002578c9fd7a",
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
            functionId = "6828cd07002f3bbb8bac",
            headers =
              mapOf("message" to "$header %0A%0A$subHeader%0AEnv: $env", "chat-id" to "-test4658587396"),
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
            functionId = "6828cd07002f3bbb8bac",
            headers =
              mapOf("message" to "$header %0A%0A$subHeader%0AEnv: $env", "chat-id" to "-4910439540"),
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
            functionId = "6828cd07002f3bbb8bac",
            headers =
              mapOf("message" to "$header %0A%0A$subHeader%0AEnv: $env", "chat-id" to "-4849428744"),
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
