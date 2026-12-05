package com.olivero.jamtune.service

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

fun construirMediaItemLocal(
    uri: Uri,
    titulo: String,
    artista: String,
    caratulaUri: Uri? = null
): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(titulo)
        .setArtist(artista)
        .apply { if (caratulaUri != null) setArtworkUri(caratulaUri) }
        .build()

    return MediaItem.Builder()
        .setUri(uri)
        .setMediaMetadata(metadata)
        .build()
}

fun construirMediaItemNube(
    url: String,
    titulo: String,
    artista: String,
    caratulaUrl: String? = null
): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(titulo)
        .setArtist(artista)
        .apply { if (caratulaUrl != null) setArtworkUri(Uri.parse(caratulaUrl)) }
        .build()

    return MediaItem.Builder()
        .setUri(url)
        .setMediaMetadata(metadata)
        .build()
}

@Composable
fun rememberMediaController(context: Context): MediaController? {
    var controller by remember { mutableStateOf<MediaController?>(null) }
    val scope = rememberCoroutineScope()

    DisposableEffect(context) {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()

        val job = scope.launch {
            controller = future.await()
        }

        onDispose {
            job.cancel()
            controller?.release()
            MediaController.releaseFuture(future)
            controller = null
        }
    }

    return controller
}