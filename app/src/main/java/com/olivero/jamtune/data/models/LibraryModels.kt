package com.olivero.jamtune.data.models

import androidx.annotation.DrawableRes

enum class MainTab(val title: String) {
    PLAYLISTS("Playlists"),
    SONGS("Canciones"),
    ARTISTS("Artistas"),
    ALBUMS("Álbumes"),
    FOLDERS("Carpetas")
}

data class FolderItem(
    val id: String,
    val name: String,
    val trackCount: Int
)

data class PlaylistItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val songIds: List<String>
)

data class AlbumItem(
    val id: String,
    val title: String,
    val artist: String,
    val year: String
)

data class ArtistItem(
    val id: String,
    val name: String,
    val trackCount: Int
)

data class SongItem(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: String,
    val folderId: String,
    val isFavorite: Boolean = false,
    @DrawableRes val coverResId: Int? = null,
    val contentUri: String? = null
)

object SampleLibraryData {
    val folders = listOf(
        FolderItem(id = "f1", name = "Indie & Chill", trackCount = 3),
        FolderItem(id = "f2", name = "Synth & Night", trackCount = 2)
    )

    val songs = listOf(
        SongItem(
            id = "s1",
            title = "Friends",
            artist = "Vacations",
            album = "Vibes",
            duration = "2:32",
            folderId = "f1",
            isFavorite = true
        ),
        SongItem(
            id = "s2",
            title = "Young",
            artist = "Vacations",
            album = "Vibes",
            duration = "3:14",
            folderId = "f1"
        ),
        SongItem(
            id = "s3",
            title = "505",
            artist = "Arctic Monkeys",
            album = "Favourite Worst Nightmare",
            duration = "4:13",
            folderId = "f1"
        ),
        SongItem(
            id = "s4",
            title = "Nightcall",
            artist = "Kavinsky",
            album = "OutRun",
            duration = "4:18",
            folderId = "f2"
        ),
        SongItem(
            id = "s5",
            title = "After Dark",
            artist = "Mr.Kitty",
            album = "Time",
            duration = "4:17",
            folderId = "f2"
        )
    )

    val playlists = listOf(
        PlaylistItem(
            id = "p1",
            name = "Favoritas de la nube",
            subtitle = "Selección personal",
            songIds = listOf("s1", "s3", "s4")
        ),
        PlaylistItem(
            id = "p2",
            name = "Noche tranquila",
            subtitle = "Para concentrarse",
            songIds = listOf("s1", "s2", "s5")
        )
    )

    val albums = listOf(
        AlbumItem(id = "a1", title = "Vibes", artist = "Vacations", year = "2016"),
        AlbumItem(id = "a2", title = "Favourite Worst Nightmare", artist = "Arctic Monkeys", year = "2007"),
        AlbumItem(id = "a3", title = "OutRun", artist = "Kavinsky", year = "2013"),
        AlbumItem(id = "a4", title = "Time", artist = "Mr.Kitty", year = "2014")
    )

    val artists = listOf(
        ArtistItem(id = "ar1", name = "Vacations", trackCount = 2),
        ArtistItem(id = "ar2", name = "Arctic Monkeys", trackCount = 1),
        ArtistItem(id = "ar3", name = "Kavinsky", trackCount = 1),
        ArtistItem(id = "ar4", name = "Mr.Kitty", trackCount = 1)
    )
}