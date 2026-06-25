package com.example.music.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val remoteUrl: String,
    val localUri: String?,
    val chordsLyrics: String,
    val isDownloaded: Boolean = false,
    val durationMs: Long = 0L
)
