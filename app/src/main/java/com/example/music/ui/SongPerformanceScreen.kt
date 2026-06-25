package com.example.music.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.music.data.SongEntity
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.foundation.MutatePriority

data class ChordOccurrence(val chord: String, val charOffset: Int)
data class LyricLine(val lyricText: String, val chords: List<ChordOccurrence>)

/**
 * Parses raw text containing chords inside brackets (e.g. "Every[C]thing is [G]awesome")
 * into structured LyricLine elements with character offsets.
 */
fun parseChordsLyrics(text: String): List<LyricLine> {
    return text.lines().map { line ->
        val chords = mutableListOf<ChordOccurrence>()
        val cleanLyricsBuilder = StringBuilder()
        
        var i = 0
        while (i < line.length) {
            val char = line[i]
            if (char == '[') {
                val endBracket = line.indexOf(']', i)
                if (endBracket != -1) {
                    val chordName = line.substring(i + 1, endBracket)
                    chords.add(ChordOccurrence(chordName, cleanLyricsBuilder.length))
                    i = endBracket + 1
                    continue
                }
            }
            cleanLyricsBuilder.append(char)
            i++
        }
        LyricLine(
            lyricText = cleanLyricsBuilder.toString(),
            chords = chords
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongPerformanceScreen(
    viewModel: SongViewModel,
    modifier: Modifier = Modifier
) {
    val songs by viewModel.songs.collectAsState()
    var selectedSong by remember { mutableStateOf<SongEntity?>(null) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFF0F0F12) // Dark midnight background
    ) {
        AnimatedVisibility(
            visible = selectedSong == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SongList(
                songs = songs,
                onSongSelect = { song ->
                    selectedSong = song
                    viewModel.playSong(song)
                },
                downloadingMap = viewModel.downloadingMap,
                onDownload = { viewModel.downloadSong(it) }
            )
        }

        AnimatedVisibility(
            visible = selectedSong != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            selectedSong?.let { song ->
                // Refresh local song data (e.g. update downloaded status)
                val currentSong = songs.find { it.id == song.id } ?: song
                PerformanceSheet(
                    song = currentSong,
                    viewModel = viewModel,
                    onBack = {
                        selectedSong = null
                    }
                )
            }
        }
    }
}

@Composable
fun SongList(
    songs: List<SongEntity>,
    onSongSelect: (SongEntity) -> Unit,
    downloadingMap: Map<String, Boolean>,
    onDownload: (SongEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text(
            text = "Guitar Chord Companion",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFC107) // Gold accent
            ),
            modifier = Modifier.padding(bottom = 24.dp)
        )
        
        Text(
            text = "Select a song to perform:",
            style = MaterialTheme.typography.bodyLarge.copy(color = Color(0xFFB0B0B5)),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(songs) { _, song ->
                SongItem(
                    song = song,
                    onClick = { onSongSelect(song) },
                    isDownloading = downloadingMap[song.id] == true,
                    onDownload = { onDownload(song) }
                )
            }
        }
    }
}

@Composable
fun SongItem(
    song: SongEntity,
    onClick: () -> Unit,
    isDownloading: Boolean,
    onDownload: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play",
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(32.dp)
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF8E8E93))
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (song.isDownloaded) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Cached Offline",
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(24.dp)
                )
            } else {
                IconButton(
                    onClick = onDownload,
                    enabled = !isDownloading
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color(0xFFFFC107),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.FavoriteBorder,
                            contentDescription = "Download to Offline Caching",
                            tint = Color(0xFF8E8E93)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PerformanceSheet(
    song: SongEntity,
    viewModel: SongViewModel,
    onBack: () -> Unit
) {
    val parsedLines = remember(song.chordsLyrics) { parseChordsLyrics(song.chordsLyrics) }
    val lazyListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    
    // Auto-scroll Speed state
    var scrollSpeedPx by remember { mutableStateOf(50f) } // Pixels per second
    var isScrolling by remember { mutableStateOf(false) }
    
    // Coroutine layout loop for smooth, frame-synchronized auto-scroll
    LaunchedEffect(isScrolling, scrollSpeedPx) {
        if (isScrolling && scrollSpeedPx > 0f) {
            lazyListState.scroll(scrollPriority = MutatePriority.Default) {
                var lastTimeNanos = System.nanoTime()
                while (isActive) {
                    withFrameNanos { frameTimeNanos ->
                        val elapsedSeconds = (frameTimeNanos - lastTimeNanos) / 1_000_000_000f
                        val deltaPixels = scrollSpeedPx * elapsedSeconds
                        lastTimeNanos = frameTimeNanos
                        
                        scrollBy(deltaPixels)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Navigation header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, start = 12.dp, end = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodyMedium.copy(color = Color(0xFF8E8E93))
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (song.isDownloaded) {
                Text(
                    text = "Offline Mode Enabled",
                    style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFF4CAF50)),
                    modifier = Modifier
                        .background(Color(0xFF1E3A1E), shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Control Cockpit Panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A22)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Audio Player Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.togglePlayPause() }
                    ) {
                        Icon(
                            imageVector = if (viewModel.isPlaying) Icons.Default.Menu else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause Audio",
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = formatTime(viewModel.currentPositionMs),
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                    )

                    Slider(
                        value = viewModel.playbackProgress,
                        onValueChange = { viewModel.seekTo(it) },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            activeTrackColor = Color(0xFFFFC107),
                            thumbColor = Color(0xFFFFC107)
                        )
                    )

                    Text(
                        text = formatTime(viewModel.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                    )
                }

                Divider(color = Color(0xFF2A2A35), modifier = Modifier.padding(vertical = 8.dp))

                // Auto Scroll Controller Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Play/Pause AutoScroll Button
                    Button(
                        onClick = { isScrolling = !isScrolling },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isScrolling) Color(0xFFE53935) else Color(0xFFFFC107),
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isScrolling) Icons.Default.Close else Icons.Default.KeyboardArrowDown,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isScrolling) "Pause Scroll" else "Auto Scroll",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Reset Scroll Button
                    IconButton(
                        onClick = {
                            isScrolling = false
                            coroutineScope.launch {
                                lazyListState.animateScrollToItem(0)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Scroll",
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Speed display
                    Text(
                        text = "${scrollSpeedPx.toInt()} px/s",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFC107)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Scroll Speed:",
                        style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFF8E8E93))
                    )
                    Slider(
                        value = scrollSpeedPx,
                        onValueChange = { scrollSpeedPx = it },
                        valueRange = 10f..300f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            activeTrackColor = Color(0xFF8E8E93),
                            thumbColor = Color.White
                        )
                    )
                }
            }
        }

        // Chords & Lyrics Display sheet
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(horizontal = 24.dp)
        ) {
            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(top = 16.dp, bottom = 200.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(parsedLines) { _, lyricLine ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        ChordLine(line = lyricLine)
                    }
                }
            }
        }
    }
}

@Composable
fun ChordLine(
    line: LyricLine,
    modifier: Modifier = Modifier,
    chordStyle: TextStyle = TextStyle(
        color = Color(0xFFFFC107), // Golden amber for strong stage visibility
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        fontFamily = FontFamily.Monospace
    ),
    lyricStyle: TextStyle = TextStyle(
        color = Color(0xFFE5E5EA), // Soft off-white
        fontSize = 17.sp,
        fontFamily = FontFamily.SansSerif
    )
) {
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Layout(
        content = {
            // Syllable lyrics, must not wrap to maintain horizontal alignment
            Text(
                text = line.lyricText,
                style = lyricStyle,
                onTextLayout = { textLayoutResult = it },
                softWrap = false
            )
            // Individual chord items
            line.chords.forEach { chordOcc ->
                Text(
                    text = chordOcc.chord,
                    style = chordStyle
                )
            }
        },
        modifier = modifier
    ) { measurables, constraints ->
        val lyricMeasurable = measurables.first()
        val chordMeasurables = measurables.drop(1)

        val lyricPlaceable = lyricMeasurable.measure(constraints)
        val chordPlaceables = chordMeasurables.map { 
            it.measure(constraints.copy(minWidth = 0, minHeight = 0)) 
        }

        val layoutResult = textLayoutResult

        // Get height of chord line
        val chordHeight = if (line.chords.isNotEmpty()) {
            chordPlaceables.maxOfOrNull { it.height } ?: 0
        } else {
            0
        }

        val spacing = if (chordHeight > 0) 4.dp.roundToPx() else 0
        val totalHeight = lyricPlaceable.height + chordHeight + spacing

        var lastRight = 0
        val chordPositionsX = IntArray(chordPlaceables.size)

        if (layoutResult != null) {
            line.chords.forEachIndexed { index, chordOcc ->
                val placeable = chordPlaceables[index]
                val offset = chordOcc.charOffset.coerceIn(0, line.lyricText.length)
                
                // Get precise pixel position of start character
                val rawX = try {
                    layoutResult.getHorizontalPosition(offset, true).toInt()
                } catch (e: Exception) {
                    0
                }
                
                // Collision prevention: resolve overlaps by shifting chords to the right
                val resolvedX = maxOf(rawX, lastRight)
                chordPositionsX[index] = resolvedX
                
                // Enforce 10px spacing buffer between chords
                lastRight = resolvedX + placeable.width + 10.dp.roundToPx()
            }
        }

        val totalWidth = maxOf(lyricPlaceable.width, lastRight)

        layout(totalWidth, totalHeight) {
            // Place lyrics at the bottom
            lyricPlaceable.place(0, chordHeight + spacing)

            // Place chords at the top using resolved horizontal coordinates
            if (layoutResult != null) {
                chordPlaceables.forEachIndexed { index, placeable ->
                    val x = chordPositionsX[index]
                    placeable.place(x, 0)
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val seconds = (ms / 1000) % 60
    val minutes = (ms / (1000 * 60)) % 60
    return String.format("%02d:%02d", minutes, seconds)
}
