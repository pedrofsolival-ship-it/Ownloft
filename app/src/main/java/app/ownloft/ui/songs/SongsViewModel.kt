package app.ownloft.ui.songs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.ownloft.data.media.MediaStoreRepository
import app.ownloft.data.media.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SongsUiState {
    data object Loading : SongsUiState
    data class Loaded(val songs: List<Song>) : SongsUiState
}

class SongsViewModel(private val repository: MediaStoreRepository) : ViewModel() {

    private val _state = MutableStateFlow<SongsUiState>(SongsUiState.Loading)
    val state: StateFlow<SongsUiState> = _state.asStateFlow()

    private var loadedOnce = false

    fun loadIfNeeded() {
        if (loadedOnce) return
        loadedOnce = true
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val songs = runCatching { repository.loadSongs() }.getOrDefault(emptyList())
            _state.value = SongsUiState.Loaded(songs)
        }
    }
}
