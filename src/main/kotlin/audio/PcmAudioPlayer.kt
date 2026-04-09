// src/main/kotlin/audio/PcmAudioPlayer.kt
package audio

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine
import javax.sound.sampled.FloatControl

/**
 * Improved PCM player for DecodedAudio with volume control and better performance.
 * Supports load, play/resume, pause, stop, seek, volume control and playback metrics.
 */
class PcmAudioPlayer {
    @Volatile
    private var isPaused: Boolean = false

    @Volatile
    private var isStopped: Boolean = false

    private val pauseLock = Object()
    private var playbackThread: Thread? = null

    @Volatile
    private var currentAudio: DecodedAudio? = null

    @Volatile
    private var currentOffset: Int = 0

    private var line: SourceDataLine? = null
    private var frameSize: Int = 4
    
    // Volume controller
    private var volume: Float = 1.0f
    private var volumeControl: FloatControl? = null

    fun load(audio: DecodedAudio) {
        stop()
        currentAudio = audio
        currentOffset = 0
    }

    fun playOrResume() {
        val audio = currentAudio ?: return

        if (playbackThread?.isAlive == true) {
            isPaused = false
            synchronized(pauseLock) {
                pauseLock.notifyAll()
            }
            return
        }

        val format = AudioFormat(
            audio.sampleRate.toFloat(),
            16,
            audio.channels,
            true,
            false
        )
        frameSize = format.frameSize.coerceAtLeast(1)

        isStopped = false
        isPaused = false

        playbackThread = Thread {
            var localLine: SourceDataLine? = null
            try {
                val info = DataLine.Info(SourceDataLine::class.java, format)
                localLine = AudioSystem.getLine(info) as SourceDataLine
                localLine.open(format)
                
                if (localLine.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    volumeControl = localLine.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                    updateVolume()
                }
                
                localLine.start()
                line = localLine

                val bytes = audio.pcm
                val chunkSize = 8192 
                
                val buffer = ByteArray(chunkSize)

                while (!isStopped && currentOffset < bytes.size) {
                    if (isPaused) {
                        synchronized(pauseLock) {
                            while (isPaused && !isStopped) {
                                pauseLock.wait(100)
                            }
                        }
                    }
                    if (isStopped) break

                    val remaining = bytes.size - currentOffset
                    val writeLen = minOf(chunkSize, remaining)
                    
                    System.arraycopy(bytes, currentOffset, buffer, 0, writeLen)
                    
                    val written = localLine.write(buffer, 0, writeLen)
                    if (written > 0) {
                        currentOffset += written
                    }
                }

                localLine.drain()
            } catch (e: Exception) {
                println("Error during playback: ${e.message}")
            } finally {
                try {
                    localLine?.stop()
                    localLine?.close()
                } catch (_: Exception) {
                }
                line = null
            }
        }.apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY 
            start()
        }
    }

    fun pause() {
        isPaused = true
    }

    fun stop() {
        isStopped = true
        isPaused = false
        synchronized(pauseLock) {
            pauseLock.notifyAll()
        }

        try {
            playbackThread?.join(200)
        } catch (_: InterruptedException) {
        }
        playbackThread = null

        try {
            line?.stop()
            line?.close()
        } catch (_: Exception) {
        }
        line = null
    }

    fun release() {
        stop()
        currentAudio = null
        currentOffset = 0
    }

    fun getDurationMs(): Long {
        val audio = currentAudio ?: return 0L
        val bytesPerSecond = audio.sampleRate * audio.channels * 2
        if (bytesPerSecond <= 0) return 0L
        return (audio.pcm.size.toLong() * 1000L) / bytesPerSecond
    }

    fun getPositionMs(): Long {
        val audio = currentAudio ?: return 0L
        val bytesPerSecond = audio.sampleRate * audio.channels * 2
        if (bytesPerSecond <= 0) return 0L
        return (currentOffset.toLong() * 1000L) / bytesPerSecond
    }

    fun getProgress(): Float {
        val audio = currentAudio ?: return 0f
        if (audio.pcm.isEmpty()) return 0f
        return (currentOffset.toFloat() / audio.pcm.size.toFloat()).coerceIn(0f, 1f)
    }

    fun seekToProgress(progress: Float) {
        val audio = currentAudio ?: return
        val clamped = progress.coerceIn(0f, 1f)
        val target = (audio.pcm.size * clamped).toInt()
        val aligned = target - (target % frameSize.coerceAtLeast(1))
        currentOffset = aligned.coerceIn(0, audio.pcm.size)
        try {
            line?.flush()
        } catch (_: Exception) {
        }
    }

    fun isFinished(): Boolean {
        val audio = currentAudio ?: return false
        return currentOffset >= audio.pcm.size
    }
    
    // Volume managment
    fun setVolume(volume: Float) {
        this.volume = volume.coerceIn(0f, 1f) 
        updateVolume()
    }
    
    fun getVolume(): Float = volume
    
    private fun updateVolume() {
        volumeControl?.let { control ->
            val min = control.minimum
            val max = control.maximum
            val gain = min + (max - min) * volume
            control.value = gain
        }
    }
}