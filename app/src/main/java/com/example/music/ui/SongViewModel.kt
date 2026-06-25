package com.example.music.ui

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.music.data.SongEntity
import com.example.music.data.SongRepository
import com.example.music.playback.MusicPlaybackService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SongViewModel(
    private val repository: SongRepository,
    private val context: Context
) : ViewModel() {

    val songs: StateFlow<List<SongEntity>> = repository.getAllSongs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var currentPlayingSong by mutableStateOf<SongEntity?>(null)
        private set

    var isPlaying by mutableStateOf(false)
        private set

    var playbackProgress by mutableStateOf(0f)
        private set

    var currentPositionMs by mutableStateOf(0L)
        private set

    var durationMs by mutableStateOf(0L)
        private set

    var downloadingMap by mutableStateOf<Map<String, Boolean>>(emptyMap())
        private set

    private var mediaController: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    init {
        seedDatabaseIfNeeded()
        initializeController()
    }

    private fun seedDatabaseIfNeeded() {
        viewModelScope.launch {
            val existing = repository.getAllSongs().first()
            if (existing.isEmpty()) {
                val seedSongs = listOf(
                    SongEntity(
                        id = "hotel_california",
                        title = "Hotel California",
                        artist = "Eagles",
                        remoteUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
                        localUri = null,
                        chordsLyrics = """
                            [Bm]Intro: Bm - F# - A - E - G - D - Em - F#
                            
                            On a [Bm]dark desert highway, [F#]cool wind in my hair
                            [A]Warm smell of colitas, [E]rising up through the air
                            [G]Up ahead in the distance, I [D]saw a shimmering light
                            [Em]My head grew heavy and my sight grew dim, I [F#]had to stop for the night
                            
                            There she [Bm]stood in the doorway, I [F#]heard the mission bell
                            And I [A]was thinking to myself: "This could be [E]heaven or this could be hell"
                            [G]Then she lit up a candle, and she [D]showed me the way
                            [Em]There were voices down the corridor, I [F#]thought I heard them say:
                            
                            "Welcome to the Hotel Cali[G]fornia!
                            Such a [D]lovely place, such a [F#]lovely face [Bm]
                            Plenty of room at the Hotel Cali[G]fornia!
                            Any [D]time of year, you can [Em]find it here [F#]"
                        """.trimIndent(),
                        isDownloaded = false,
                        durationMs = 372000L
                    ),
                    SongEntity(
                        id = "imagine",
                        title = "Imagine",
                        artist = "John Lennon",
                        remoteUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
                        localUri = null,
                        chordsLyrics = """
                            [C]Intro: C - Cmaj7 - F - C - Cmaj7 - F
                            
                            Im[C]agine there's [Cmaj7]no hea[F]ven
                            [C]It's easy if [Cmaj7]you try[F]
                            [C]No hell [Cmaj7]below [F]us
                            [C]Above us [Cmaj7]only sky[F]
                            
                            Im[F]agine [Am]all the peo[Dm]ple [F]
                            [G]Living for to[G7]day
                            
                            Im[C]agine there's [Cmaj7]no coun[F]tries
                            [C]It's not hard [Cmaj7]to do [F]
                            [C]Nothing to [Cmaj7]kill or die [F]for
                            [C]And no re[Cmaj7]ligion [F]too
                            
                            Im[F]agine [Am]all the peo[Dm]ple [F]
                            [G]Living life in [G7]peace... You...
                            
                            [F]You may [G]say I'm a [C]dreamer [Cmaj7] [E] [E7]
                            [F]But I'm [G]not the only [C]one [Cmaj7] [E] [E7]
                            [F]I hope some [G]day you'll [C]join us [Cmaj7] [E] [E7]
                            [F]And the [G]world will [C]be as one
                        """.trimIndent(),
                        isDownloaded = false,
                        durationMs = 183000L
                    ),
                    SongEntity(
                        id = "everything_is_awesome",
                        title = "Everything Is Awesome",
                        artist = "Tegan & Sara",
                        remoteUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
                        localUri = null,
                        chordsLyrics = """
                            [C]Intro: C - G - F - G
                            
                            Every[C]thing is [G]awesome!
                            Every[F]thing is cool when you're [G]part of a team
                            Every[C]thing is [G]awesome
                            [F]Living out a [G]dream
                            
                            [C]Three, two, one, go!
                            [C]Have you heard the news? Everyone's [G]talking
                            Life is good when you're [F]part of a crew
                            [C]Side-by-side, doing what we [G]love to do
                            Working together, a [F]dream come true!
                            
                            Every[C]thing is [G]awesome!
                            Every[F]thing is cool when you're [G]part of a team
                            Every[C]thing is [G]awesome
                            [F]Living out a [G]dream
                        """.trimIndent(),
                        isDownloaded = false,
                        durationMs = 163000L
                    )
                )
                seedSongs.forEach { repository.insertSong(it) }
            }
        }
    }

    private fun initializeController() {
        val sessionToken = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            try {
                val controller = controllerFuture?.get() ?: return@addListener
                mediaController = controller
                setupControllerListener(controller)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, MoreExecutors.directExecutor())
    }

    private fun setupControllerListener(controller: MediaController) {
        isPlaying = controller.isPlaying
        durationMs = controller.duration.coerceAtLeast(0L)
        currentPositionMs = controller.currentPosition
        
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingChanged: Boolean) {
                isPlaying = isPlayingChanged
            }

            override fun onEvents(player: Player, events: Player.Events) {
                if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                    val mediaId = player.currentMediaItem?.mediaId
                    currentPlayingSong = songs.value.find { it.id == mediaId }
                }
                if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) || events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED)) {
                    isPlaying = player.isPlaying
                    durationMs = player.duration.coerceAtLeast(0L)
                }
            }
        })

        // Periodically poll position
        viewModelScope.launch {
            while (true) {
                if (controller.isPlaying) {
                    currentPositionMs = controller.currentPosition
                    durationMs = controller.duration.coerceAtLeast(0L)
                    playbackProgress = if (durationMs > 0) currentPositionMs.toFloat() / durationMs else 0f
                }
                kotlinx.coroutines.delay(250)
            }
        }
    }

    fun playSong(song: SongEntity) {
        val controller = mediaController ?: return
        currentPlayingSong = song
        
        val mediaUri = if (song.isDownloaded && song.localUri != null) {
            song.localUri
        } else {
            song.remoteUrl
        }

        val mediaItem = MediaItem.Builder()
            .setMediaId(song.id)
            .setUri(mediaUri)
            .build()

        controller.setMediaItem(mediaItem)
        controller.prepare()
        controller.play()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun seekTo(progress: Float) {
        val controller = mediaController ?: return
        val targetMs = (progress * durationMs).toLong()
        controller.seekTo(targetMs)
        currentPositionMs = targetMs
        playbackProgress = progress
    }

    fun downloadSong(song: SongEntity) {
        viewModelScope.launch {
            downloadingMap = downloadingMap + (song.id to true)
            val result = repository.downloadAndCacheSong(song.id)
            downloadingMap = downloadingMap + (song.id to false)
            
            result.onSuccess { updatedSong ->
                if (currentPlayingSong?.id == song.id) {
                    currentPlayingSong = updatedSong
                }
            }.onFailure {
                it.printStackTrace()
            }
        }
    }

    override fun onCleared() {
        controllerFuture?.let {
            MediaController.releaseFuture(it)
        }
        super.onCleared()
    }
}

class SongViewModelFactory(
    private val repository: SongRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SongViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SongViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
