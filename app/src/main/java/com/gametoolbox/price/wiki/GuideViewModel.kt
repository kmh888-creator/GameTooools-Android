package com.gametoolbox.price.wiki

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GuideUiState(
    val loading: Boolean = true,
    val doc: GuideDoc? = null,
    val selectedPlatform: String? = null,
    val remoteUpdated: Boolean = false
) {
    private val guides: List<GuideEntry>
        get() = doc?.guides ?: emptyList()

    val availablePlatforms: List<String>
        get() = guides.map { it.platform }.distinct().sorted()

    val visibleGuides: List<GuideEntry>
        get() = selectedPlatform?.let { c -> guides.filter { it.platform == c } } ?: guides
}

class GuideViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = GuideRepository(app)

    private val _state = MutableStateFlow(GuideUiState())
    val state: StateFlow<GuideUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val bundled = repository.loadBundled()
            _state.value = _state.value.copy(loading = false, doc = bundled)
            val remote = repository.loadRemote()
            if (remote != null && remote.guides.isNotEmpty()) {
                _state.value = _state.value.copy(doc = remote, remoteUpdated = true)
            }
        }
    }

    fun onSelectPlatform(platform: String?) {
        _state.value = _state.value.copy(selectedPlatform = platform)
    }
}
