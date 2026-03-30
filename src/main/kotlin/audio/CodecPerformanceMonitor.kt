package audio

import kotlin.system.measureTimeMillis

/**
 * Performance metrics for a single decode operation.
 */
data class CodecMetrics(
    val codecName: String,
    val decodingTimeMs: Long,
    val inputSizeBytes: Long,
    val outputSizeBytes: Long,
    val sampleRate: Int,
    val channels: Int,
    val format: String
) {
    val decodingSpeedMbps: Double
        get() = if (decodingTimeMs > 0) {
            (inputSizeBytes / 1024.0 / 1024.0) / (decodingTimeMs / 1000.0)
        } else {
            0.0
        }

    val compressionRatio: Double
        get() = if (inputSizeBytes > 0) outputSizeBytes.toDouble() / inputSizeBytes else 0.0

    override fun toString(): String = """
        |Codec: $codecName
        |Decoding Time: ${decodingTimeMs}ms
        |Input Size: ${inputSizeBytes / 1024}KB
        |Output Size: ${outputSizeBytes / 1024}KB
        |Compression Ratio: ${String.format("%.2f", compressionRatio)}x
        |Decoding Speed: ${String.format("%.2f", decodingSpeedMbps)}MB/s
        |Audio Format: $format
        |Sample Rate: $sampleRate Hz
        |Channels: $channels
    """.trimMargin()
}

/**
 * Collects and reports decode performance across runs.
 */
class CodecPerformanceMonitor {
    private val metrics = mutableListOf<CodecMetrics>()

    fun decodeWithMetrics(
        codec: Codek,
        codecName: String,
        audioBytes: ByteArray
    ): Pair<DecodedAudio, CodecMetrics> {
        lateinit var decodedAudio: DecodedAudio
        val timeMs = measureTimeMillis {
            decodedAudio = codec.decode(audioBytes)
        }

        val metric = CodecMetrics(
            codecName = codecName,
            decodingTimeMs = timeMs,
            inputSizeBytes = audioBytes.size.toLong(),
            outputSizeBytes = decodedAudio.pcm.size.toLong(),
            sampleRate = decodedAudio.sampleRate,
            channels = decodedAudio.channels,
            format = decodedAudio.format
        )

        metrics.add(metric)
        return Pair(decodedAudio, metric)
    }

    fun getAllMetrics(): List<CodecMetrics> = metrics.toList()

    fun compareCodecs(audioBytes: ByteArray, codecNames: List<String>): Map<String, CodecMetrics> {
        val results = mutableMapOf<String, CodecMetrics>()
        for (name in codecNames) {
            val codec = CodecFactory.getCodec(name) ?: continue
            try {
                val result = decodeWithMetrics(codec, name, audioBytes)
                results[name] = result.second
            } catch (e: Exception) {
                println("Error decoding with $name: ${e.message}")
            }
        }
        return results
    }

    fun getFastestCodec(): CodecMetrics? = metrics.minByOrNull { it.decodingTimeMs }

    fun getSlowestCodec(): CodecMetrics? = metrics.maxByOrNull { it.decodingTimeMs }

    fun getAverageTimeFor(codecName: String): Long {
        val codecMetrics = metrics.filter { it.codecName == codecName }
        return if (codecMetrics.isNotEmpty()) {
            codecMetrics.map { it.decodingTimeMs }.average().toLong()
        } else {
            0L
        }
    }

    fun clearMetrics() {
        metrics.clear()
    }

    fun printReport() {
        if (metrics.isEmpty()) {
            println("No metrics recorded yet.")
            return
        }

        println("\n=== CODEC PERFORMANCE REPORT ===")
        metrics.forEach { println(it) }
        println("================================\n")
    }
}
