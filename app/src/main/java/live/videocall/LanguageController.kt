package live.videocall

import com.airbnb.epoxy.AsyncEpoxyController

class LanguageController(private val selectedLanguage: (language: String) -> Unit) :
  AsyncEpoxyController() {

  var languageList = listOf<Language>()

  fun addList(list: List<Language>) {
    languageList = list
    requestModelBuild()
  }

  private fun updateSelectedLanguage(language: Language) {
    languageList =
      languageList.map {
        if (it.id == language.id) it.copy(isSelected = true) else it.copy(isSelected = false)
      }

    requestModelBuild()
  }

  override fun buildModels() {
    languageList.forEach {
      languageView {
        id(it.id)
        language(it)
        clickListener { model, parentView, clickedView, position ->
          this@LanguageController.selectedLanguage.invoke(model.language.name)
          this@LanguageController.updateSelectedLanguage(model.language)
        }
      }
    }
  }
}
