package com.example.music.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

class SongRepositoryImpl(
    private val songDao: SongDao,
    private val context: Context,
    private val okHttpClient: OkHttpClient = OkHttpClient()
) : SongRepository {

    override fun getAllSongs(): Flow<List<SongEntity>> = songDao.getAllSongs()

    override suspend fun getSongById(songId: String): SongEntity? = songDao.getSongById(songId)

    override suspend fun insertSong(song: SongEntity) = songDao.insertSong(song)

    override suspend fun downloadAndCacheSong(songId: String): Result<SongEntity> = withContext(Dispatchers.IO) {
        val song = songDao.getSongById(songId) ?: return@withContext Result.failure(Exception("Song not found in DB"))

        // If already downloaded and file exists, return success
        if (song.isDownloaded && song.localUri != null) {
            val file = File(song.localUri)
            if (file.exists()) {
                return@withContext Result.success(song)
            }
        }

        val request = Request.Builder()
            .url(song.remoteUrl)
            .build()

        // Create internal directory under filesDir (not cacheDir) to prevent auto-deletion by OS
        val audioDir = File(context.filesDir, "audio_cache").apply { mkdirs() }
        val destFile = File(audioDir, "${songId}.mp3")

        try {
            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("Failed to download: HTTP ${response.code}"))
            }

            val body = response.body ?: return@withContext Result.failure(Exception("Empty body response"))

            // Stream response bytes to persistent storage
            body.byteStream().use { inputStream ->
                destFile.outputStream().use { outputStream ->
                    val buffer = ByteArray(8 * 1024)
                    var bytesRead: Int
                    while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                        outputStream.write(buffer, 0, bytesRead)
                    }
                }
            }

            val updatedSong = song.copy(
                localUri = destFile.absolutePath,
                isDownloaded = true
            )
            songDao.updateSong(updatedSong)
            Result.success(updatedSong)
        } catch (e: Exception) {
            // Delete partial file on failure to maintain file system cleanliness
            if (destFile.exists()) {
                destFile.delete()
            }
            Result.failure(e)
        }
    }
}
