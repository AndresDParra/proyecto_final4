// src/main/kotlin/audio/FFmpegCodec.kt
package audio

/**
 * FFmpeg codec implementation wrapper.
 * Delegates byte decoding to FFmpegDecoder.
 */
object FFmpegCodec : Codek {
    override fun decode(data: ByteArray): DecodedAudio {
        require(data.isNotEmpty()) { "decode() received empty input." }

        return try {
            val audioBytes = FFmpegDecoder.decode(data)
            DecodedAudio(
                pcm = audioBytes,
                sampleRate = 44100,
                channels = 2,
                format = "s16le"
            )
        } catch (e: Exception) {
            // If FFmpeg fails, use JavaSound for fallback
            println("FFmpeg decoding failed: ${e.message}, falling back to JavaSound")
            JavaSoundCodek.decode(data)
        }
    }
}