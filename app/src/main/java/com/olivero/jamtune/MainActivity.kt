package com.olivero.jamtune

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.olivero.jamtune.model.AlbumItem
import com.olivero.jamtune.model.ArtistItem
import com.olivero.jamtune.model.DeviceAudioLoader
import com.olivero.jamtune.model.FolderItem
import com.olivero.jamtune.model.SampleLibraryData
import com.olivero.jamtune.model.SongItem
import com.olivero.jamtune.model.TrackUiState
import com.olivero.jamtune.ui.library.LibraryScreen
import com.olivero.jamtune.ui.player.PlayerScreen
import com.olivero.jamtune.ui.sourse.SourceSelectionScreen
import com.olivero.jamtune.ui.theme.JamTuneTheme
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

private enum class AppScreen { SOURCE, LIBRARY, PLAYER }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            JamTuneTheme {
                ForceDarkSystemBars()

                val context = LocalContext.current
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()

                val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }

                var mediaController by remember { mutableStateOf<MediaController?>(null) }

                DisposableEffect(context) {
                    val sessionToken = SessionToken(
                        context,
                        ComponentName(context, PlaybackService::class.java)
                    )
                    val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
                    val attachJob = scope.launch {
                        mediaController = controllerFuture.await()
                    }

                    onDispose {
                        attachJob.cancel()
                        mediaController?.release()
                        MediaController.releaseFuture(controllerFuture)
                        mediaController = null
                    }
                }

                var songs by remember { mutableStateOf<List<SongItem>>(emptyList()) }
                var artists by remember { mutableStateOf<List<ArtistItem>>(emptyList()) }
                var albums by remember { mutableStateOf<List<AlbumItem>>(emptyList()) }
                var folders by remember { mutableStateOf<List<FolderItem>>(emptyList()) }

                fun loadLocalMusic() {
                    val data = DeviceAudioLoader.load(context)
                    if (data.songs.isNotEmpty()) {
                        songs = data.songs
                        artists = data.artists
                        albums = data.albums
                        folders = data.folders
                    } else {
                        songs = SampleLibraryData.songs
                        artists = SampleLibraryData.artists
                        albums = SampleLibraryData.albums
                        folders = SampleLibraryData.folders
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        loadLocalMusic()
                    } else {
                        songs = SampleLibraryData.songs
                        artists = SampleLibraryData.artists
                        albums = SampleLibraryData.albums
                        folders = SampleLibraryData.folders
                    }
                }

                fun openOfflineLibrary() {
                    val isGranted = ContextCompat.checkSelfPermission(
                        context,
                        audioPermission
                    ) == PackageManager.PERMISSION_GRANTED

                    if (isGranted) {
                        loadLocalMusic()
                    } else {
                        permissionLauncher.launch(audioPermission)
                    }
                }

                val activeSongs = if (songs.isNotEmpty()) songs else SampleLibraryData.songs
                val activeArtists = if (artists.isNotEmpty()) artists else SampleLibraryData.artists
                val activeAlbums = if (albums.isNotEmpty()) albums else SampleLibraryData.albums
                val activeFolders = if (folders.isNotEmpty()) folders else SampleLibraryData.folders

                var currentScreen by remember { mutableStateOf(AppScreen.SOURCE) }
                var currentSong by remember { mutableStateOf<SongItem?>(null) }
                var isPlaying by remember { mutableStateOf(false) }
                var isFavorite by remember { mutableStateOf(false) }
                var currentPositionMs by remember { mutableLongStateOf(0L) }
                var totalDurationMs by remember { mutableLongStateOf(0L) }
                var sliderPosition by remember { mutableFloatStateOf(0f) }

                DisposableEffect(mediaController) {
                    val controller = mediaController ?: return@DisposableEffect onDispose {}
                    isPlaying = controller.isPlaying
                    if (controller.duration > 0) {
                        totalDurationMs = controller.duration
                    }

                    val listener = object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                        }

                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_READY && controller.duration > 0) {
                                totalDurationMs = controller.duration
                            }
                        }

                        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                            val mediaId = mediaItem?.mediaId ?: return
                            val matchedSong = activeSongs.firstOrNull { it.id.toString() == mediaId }
                            if (matchedSong != null) {
                                currentSong = matchedSong
                                isFavorite = matchedSong.isFavorite
                                currentPositionMs = 0L
                                sliderPosition = 0f
                            }
                        }
                    }
                    controller.addListener(listener)
                    onDispose { controller.removeListener(listener) }
                }

                LaunchedEffect(isPlaying, mediaController) {
                    val controller = mediaController ?: return@LaunchedEffect
                    while (isPlaying) {
                        val pos = controller.currentPosition.coerceAtLeast(0L)
                        val dur = controller.duration.takeIf { it > 0 } ?: totalDurationMs
                        currentPositionMs = pos
                        if (dur > 0) {
                            totalDurationMs = dur
                            sliderPosition = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                        }
                        delay(300L)
                    }
                }

                fun selectSong(song: SongItem) {
                    currentSong = song
                    isFavorite = song.isFavorite
                    currentPositionMs = 0L
                    sliderPosition = 0f
                    currentScreen = AppScreen.PLAYER

                    val uriString = song.contentUri
                    val controller = mediaController
                    if (!uriString.isNullOrBlank() && controller != null) {
                        val metadata = MediaMetadata.Builder()
                            .setTitle(song.title)
                            .setArtist(song.artist)
                            .setAlbumTitle(song.album)
                            .build()

                        val mediaItem = MediaItem.Builder()
                            .setMediaId(song.id.toString())
                            .setUri(Uri.parse(uriString))
                            .setMediaMetadata(metadata)
                            .build()

                        controller.setMediaItem(mediaItem)
                        controller.prepare()
                        controller.play()
                    } else {
                        controller?.stop()
                        isPlaying = false
                    }
                }

                fun togglePlayPause() {
                    val controller = mediaController
                    if (controller != null && currentSong?.contentUri != null) {
                        if (controller.isPlaying) {
                            controller.pause()
                        } else {
                            controller.play()
                        }
                    } else {
                        isPlaying = !isPlaying
                    }
                }

                BackHandler(enabled = currentScreen != AppScreen.SOURCE) {
                    currentScreen = when (currentScreen) {
                        AppScreen.PLAYER -> AppScreen.LIBRARY
                        AppScreen.LIBRARY -> AppScreen.SOURCE
                        AppScreen.SOURCE -> AppScreen.SOURCE
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        when (currentScreen) {
                            AppScreen.SOURCE -> {
                                SourceSelectionScreen(
                                    onOfflineClick = {
                                        openOfflineLibrary()
                                        currentScreen = AppScreen.LIBRARY
                                    },
                                    onGoogleDriveClick = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Google Drive se conectará en el siguiente paso"
                                            )
                                        }
                                    }
                                )
                            }

                            AppScreen.LIBRARY -> {
                                LibraryScreen(
                                    playlists = SampleLibraryData.playlists,
                                    songs = activeSongs,
                                    artists = activeArtists,
                                    albums = activeAlbums,
                                    folders = activeFolders,
                                    currentSongId = currentSong?.id,
                                    activeSong = currentSong,
                                    isPlaying = isPlaying,
                                    hasActiveTrack = currentSong != null,
                                    onSongClick = { selectSong(it) },
                                    onTogglePlayPause = { togglePlayPause() },
                                    onOpenNowPlaying = {
                                        if (currentSong != null) {
                                            currentScreen = AppScreen.PLAYER
                                        }
                                    }
                                )
                            }

                            AppScreen.PLAYER -> {
                                val song = currentSong ?: activeSongs.first()
                                PlayerScreen(
                                    track = TrackUiState(
                                        title = song.title,
                                        artist = song.artist,
                                        currentTime = formatMillis(currentPositionMs),
                                        totalTime = if (totalDurationMs > 0) {
                                            formatMillis(totalDurationMs)
                                        } else {
                                            song.duration
                                        },
                                        progress = sliderPosition,
                                        isPlaying = isPlaying,
                                        isFavorite = isFavorite,
                                        coverResId = song.coverResId,
                                        contentUri = song.contentUri
                                    ),
                                    onPlayPauseClick = { togglePlayPause() },
                                    onPreviousClick = {
                                        val idx = activeSongs.indexOfFirst { it.id == song.id }
                                        val prev = activeSongs[if (idx <= 0) activeSongs.lastIndex else idx - 1]
                                        selectSong(prev)
                                    },
                                    onNextClick = {
                                        val idx = activeSongs.indexOfFirst { it.id == song.id }
                                        val next = activeSongs[(idx + 1) % activeSongs.size]
                                        selectSong(next)
                                    },
                                    onFavoriteClick = { isFavorite = !isFavorite },
                                    onSeek = { newProgress ->
                                        sliderPosition = newProgress
                                        if (totalDurationMs > 0) {
                                            val seekMs = (newProgress * totalDurationMs).toLong()
                                            currentPositionMs = seekMs
                                            mediaController?.seekTo(seekMs)
                                        }
                                    },
                                    onQueueClick = { currentScreen = AppScreen.LIBRARY }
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
        }
    }
}

private fun formatMillis(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
}

@Composable
private fun ForceDarkSystemBars() {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? ComponentActivity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }
}