// src/main/kotlin/ui/MusicPlayer.kt
package ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import audio.CodecFactory
import audio.PcmAudioPlayer
import java.io.File
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MusicPlayer() {
    // UI Color Palette
    val primaryDark = Color(0xFF121212)
    val secondaryDark = Color(0xFF1E1E1E)
    val accentPurple = Color(0xFFBB86FC)
    val accentBlue = Color(0xFF03DAC6)
    val textPrimary = Color(0xFFFFFFFF)
    val textSecondary = Color(0xFFB3B3B3)
    val progressBar = Color(0xFF535353)

    // State Management
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var volume by remember { mutableStateOf(0.7f) } 
    var songTitle by remember { mutableStateOf("Song Title") }
    var artistName by remember { mutableStateOf("Artist") }
    var albumName by remember { mutableStateOf("Album") }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf("Ready to play") }
    var isLoaded by remember { mutableStateOf(false) }
    var durationMs by remember { mutableStateOf(0L) }
    var positionMs by remember { mutableStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var isVolumeChanging by remember { mutableStateOf(false) }
    var shuffleMode by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(false) }

    val playback = remember { PcmAudioPlayer() }
    val scope = rememberCoroutineScope()

    // Animation logic for the vinyl disk
    val totalRotations = 60f
    val diskRotation by animateFloatAsState(
        targetValue = progress * totalRotations * 360f,
        label = "disk rotation"
    )

    // Apply volume updates when the slider changes
    LaunchedEffect(volume) {
        if (!isVolumeChanging) {
            playback.setVolume(volume)
        }
    }

    // Cleanup resources when the Composable is disposed
    DisposableEffect(Unit) {
        onDispose {
            playback.release()
        }
    }

    // Playback monitoring loop
    LaunchedEffect(isLoaded, isPlaying) {
        while (true) {
            if (isLoaded) {
                if (!isSeeking) {
                    progress = playback.getProgress()
                }
                positionMs = playback.getPositionMs()
                durationMs = playback.getDurationMs()

                if (isPlaying && playback.isFinished()) {
                    isPlaying = false
                    statusText = "Finished"
                }
            }
            delay(100) 
        }
    }

    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0F0F0F), // Very dark black
                            Color(0xFF1A1A2E), // Deep dark blue
                            Color(0xFF16213E)  // Dark navy blue
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()   
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header section
                Text(
                    text = "Now Playing",
                    color = accentPurple,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                )

                // Song Information Section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                ) {
                    // Rotating Vinyl Disk UI
                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .rotate(diskRotation),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(120.dp)) {
                            val center = Offset(size.width / 2, size.height / 2)
                            val radius = size.minDimension / 2
                            
                            // Draw outer disk ring
                            drawCircle(
                                color = accentPurple.copy(alpha = 0.3f),
                                radius = radius,
                                center = center,
                                style = Stroke(width = 3.dp.toPx())
                            )
                            
                            // Draw radial lines for vinyl effect
                            for (i in 0..35) {
                                val angle = i * 10f * Math.PI.toFloat() / 180f
                                val startX = center.x + (radius * 0.7f) * kotlin.math.cos(angle)
                                val startY = center.y + (radius * 0.7f) * kotlin.math.sin(angle)
                                val endX = center.x + radius * kotlin.math.cos(angle)
                                val endY = center.y + radius * kotlin.math.sin(angle)
                                
                                drawLine(
                                    color = accentPurple.copy(alpha = 0.2f),
                                    start = Offset(startX, startY),
                                    end = Offset(endX, endY),
                                    strokeWidth = 1.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            
                            // Disk center point
                            drawCircle(
                                color = accentPurple,
                                radius = 10.dp.toPx(),
                                center = center
                            )
                        }
                        
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    // Text Metadata
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = songTitle,
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = artistName,
                            color = accentBlue,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = albumName,
                            color = textSecondary,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Progress Bar Section
                Column {
                    Slider(
                        value = progress,
                        onValueChange = {
                            progress = it
                            isSeeking = true
                        },
                        onValueChangeFinished = {
                            if (isLoaded) {
                                playback.seekToProgress(progress)
                                positionMs = playback.getPositionMs()
                            }
                            isSeeking = false
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = accentPurple,
                            activeTrackColor = accentPurple,
                            inactiveTrackColor = progressBar
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatTime(positionMs),
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = formatTime(durationMs),
                            color = textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Playback Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { shuffleMode = !shuffleMode },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle mode",
                            tint = if (shuffleMode) accentPurple else textSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = { 
                            statusText = "Rewind not yet implemented"
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = "Rewind",
                            tint = textPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    // Main Play/Pause Button
                    IconButton(
                        onClick = {
                            if (!isLoaded) {
                                statusText = "Load a file first"
                                return@IconButton
                            }

                            isPlaying = !isPlaying
                            if (isPlaying) {
                                playback.playOrResume()
                                statusText = "Playing"
                            } else {
                                playback.pause()
                                statusText = "Paused"
                            }
                        },
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(accentPurple)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.Black,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    IconButton(
                        onClick = { 
                            statusText = "Forward not yet implemented"
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = "Forward",
                            tint = textPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    IconButton(
                        onClick = { repeatMode = !repeatMode },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Repeat mode",
                            tint = if (repeatMode) accentPurple else textSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Volume Control Section
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeDown,
                        contentDescription = "Volume down",
                        tint = textSecondary,
                        modifier = Modifier.size(24.dp)
                    )

                    Slider(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        value = volume,
                        onValueChange = { newValue ->
                            volume = newValue
                            playback.setVolume(newValue) // Immediate volume adjustment
                        },
                        onValueChangeFinished = {
                            // Optional action when drag ends
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = accentPurple,
                            activeTrackColor = accentPurple,
                            inactiveTrackColor = progressBar
                        )
                    )

                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = "Volume up",
                        tint = textSecondary,
                        modifier = Modifier.size(24.dp)
                    )

                    Text(
                        text = "${(volume * 100).toInt()}%",
                        color = textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // File Selection Button
                Button(
                    onClick = {
                        val filePath = selectAudioFilePath()
                        if (filePath == null) {
                            statusText = "No file selected"
                            return@Button
                        }

                        selectedPath = filePath
                        songTitle = File(filePath).nameWithoutExtension
                        artistName = "Unknown Artist"
                        albumName = "Unknown Album"
                        statusText = "Decoding..."
                        isPlaying = false
                        isLoaded = false
                        progress = 0f
                        positionMs = 0L
                        durationMs = 0L
                        volume = 0.7f // Default volume

                        scope.launch {
                            val decodeResult = withContext(Dispatchers.IO) {
                                try {
                                    val file = File(filePath)
                                    val bytes = file.readBytes()
                                    val codec = CodecFactory.getCodecForFormat(file.extension)
                                    val decoded = codec.decode(bytes)
                                    if (decoded.pcm.isEmpty()) {
                                        "Decoded audio is empty"
                                    } else {
                                        playback.load(decoded)
                                        playback.setVolume(volume)
                                        null
                                    }
                                } catch (e: Exception) {
                                    e.message ?: "Unknown decoding error"
                                }
                            }

                            if (decodeResult == null) {
                                isLoaded = true
                                durationMs = playback.getDurationMs()
                                positionMs = 0L
                                progress = 0f
                                statusText = "Loaded. Press Play."
                            } else {
                                isLoaded = false
                                statusText = "Error: $decodeResult"
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = accentPurple,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Select Audio File",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Footer Status Message
                Text(
                    text = statusText,
                    color = textSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (selectedPath != null) {
                    Text(
                        text = "Loaded: ${File(selectedPath ?: "").name}",
                        color = accentBlue,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Triggers the JFileChooser dialog to select an audio file
 */
private fun selectAudioFilePath(): String? {
    val chooser = JFileChooser(System.getProperty("user.home"))
    chooser.dialogTitle = "Select Audio File"
    chooser.fileSelectionMode = JFileChooser.FILES_ONLY

    val audioFilter = FileNameExtensionFilter(
        "Audio Files (MP3, WAV, FLAC, OGG, M4A, AAC)",
        "mp3", "wav", "flac", "ogg", "m4a", "aac"
    )
    chooser.addChoosableFileFilter(audioFilter)
    chooser.fileFilter = audioFilter

    val result = chooser.showOpenDialog(null)
    return if (result == JFileChooser.APPROVE_OPTION) {
        chooser.selectedFile.absolutePath
    } else {
        null
    }
}

/**
 * Formats millisecond duration into a readable M:SS string
 */
private fun formatTime(totalMs: Long): String {
    if (totalMs <= 0L) return "0:00"
    val totalSeconds = totalMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}