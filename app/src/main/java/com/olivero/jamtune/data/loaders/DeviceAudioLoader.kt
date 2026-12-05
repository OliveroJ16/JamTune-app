package com.olivero.jamtune.data.loaders

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.olivero.jamtune.data.models.AlbumItem
import com.olivero.jamtune.data.models.ArtistItem
import com.olivero.jamtune.data.models.FolderItem
import com.olivero.jamtune.data.models.SongItem
import java.util.Locale

data class DeviceLibraryData(
    val songs: List<SongItem>,
    val artists: List<ArtistItem>,
    val albums: List<AlbumItem>,
    val folders: List<FolderItem>
)

object DeviceAudioLoader {

    fun load(context: Context): DeviceLibraryData {
        val songs = mutableListOf<SongItem>()
        val folderMap = LinkedHashMap<String, Pair<String, Int>>() // folderKey -> (folderName, count)

        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Audio.Media.RELATIVE_PATH
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val bucketCol = cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            val relPathCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Pista $id"
                val artist = cursor.getString(artistCol)?.takeIf {
                    it.isNotBlank() && it != "<unknown>"
                } ?: "Artista desconocido"
                val album = cursor.getString(albumCol)?.takeIf {
                    it.isNotBlank() && it != "<unknown>"
                } ?: "Álbum desconocido"
                val durationMs = cursor.getLong(durationCol)

                val bucketName = if (bucketCol >= 0) cursor.getString(bucketCol) else null
                val relPath = if (relPathCol >= 0) cursor.getString(relPathCol) else null
                val folderName = bucketName?.takeIf { it.isNotBlank() }
                    ?: relPath?.trim('/')?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                    ?: "Almacenamiento"

                val folderId = "folder_${folderName.lowercase(Locale.ROOT).hashCode()}"
                val currentFolder = folderMap[folderId]
                folderMap[folderId] = folderName to ((currentFolder?.second ?: 0) + 1)

                val uri = ContentUris.withAppendedId(collection, id).toString()

                songs.add(
                    SongItem(
                        id = "local_$id",
                        title = title,
                        artist = artist,
                        album = album,
                        duration = formatDuration(durationMs),
                        folderId = folderId,
                        contentUri = uri
                    )
                )
            }
        }

        val folders = folderMap.map { (id, pair) ->
            FolderItem(id = id, name = pair.first, trackCount = pair.second)
        }

        val artists = songs.groupBy { it.artist }
            .entries
            .mapIndexed { index, (name, list) ->
                ArtistItem(id = "artist_$index", name = name, trackCount = list.size)
            }

        val albums = songs.groupBy { it.album to it.artist }
            .entries
            .mapIndexed { index, (pair, _) ->
                AlbumItem(
                    id = "album_$index",
                    title = pair.first,
                    artist = pair.second,
                    year = ""
                )
            }

        return DeviceLibraryData(
            songs = songs,
            artists = artists,
            albums = albums,
            folders = folders
        )
    }

    private fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }
}