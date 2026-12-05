package com.olivero.jamtune.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.olivero.jamtune.data.loaders.DeviceAudioLoader
import com.olivero.jamtune.data.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LibraryUiState(
    val songs: List<SongItem> = SampleLibraryData.songs,
    val artists: List<ArtistItem> = SampleLibraryData.artists,
    val albums: List<AlbumItem> = SampleLibraryData.albums,
    val folders: List<FolderItem> = SampleLibraryData.folders,
    val isLoading: Boolean = false
)

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private var loaded = false

    fun loadLocalMusic() {
        if (loaded) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val data = withContext(Dispatchers.IO) {
                DeviceAudioLoader.load(getApplication())
            }
            _uiState.value = if (data.songs.isNotEmpty()) {
                loaded = true
                LibraryUiState(data.songs, data.artists, data.albums, data.folders)
            } else {
                LibraryUiState() // muestra
            }
        }
    }

    fun useSampleData() {
        _uiState.value = LibraryUiState()
    }
}