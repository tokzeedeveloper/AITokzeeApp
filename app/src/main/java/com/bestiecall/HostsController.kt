package com.bestiecall

import com.airbnb.epoxy.AsyncEpoxyController
import com.airbnb.epoxy.VisibilityState
import com.skydoves.elasticviews.ElasticFinishListener
import com.skydoves.elasticviews.elasticAnimation
import java.util.concurrent.CopyOnWriteArrayList

class HostsController(private val callback: HostControllerCallback) : AsyncEpoxyController() {

  interface HostControllerCallback {
    fun onHostSelected(host: UserManager.Host, type: String)

    fun onHostVisibility(host: UserManager.Host, isVisible: Boolean)

    fun onBecomeHostSelected()
  }

  private val hostsList = CopyOnWriteArrayList<UserManager.Host>()
  var becomeHostData: BecomeHostManager.BecomeHostData? = null

  fun addList(list: List<UserManager.Host>) {
    synchronized(hostsList) {
      hostsList.clear()
      hostsList.addAll(list)
      requestModelBuild()
    }
  }

  fun addPaginatedList(list: List<UserManager.Host>) {
    synchronized(hostsList) {
      hostsList.addAll(list)
      requestModelBuild()
    }
  }

  override fun buildModels() {
    val snapshot =
        synchronized(hostsList) {
          hostsList.shuffled().sortedBy { host ->
            when {
              // Check busy status first
              host.busy -> 4
              // For non-busy hosts, sort by audio/video availability
              host.audioEnabled && host.videoEnabled -> 1
              host.audioEnabled && !host.videoEnabled -> 2
              !host.audioEnabled && host.videoEnabled -> 3
              // Neither audio nor video available (and not busy)
              else -> 5
            }
          }
        }

    if (Storage.isFemaleUser()) {
      becomeHostView {
        id("become_host")
        becomeHostData(this@HostsController.becomeHostData)
        clickListener { model, parentView, clickedView, position ->
          this@HostsController.callback.onBecomeHostSelected()
        }
      }
    }

    snapshot.distinctBy { it.id }.forEach {
      hostView {
        id(it.id)
        host(it)
        clickListener { model, parentView, clickedView, position ->

          val anim = clickedView.elasticAnimation(0.5f, 0.5f, 100, object: ElasticFinishListener {
            override fun onFinished() {
              // do anything
              this@HostsController.callback.onHostSelected(model.host(), clickedView.tag as String)
            }
          })
          anim.doAction()
        }
        onVisibilityStateChanged { model, view, visibilityState ->
          when (visibilityState) {
            VisibilityState.FULL_IMPRESSION_VISIBLE ->
              this@HostsController.callback.onHostVisibility(model.host(), true)
            VisibilityState.INVISIBLE,
            VisibilityState.UNFOCUSED_VISIBLE ->
              this@HostsController.callback.onHostVisibility(model.host(), false)
          }
        }
      }
    }
  }
}
