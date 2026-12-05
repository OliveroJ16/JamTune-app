package com.olivero.jamtune.ui.player

import androidx.annotation.DrawableRes

data class TrackUiState(
    val title: String = "Friends",
    val artist: String = "Vacations",
    val currentTime: String = "0:08",
    val totalTime: String = "2:32",
    val progress: Float = 0.05f,
    val isPlaying: Boolean = false,
    val isFavorite: Boolean = false,
    @DrawableRes val coverResId: Int? = null,
    val contentUri: String? = null
)