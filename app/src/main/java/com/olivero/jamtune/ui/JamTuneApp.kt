package com.olivero.jamtune.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.olivero.jamtune.data.models.SampleLibraryData
import com.olivero.jamtune.ui.library.LibraryScreen
import com.olivero.jamtune.ui.library.LibraryViewModel
import com.olivero.jamtune.ui.player.PlayerScreen
import com.olivero.jamtune.ui.player.PlayerViewModel
import com.olivero.jamtune.ui.player.toTrackUiState
import com.olivero.jamtune.ui.source.SourceSelectionScreen
import kotlinx.coroutines.launch

private enum class AppScreen { SOURCE, LIBRARY, PLAYER }

private val audioPermission =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        Manifest.permission.READ_MEDIA_AUDIO
    else
        Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
fun JamTuneApp(
    libraryViewModel: LibraryViewModel = viewModel(),
    playerViewModel: PlayerViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val library by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val player by playerViewModel.uiState.collectAsStateWithLifecycle()

    var screen by rememberSaveable { mutableStateOf(AppScreen.SOURCE) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) libraryViewModel.loadLocalMusic() else libraryViewModel.useSampleData()
    }

    fun openOfflineLibrary() {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) libraryViewModel.loadLocalMusic() else permissionLauncher.launch(audioPermission)
        screen = AppScreen.LIBRARY
    }

    BackHandler(enabled = screen != AppScreen.SOURCE) {
        screen = if (screen == AppScreen.PLAYER) AppScreen.LIBRARY else AppScreen.SOURCE
    }

    Box(Modifier.fillMaxSize()) {
        Surface(Modifier.fillMaxSize()) {
            when (screen) {
                AppScreen.SOURCE -> SourceSelectionScreen(
                    onOfflineClick = ::openOfflineLibrary,
                    onGoogleDriveClick = {
                        scope.launch {
                            snackbarHostState.showSnackbar("Google Drive se conectará en el siguiente paso")
                        }
                    }
                )

                AppScreen.LIBRARY -> LibraryScreen(
                    playlists = SampleLibraryData.playlists,
                    songs = library.songs,
                    artists = library.artists,
                    albums = library.albums,
                    folders = library.folders,
                    currentSongId = player.currentSong?.id,
                    activeSong = player.currentSong,
                    isPlaying = player.isPlaying,
                    hasActiveTrack = player.currentSong != null,
                    onSongClick = { song ->
                        playerViewModel.playSong(song, library.songs)
                        screen = AppScreen.PLAYER
                    },
                    onTogglePlayPause = playerViewModel::togglePlayPause,
                    onOpenNowPlaying = {
                        if (player.currentSong != null) screen = AppScreen.PLAYER
                    }
                )

                AppScreen.PLAYER -> {
                    val track = remember(player) { player.toTrackUiState() }
                    PlayerScreen(
                        track = track,
                        onPlayPauseClick = playerViewModel::togglePlayPause,
                        onPreviousClick = playerViewModel::skipPrevious,
                        onNextClick = playerViewModel::skipNext,
                        onFavoriteClick = playerViewModel::toggleFavorite,
                        onSeek = playerViewModel::seekTo,
                        onQueueClick = { screen = AppScreen.LIBRARY }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        )
    }
}