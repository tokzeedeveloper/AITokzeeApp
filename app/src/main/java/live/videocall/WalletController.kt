package live.videocall

import com.airbnb.epoxy.AsyncEpoxyController

class WalletController(val callback: (selectedPackage: Package) -> Unit) : AsyncEpoxyController() {

  private var walletList = listOf<Package>()

  fun showPackages(packages: List<Package>) {
    walletList = packages
    requestModelBuild()
  }

  override fun buildModels() {
    walletList.forEach {
      PackageItemView_()
        .id(it.id)
        .packageItem(it)
        .onClickListener { model, parentView, clickedView, position ->
          clickedView.performPressAnimation()
          callback(model.packageItem())
        }
        .addTo(this)
    }
  }
}
