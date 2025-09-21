package live.videocall

import android.content.Context
import timber.log.Timber

object AssetImageLoader {

  fun getAllImageUris(context: Context, folderPath: String = "host_images"): List<String> {
    return try {
      // List all files in the specified folder
      context.assets
        .list(folderPath)
        ?.filter { fileName ->
          // Filter for common image extensions
          fileName.lowercase().endsWith(".jpg") ||
            fileName.lowercase().endsWith(".jpeg") ||
            fileName.lowercase().endsWith(".png") ||
            fileName.lowercase().endsWith(".webp")
        }
        ?.map { fileName ->
          // Convert each file name to a full asset URI
          "file:///android_asset/$folderPath/$fileName"
        } ?: emptyList()
    } catch (e: Exception) {
      Timber.e(e)
      emptyList()
    }
  }
}
