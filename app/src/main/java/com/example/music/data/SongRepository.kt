package com.example.music.data

import kotlinx.coroutines.flow.Flow

interface SongRepository {
    fun getAllSongs(): Flow<List<SongEntity>>
    suspend fun getSongById(songId: String): SongEntity?
    suspend fun downloadAndCacheSong(songId: String): Result<SongEntity>
    suspend fun insertSong(song: SongEntity)
}
