package ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val pageTop = Color(0xFF151515)
    val pageBottom = Color(0xFF0D0D0D)
    val cardColor = Color(0xFF1E1E1E)
    val softText = Color(0xFFB3B3B3)
    val accent = Color(0xFF7C4DFF)

    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var songTitle by remember { mutableStateOf("Song Title") }
    var artistName by remember { mutableStateOf("Artist Name") }
    var selectedPath by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf("Ready") }
    var isLoaded by remember { mutableStateOf(false) }
    var durationMs by remember { mutableStateOf(0L) }
    var positionMs by remember { mutableStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }

    val playback = remember { PcmAudioPlayer() }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        onDispose {
            playback.release()
        }
    }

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
            delay(120)
        }
    }

    MaterialTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(pageTop, pageBottom)))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                backgroundColor = cardColor,
                elevation = 12.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Now Playing",
                        color = softText,
                        fontSize = 13.sp,
                        letterSpacing = 0.5.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(accent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = songTitle,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = artistName, color = softText, fontSize = 14.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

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
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = Color(0xFF3A3A3A)
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = formatTime(positionMs), color = softText, fontSize = 12.sp)
                        Text(text = formatTime(durationMs), color = softText, fontSize = 12.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            statusText = "Previous track is not implemented yet"
                            isPlaying = false
                            playback.pause()
                        }) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = {
                                if (!isLoaded) {
                                    statusText = "Load and decode a file first"
                                    return@Button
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
                            modifier = Modifier.size(54.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(backgroundColor = accent)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(onClick = {
                            statusText = "Next track is not implemented yet"
                            isPlaying = false
                            playback.pause()
                        }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val filePath = selectAudioFilePath()
                            if (filePath == null) {
                                statusText = "No file selected"
                                return@Button
                            }

                            selectedPath = filePath
                            songTitle = File(filePath).nameWithoutExtension
                            artistName = filePath
                            statusText = "Decoding..."
                            isPlaying = false
                            isLoaded = false
                            progress = 0f
                            positionMs = 0L
                            durationMs = 0L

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
                                            null
                                        }
                                    } catch (e: Exception) {
                                        e.message ?: "Unknown decode error"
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
                                    statusText = "Failed to decode: $decodeResult"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(backgroundColor = Color(0xFF2A2A2A))
                    ) {
                        Text("Load Audio File", color = Color.White)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = statusText, color = softText, fontSize = 12.sp)

                    if (selectedPath != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Selected: ${File(selectedPath ?: "").name}",
                            color = softText,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

private fun selectAudioFilePath(): String? {
    val chooser = JFileChooser(System.getProperty("user.home"))
    chooser.dialogTitle = "Select audio file"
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

private fun formatTime(totalMs: Long): String {
    if (totalMs <= 0L) return "00:00"
    val totalSeconds = totalMs / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}
