package live.videocall

import androidx.annotation.Keep
import com.airbnb.epoxy.AsyncEpoxyController

class HostsCarouselController(
  private val selectedImageCallback: (selectedImageID: String) -> Unit
) : AsyncEpoxyController() {

  @Keep
  data class HostCarouselData(
    val avatarId: String,
    val hostImageUrl: String,
    val selected: Boolean,
  )

  private var hostCarouselItemList = arrayListOf<HostCarouselData>()

  fun addList(list: List<HostCarouselData>) {
    hostCarouselItemList = list as ArrayList<HostCarouselData>
    requestModelBuild()
  }

  private fun updateHost(host: HostCarouselData) {
    synchronized(hostCarouselItemList) {
      hostCarouselItemList =
        hostCarouselItemList.map {
          if (it.avatarId == host.avatarId) host.copy(selected = true)
          else it.copy(selected = false)
        } as ArrayList<HostCarouselData>

      requestModelBuild()
    }
  }

  override fun buildModels() {
    hostCarouselItemList.forEach {
      hostCarouselView {
        id(it.avatarId)
        hostCarouselData(it)
        clickListener { model, parentView, clickedView, position ->
          this@HostsCarouselController.updateHost(
            model.hostCarouselData.copy(selected = !it.selected)
          )
          this@HostsCarouselController.selectedImageCallback.invoke(model.hostCarouselData.avatarId)
        }
      }
    }
  }
}
