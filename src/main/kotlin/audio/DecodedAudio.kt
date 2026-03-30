package audio

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.UnsupportedAudioFileException

data class DecodedAudio(
    val pcm: ByteArray,
    val sampleRate: Int,
    val channels: Int,
    val format: String // e.g. "f32le" or "s16le"
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as DecodedAudio

        if (sampleRate != other.sampleRate) return false
        if (channels != other.channels) return false
        if (!pcm.contentEquals(other.pcm)) return false
        if (format != other.format) return false

        return true
    }

    override fun hashCode(): Int {
        var result = sampleRate
        result = 31 * result + channels
        result = 31 * result + pcm.contentHashCode()
        result = 31 * result + format.hashCode()
        return result
    }
}

/**
 * Concrete implementation of the Codek contract using Java Sound conversion.
 */
object JavaSoundCodek : Codek {
    override fun decode(data: ByteArray): DecodedAudio {
        require(data.isNotEmpty()) { "decode() received empty input." }

        try {
            AudioSystem.getAudioInputStream(ByteArrayInputStream(data)).use { sourceStream ->
                val sourceFormat = sourceStream.format
                val sampleRate = if (sourceFormat.sampleRate > 0f) sourceFormat.sampleRate else 44_100f
                val channels = if (sourceFormat.channels > 0) sourceFormat.channels else 2

                val targetFormat = AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    sampleRate,
                    16,
                    channels,
                    channels * 2,
                    sampleRate,
                    false
                )

                val canConvert = AudioSystem.isConversionSupported(targetFormat, sourceFormat)
                val alreadyTarget = sourceFormat.encoding == AudioFormat.Encoding.PCM_SIGNED &&
                        sourceFormat.sampleSizeInBits == 16 &&
                        sourceFormat.channels == channels &&
                        !sourceFormat.isBigEndian

                val pcmStream = when {
                    canConvert -> AudioSystem.getAudioInputStream(targetFormat, sourceStream)
                    alreadyTarget -> sourceStream
                    else -> throw IllegalArgumentException(
                        "Unsupported conversion: ${sourceFormat.encoding} ${sourceFormat.sampleSizeInBits}bit " +
                                "${sourceFormat.channels}ch ${if (sourceFormat.isBigEndian) "be" else "le"}."
                    )
                }

                if (pcmStream !== sourceStream) {
                    pcmStream.use { converted ->
                        return readPcm(converted, targetFormat)
                    }
                }

                return readPcm(sourceStream, targetFormat)
            }
        } catch (e: UnsupportedAudioFileException) {
            throw IllegalArgumentException("Input bytes are not a supported audio format.", e)
        } catch (e: IOException) {
            throw IllegalStateException("I/O error while decoding audio bytes.", e)
        }
    }
}

// Optional compatibility wrapper so existing calls still work: decode(bytes)
fun decode(input: ByteArray): DecodedAudio = JavaSoundCodek.decode(input)

private fun readPcm(
    stream: javax.sound.sampled.AudioInputStream,
    targetFormat: AudioFormat
): DecodedAudio {
    val frameSize = targetFormat.frameSize.takeIf { it > 0 } ?: (targetFormat.channels * 2)
    val buffer = ByteArray((frameSize * 2048).coerceAtLeast(frameSize))
    val out = ByteArrayOutputStream()

    while (true) {
        val read = stream.read(buffer)
        if (read < 0) break
        if (read == 0) continue

        val aligned = read - (read % frameSize)
        if (aligned > 0) out.write(buffer, 0, aligned)
    }

    return DecodedAudio(
        pcm = out.toByteArray(),
        sampleRate = targetFormat.sampleRate.toInt(),
        channels = targetFormat.channels,
        format = "s16le"
    )
}
