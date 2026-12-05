package com.olivero.jamtune.data.loaders

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AlbumArtLoader {
    private val maxCacheBytes = ((Runtime.getRuntime().maxMemory() / 1024) / 8)
        .coerceAtLeast(1024)
        .toInt()

    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount / 1024
        }
    }

    suspend fun loadBitmap(context: Context, contentUri: String?): Bitmap? {
        if (contentUri.isNullOrBlank()) return null

        bitmapCache.get(contentUri)?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        return withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(contentUri))
                val artBytes = retriever.embeddedPicture
                val decoded = if (artBytes != null) {
                    BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size)
                } else {
                    null
                }
                if (decoded != null) {
                    bitmapCache.put(contentUri, decoded)
                }
                decoded
            } catch (_: Exception) {
                null
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
    }
}