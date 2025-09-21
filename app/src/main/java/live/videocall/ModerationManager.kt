package live.videocall

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.Keep
import io.appwrite.services.Functions
import java.io.BufferedWriter
import java.io.File
import java.io.FileInputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import live.videocall.BestieApp.Companion.client
import org.json.JSONObject
import timber.log.Timber

object ModerationManager {

  @Keep
  data class ModerationClass(
    val name: String,
    val rank: Int,
    val token: String,
    val apiUser: String,
  )

  fun moderate(context: Context, bitmap: Bitmap?, callId: String) {
    if (bitmap == null) {
      Timber.e("Bitmap is null for moderation")
      return
    }

    val moderationConfigList = Storage.getModerationConfig()
    if (moderationConfigList.isEmpty()) {
      Timber.e("Moderation config is empty")
      return
    }

    val fileName = "moderation_${System.currentTimeMillis()}.jpg"
    context.openFileOutput(fileName, Context.MODE_PRIVATE).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream)
    }

    val moderationFile = File(context.filesDir, fileName)

    Timber.i("Checking for moderation on ${Thread.currentThread().name}")

    moderationConfigList.forEach {
      if (it.name == "SightEngine") {
        uploadImage(moderationFile, it.apiUser, it.token, callId)
      }
    }
  }

  @OptIn(DelicateCoroutinesApi::class)
  private fun uploadImage(file: File, userId: String, token: String, callId: String) {
    val boundary = "Boundary-${System.currentTimeMillis()}"
    val url = URL("https://api.sightengine.com/1.0/check.json")
    val connection = url.openConnection() as HttpURLConnection

    try {
      connection.doOutput = true
      connection.requestMethod = "POST"
      connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")

      val outputStream = connection.outputStream
      val writer = BufferedWriter(OutputStreamWriter(outputStream))

      // Add form fields
      writer.write("--$boundary\r\n")
      writer.write("Content-Disposition: form-data; name=\"models\"\r\n\r\n")
      writer.write("nudity-2.1\r\n")

      writer.write("--$boundary\r\n")
      writer.write("Content-Disposition: form-data; name=\"api_user\"\r\n\r\n")
      writer.write("$userId\r\n")

      writer.write("--$boundary\r\n")
      writer.write("Content-Disposition: form-data; name=\"api_secret\"\r\n\r\n")
      writer.write("$token\r\n")

      // Add file
      writer.write("--$boundary\r\n")
      writer.write("Content-Disposition: form-data; name=\"media\"; filename=\"image.jpg\"\r\n")
      writer.write("Content-Type: image/jpeg\r\n\r\n")
      writer.flush()

      val fileInputStream = FileInputStream(file.absolutePath)
      fileInputStream.copyTo(outputStream)
      fileInputStream.close()

      writer.write("\r\n")
      writer.write("--$boundary--\r\n")
      writer.flush()
      writer.close()

      // Get the response
      val responseCode = connection.responseCode
      if (responseCode == HttpURLConnection.HTTP_OK) {
        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val parsedResponse = parseResponse(response)
        Timber.i(
          "Moderation: Sexual Activity: ${parsedResponse.nudity.sexualActivity} || " +
            "Sexual Display: ${parsedResponse.nudity.sexualDisplay} || " +
            "Erotica: ${parsedResponse.nudity.erotica} || " +
            "Very Suggestive: ${parsedResponse.nudity.verySuggestive} || " +
            "Suggestive: ${parsedResponse.nudity.suggestive} || " +
            "Mildly Suggestive: ${parsedResponse.nudity.mildlySuggestive} || " +
            "None: ${parsedResponse.nudity.none}"
        )

        if (parsedResponse.nudity.sexualActivity > 0.5) {
          GlobalScope.launch(Dispatchers.IO) {
            try {
              val functions = Functions(client)
              val response =
                functions.createExecution(
                  functionId = "test676fdc0e0037513d577f",
                  headers =
                    mapOf("moderation-result" to parsedResponse.toString(), "call-id" to callId),
                )
              if (response.status == "failed" || response.responseStatusCode == 500L) {
                Timber.e("Error sending moderation result: $response")
              } else {
                Timber.i("Moderation: Successful")
              }
            } catch (e: Exception) {
              Timber.e(e)
            }
          }
        }
      } else {
        Timber.e("Error in sightengine response: $responseCode")
      }
    } catch (e: Exception) {
      Timber.e(e)
    } finally {
      connection.disconnect()
    }
  }

  private fun parseResponse(jsonString: String): SightengineResponse {
    val jsonObject = JSONObject(jsonString)

    val status = jsonObject.getString("status")
    val requestObject = jsonObject.getJSONObject("request")
    val requestId = requestObject.getString("id")
    val timestamp = requestObject.getDouble("timestamp")

    val nudityObject = jsonObject.getJSONObject("nudity")

    val nudityData =
      NudityData(
        sexualActivity = nudityObject.getDouble("sexual_activity"),
        sexualDisplay = nudityObject.getDouble("sexual_display"),
        erotica = nudityObject.getDouble("erotica"),
        verySuggestive = nudityObject.getDouble("very_suggestive"),
        suggestive = nudityObject.getDouble("suggestive"),
        mildlySuggestive = nudityObject.getDouble("mildly_suggestive"),
        none = nudityObject.getDouble("none"),
      )

    return SightengineResponse(status, requestId, timestamp, nudityData)
  }

  @Keep
  data class SightengineResponse(
    val status: String,
    val requestId: String,
    val timestamp: Double,
    val nudity: NudityData,
  )

  @Keep
  data class NudityData(
    val sexualActivity: Double,
    val sexualDisplay: Double,
    val erotica: Double,
    val verySuggestive: Double,
    val suggestive: Double,
    val mildlySuggestive: Double,
    val none: Double,
  )
}
