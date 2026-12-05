package com.olivero.jamtune.ui.library

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.olivero.jamtune.data.loaders.AlbumArtLoader
import com.olivero.jamtune.data.models.AlbumItem
import com.olivero.jamtune.data.models.ArtistItem
import com.olivero.jamtune.data.models.FolderItem
import com.olivero.jamtune.data.models.MainTab
import com.olivero.jamtune.data.models.PlaylistItem
import com.olivero.jamtune.data.models.SongItem


private val BackgroundDark = Color(0xFF232530)
private val CardSurface = Color(0xFF2C313C)
private val AccentLight = Color(0xFFE6E8EF)
private val MutedText = Color(0xFF9EA4B0)
private val DividerDark = Color(0xFF363A49)

@Composable
fun LibraryScreen(
    playlists: List<PlaylistItem>,
    songs: List<SongItem>,
    artists: List<ArtistItem>,
    albums: List<AlbumItem>,
    folders: List<FolderItem>,
    currentSongId: String?,
    activeSong: SongItem?,
    isPlaying: Boolean,
    hasActiveTrack: Boolean,
    onSongClick: (SongItem) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tabs = MainTab.entries
    // 0 = Playlists, 1 = Canciones, 2 = Artistas, 3 = Álbumes, 4 = Carpetas
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    var selectedPlaylist by remember { mutableStateOf<PlaylistItem?>(null) }
    var selectedArtist by remember { mutableStateOf<ArtistItem?>(null) }
    var selectedAlbum by remember { mutableStateOf<AlbumItem?>(null) }
    var selectedFolder by remember { mutableStateOf<FolderItem?>(null) }

    fun clearDrillDown() {
        selectedPlaylist = null
        selectedArtist = null
        selectedAlbum = null
        selectedFolder = null
    }

    val hasDrillDown = selectedPlaylist != null ||
            selectedArtist != null ||
            selectedAlbum != null ||
            selectedFolder != null

    fun handleBack(): Boolean {
        return if (hasDrillDown) {
            clearDrillDown()
            true
        } else {
            false
        }
    }

    BackHandler(enabled = hasDrillDown) {
        handleBack()
    }

    val currentTab = tabs[selectedTabIndex]
    val drillDownTitle = when {
        selectedPlaylist != null -> selectedPlaylist!!.name
        selectedArtist != null -> selectedArtist!!.name
        selectedAlbum != null -> selectedAlbum!!.title
        selectedFolder != null -> selectedFolder!!.name
        else -> null
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = BackgroundDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Encabezado superior
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasDrillDown) {
                    IconButton(onClick = { handleBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Volver",
                            tint = AccentLight
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Text(
                    text = drillDownTitle ?: "Biblioteca",
                    color = AccentLight,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (hasActiveTrack) {
                    IconButton(onClick = onOpenNowPlaying) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = "Ir al reproductor",
                            tint = AccentLight
                        )
                    }
                }
            }

            // Pestañas en el orden: Playlists, Canciones, Artistas, Álbumes, Carpetas
            if (!hasDrillDown) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    edgePadding = 16.dp,
                    containerColor = BackgroundDark,
                    contentColor = AccentLight,
                    indicator = { tabPositions ->
                        if (selectedTabIndex < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                                height = 3.dp,
                                color = AccentLight
                            )
                        }
                    },
                    divider = {
                        HorizontalDivider(color = DividerDark, thickness = 1.dp)
                    }
                ) {
                    tabs.forEachIndexed { index, tab ->
                        val isSelected = index == selectedTabIndex
                        Tab(
                            selected = isSelected,
                            onClick = {
                                clearDrillDown()
                                selectedTabIndex = index
                            },
                            selectedContentColor = AccentLight,
                            unselectedContentColor = MutedText,
                            text = {
                                Text(
                                    text = tab.title,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            // Contenido de la pestaña o sublista activa
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    selectedPlaylist != null -> {
                        val playlistSongs = songs.filter { it.id in selectedPlaylist!!.songIds }
                        items(playlistSongs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                isSelected = song.id == currentSongId,
                                onClick = { onSongClick(song) }
                            )
                        }
                    }

                    selectedArtist != null -> {
                        val artistSongs = songs.filter { it.artist == selectedArtist!!.name }
                        items(artistSongs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                isSelected = song.id == currentSongId,
                                onClick = { onSongClick(song) }
                            )
                        }
                    }

                    selectedAlbum != null -> {
                        val albumSongs = songs.filter { it.album == selectedAlbum!!.title }
                        items(albumSongs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                isSelected = song.id == currentSongId,
                                onClick = { onSongClick(song) }
                            )
                        }
                    }

                    selectedFolder != null -> {
                        val folderSongs = songs.filter { it.folderId == selectedFolder!!.id }
                        items(folderSongs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                isSelected = song.id == currentSongId,
                                onClick = { onSongClick(song) }
                            )
                        }
                    }

                    currentTab == MainTab.PLAYLISTS -> {
                        items(playlists, key = { it.id }) { playlist ->
                            CategoryRow(
                                title = playlist.name,
                                subtitle = "${playlist.songIds.size} pistas · ${playlist.subtitle}",
                                icon = Icons.Rounded.LibraryMusic,
                                onClick = { selectedPlaylist = playlist }
                            )
                        }
                    }

                    currentTab == MainTab.SONGS -> {
                        items(songs, key = { it.id }) { song ->
                            SongRow(
                                song = song,
                                isSelected = song.id == currentSongId,
                                onClick = { onSongClick(song) }
                            )
                        }
                    }

                    currentTab == MainTab.ARTISTS -> {
                        items(artists, key = { it.id }) { artist ->
                            CategoryRow(
                                title = artist.name,
                                subtitle = "${artist.trackCount} pistas",
                                icon = Icons.Rounded.Person,
                                onClick = { selectedArtist = artist }
                            )
                        }
                    }

                    currentTab == MainTab.ALBUMS -> {
                        items(albums, key = { it.id }) { album ->
                            CategoryRow(
                                title = album.title,
                                subtitle = "${album.artist} · ${album.year}",
                                icon = Icons.Rounded.Album,
                                onClick = { selectedAlbum = album }
                            )
                        }
                    }

                    currentTab == MainTab.FOLDERS -> {
                        items(folders, key = { it.id }) { folder ->
                            CategoryRow(
                                title = folder.name,
                                subtitle = "${folder.trackCount} pistas",
                                icon = Icons.Rounded.Folder,
                                onClick = { selectedFolder = folder }
                            )
                        }
                    }
                }
            }

            // Mini reproductor inferior fijo cuando hay una canción activa
            if (activeSong != null) {
                MiniPlayerBar(
                    song = activeSong,
                    isPlaying = isPlaying,
                    onTogglePlayPause = onTogglePlayPause,
                    onOpenNowPlaying = onOpenNowPlaying
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    song: SongItem,
    isPlaying: Boolean,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var albumBitmap by remember(song.contentUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(song.contentUri) {
        albumBitmap = AlbumArtLoader.loadBitmap(context, song.contentUri)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(CardSurface)
            .clickable(onClick = onOpenNowPlaying)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(BackgroundDark),
            contentAlignment = Alignment.Center
        ) {
            when {
                albumBitmap != null -> {
                    Image(
                        bitmap = albumBitmap!!.asImageBitmap(),
                        contentDescription = "Portada de ${song.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                song.coverResId != null -> {
                    Image(
                        painter = painterResource(id = song.coverResId),
                        contentDescription = "Portada de ${song.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = AccentLight
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = AccentLight,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist,
                color = MutedText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onTogglePlayPause) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pausar" else "Reproducir",
                tint = AccentLight,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun CategoryRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(BackgroundDark),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AccentLight
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AccentLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = MutedText,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MutedText
        )
    }
}

@Composable
private fun SongRow(
    song: SongItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var albumBitmap by remember(song.contentUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(song.contentUri) {
        albumBitmap = AlbumArtLoader.loadBitmap(context, song.contentUri)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) CardSurface else CardSurface.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(BackgroundDark),
            contentAlignment = Alignment.Center
        ) {
            when {
                albumBitmap != null -> {
                    Image(
                        bitmap = albumBitmap!!.asImageBitmap(),
                        contentDescription = "Portada de ${song.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                song.coverResId != null -> {
                    Image(
                        painter = painterResource(id = song.coverResId),
                        contentDescription = "Portada de ${song.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = if (isSelected) AccentLight else MutedText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                color = AccentLight,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${song.artist} · ${song.album}",
                color = MutedText,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = song.duration,
            color = MutedText,
            fontSize = 13.sp
        )
    }
}