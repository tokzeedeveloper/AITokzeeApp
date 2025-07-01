package com.bestiecall

import com.airbnb.epoxy.AsyncEpoxyController
import java.util.concurrent.CopyOnWriteArrayList

class RecentsController(private val recentsControllerCallback: RecentsControllerCallback) :
  AsyncEpoxyController() {

  interface RecentsControllerCallback {
    fun onHostSelected(hostNumber: String, type: String, hostAvatar: String, hostName: String)
  }

  val recentCallsList = CopyOnWriteArrayList<RecentCallsManager.RecentCallView>()

  fun addRecentCalls(recentCalls: List<RecentCallsManager.RecentCallView>) {
    synchronized(recentCallsList) {
      recentCallsList.clear()
      recentCallsList.addAll(recentCalls)
      recentCallsList.sortByDescending { it.timestamp }
      requestModelBuild()
    }
  }

  fun updateRecent(host: UserManager.Host) {
    synchronized(recentCallsList) {
      var isUpdated = false
      recentCallsList.forEachIndexed { index, recentCall ->
        if (recentCall.hostID == host.id) {
          // Create a new updated instance to maintain immutability
          val updatedCall =
            recentCall.copy(audioEnabled = host.audioEnabled, videoEnabled = host.videoEnabled, busy = host.busy)
          recentCallsList[index] = updatedCall
          isUpdated = true
        }
      }
      // Rebuild models only if there was an update
      if (isUpdated) {
        requestModelBuild()
      }
    }
  }

  override fun buildModels() {
    val snapshot = synchronized(recentCallsList) { recentCallsList.toList() }
    snapshot.distinctBy { it.callID }.forEach {
      recentHostView {
        id(it.callID)
        recentCall(it)
        clickListener { model, parentView, clickedView, position ->
          this@RecentsController.recentsControllerCallback.onHostSelected(
            model.recentCall.hostID,
            clickedView.tag as String,
            model.recentCall.hostAvatar,
            model.recentCall().hostName
          )
        }
      }
    }
  }
}
