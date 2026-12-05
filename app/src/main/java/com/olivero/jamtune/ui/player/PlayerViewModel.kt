package com.olivero.jamtune.ui.player

import android.app.Application
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.olivero.jamtune.data.models.SongItem
import com.olivero.jamtune.service.PlaybackService
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlayerUiState(
    val currentSong: SongItem? = null,
    val isPlaying: Boolean = false,
    val isFavorite: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
) {
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var queue: List<SongItem> = emptyList()
    private var tickerJob: Job? = null
    private var pendingPlay: Pair<List<SongItem>, Int>? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            updateTicker(isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val c = controller ?: return
            if (playbackState == Player.STATE_READY && c.duration > 0) {
                _uiState.update { it.copy(durationMs = c.duration) }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val song = queue.firstOrNull { it.id.toString() == mediaItem?.mediaId } ?: return
            _uiState.update {
                it.copy(
                    currentSong = song,
                    isFavorite = song.isFavorite,
                    positionMs = 0L,
                    durationMs = 0L
                )
            }
        }
    }

    init {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future

        viewModelScope.launch {
            try {
                val c = future.await()
                controller = c
                c.repeatMode = Player.REPEAT_MODE_ALL
                c.addListener(listener)
                _uiState.update { it.copy(isPlaying = c.isPlaying) }
                updateTicker(c.isPlaying)

                // Si el usuario tocó una canción antes de que el controller estuviera listo
                pendingPlay?.let { (songs, index) -> startQueue(c, songs, index) }
                pendingPlay = null
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            }
        }
    }

    // ---------- Acciones públicas ----------

    fun playSong(song: SongItem, allSongs: List<SongItem>) {
        _uiState.update {
            it.copy(currentSong = song, isFavorite = song.isFavorite, positionMs = 0L, durationMs = 0L)
        }

        val playable = allSongs.filter { !it.contentUri.isNullOrBlank() }
        val index = playable.indexOfFirst { it.id == song.id }

        if (index == -1) { // canción de muestra, sin archivo real
            controller?.stop()
            return
        }

        val c = controller
        if (c == null) pendingPlay = playable to index else startQueue(c, playable, index)
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.mediaItemCount == 0) return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun skipNext() { controller?.seekToNextMediaItem() }
    fun skipPrevious() { controller?.seekToPreviousMediaItem() }

    fun seekTo(progress: Float) {
        val c = controller ?: return
        val duration = _uiState.value.durationMs
        if (duration <= 0) return
        val target = (progress * duration).toLong()
        _uiState.update { it.copy(positionMs = target) }
        c.seekTo(target)
    }

    fun toggleFavorite() {
        _uiState.update { it.copy(isFavorite = !it.isFavorite) }
        // TODO: persistir con Room / DataStore
    }

    // ---------- Internos ----------

    private fun startQueue(c: MediaController, songs: List<SongItem>, startIndex: Int) {
        queue = songs
        c.setMediaItems(songs.map { it.toMediaItem() }, startIndex, 0L)
        c.prepare()
        c.play()
    }

    private fun updateTicker(playing: Boolean) {
        tickerJob?.cancel()
        if (!playing) return
        tickerJob = viewModelScope.launch {
            while (isActive) {
                val c = controller ?: break
                val dur = c.duration.takeIf { it > 0 } ?: _uiState.value.durationMs
                _uiState.update {
                    it.copy(positionMs = c.currentPosition.coerceAtLeast(0L), durationMs = dur)
                }
                delay(300L)
            }
        }
    }

    override fun onCleared() {
        tickerJob?.cancel()
        controller?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }
}

private fun SongItem.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(contentUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .build()
        )
        .build()

// Mapper hacia el estado que ya consume tu PlayerScreen (no hay que tocarla)
fun PlayerUiState.toTrackUiState(): TrackUiState {
    val song = currentSong
    return TrackUiState(
        title = song?.title.orEmpty(),
        artist = song?.artist.orEmpty(),
        currentTime = formatMillis(positionMs),
        totalTime = if (durationMs > 0) formatMillis(durationMs) else song?.duration.orEmpty(),
        progress = progress,
        isPlaying = isPlaying,
        isFavorite = isFavorite,
        coverResId = song?.coverResId,
        contentUri = song?.contentUri
    )
}

private fun formatMillis(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000
    return String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60)
}