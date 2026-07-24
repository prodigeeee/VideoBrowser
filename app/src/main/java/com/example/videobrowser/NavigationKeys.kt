package com.example.videobrowser

import kotlinx.serialization.Serializable
import androidx.navigation3.runtime.NavKey
import com.example.videobrowser.data.MediaFile

@Serializable data object Browser  : NavKey
@Serializable data object Settings : NavKey

/** Passed as a transient destination — not persisted to back-stack DB */
data class VideoPlayer(
    val playlist: List<MediaFile>,
    val startIndex: Int = 0,
)
