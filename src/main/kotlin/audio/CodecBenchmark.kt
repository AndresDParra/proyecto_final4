package audio

import java.io.File

/**
 * Benchmarking tool to compare codec performance on different audio files
 */
class CodecBenchmark {
    private val monitor = CodecPerformanceMonitor()

    /**
     * Benchmark a single codec on a single file
     */
    fun benchmarkCodec(
        filePath: String,
        codecName: String,
        runs: Int = 1
    ): CodecMetrics? {
        val file = File(filePath)
        if (!file.exists()) {
            println("File not found: $filePath")
            return null
        }

        val codec = CodecFactory.getCodec(codecName) ?: run {
            println("Codec not found: $codecName")
            return null
        }

        val audioBytes = file.readBytes()
        var lastMetric: CodecMetrics? = null

        repeat(runs) {
            try {
                val result = monitor.decodeWithMetrics(codec, codecName, audioBytes)
                lastMetric = result.second
                println("Run ${it + 1}/$runs: ${result.second.decodingTimeMs}ms")
            } catch (e: Exception) {
                println("Error on run ${it + 1}: ${e.message}")
                return null
            }
        }

        return lastMetric
    }

    /**
     * Benchmark all available codecs on a file
     */
    fun benchmarkAll(filePath: String, runs: Int = 1): Map<String, List<CodecMetrics>> {
        val file = File(filePath)
        if (!file.exists()) {
            println("File not found: $filePath")
            return emptyMap()
        }

        val audioBytes = file.readBytes()
        val results = mutableMapOf<String, MutableList<CodecMetrics>>()

        for (codecName in CodecFactory.getAvailableCodecs()) {
            val codec = CodecFactory.getCodec(codecName) ?: continue
            val metricsList = mutableListOf<CodecMetrics>()

            repeat(runs) {
                try {
                    val result = monitor.decodeWithMetrics(codec, codecName, audioBytes)
                    metricsList.add(result.second)
                    println("$codecName - Run ${it + 1}/$runs: ${result.second.decodingTimeMs}ms")
                } catch (e: Exception) {
                    println("Error with $codecName on run ${it + 1}: ${e.message}")
                }
            }

            if (metricsList.isNotEmpty()) {
                results[codecName] = metricsList
            }
        }

        return results
    }

    /**
     * Compare codecs on multiple files
     */
    fun compareOnFiles(filePaths: List<String>, runs: Int = 1): Map<String, Map<String, List<CodecMetrics>>> {
        val results = mutableMapOf<String, Map<String, List<CodecMetrics>>>()

        for (filePath in filePaths) {
            println("\nBenchmarking: $filePath")
            results[filePath] = benchmarkAll(filePath, runs)
        }

        return results
    }

    /**
     * Print a comprehensive benchmark report
     */
    fun printBenchmarkReport(codecComparison: Map<String, List<CodecMetrics>>) {
        println("\n" + "=".repeat(80))
        println("CODEC BENCHMARK REPORT")
        println("=".repeat(80))

        for ((codecName, metrics) in codecComparison) {
            if (metrics.isEmpty()) continue

            val avgTime = metrics.map { it.decodingTimeMs }.average()
            val minTime = metrics.minOf { it.decodingTimeMs }
            val maxTime = metrics.maxOf { it.decodingTimeMs }
            val firstMetric = metrics.first()

            println("\n$codecName:")
            println("  Average Time: ${String.format("%.2f", avgTime)}ms")
            println("  Min Time: ${minTime}ms")
            println("  Max Time: ${maxTime}ms")
            println("  Decoding Speed: ${String.format("%.2f", firstMetric.decodingSpeedMbps)}MB/s")
            println("  Compression Ratio: ${String.format("%.2f", firstMetric.compressionRatio)}x")
            println("  Input Size: ${firstMetric.inputSizeBytes / 1024}KB")
            println("  Output Size: ${firstMetric.outputSizeBytes / 1024}KB")
        }

        println("\n" + "=".repeat(80))

        // Find the fastest codec
        val avgTimes = codecComparison.mapValues { (_, metrics) ->
            metrics.map { it.decodingTimeMs }.average()
        }
        val fastestCodec = avgTimes.minByOrNull { it.value }
        if (fastestCodec != null) {
            println("Fastest Codec: ${fastestCodec.key} (${String.format("%.2f", fastestCodec.value)}ms avg)")
        }

        println("=".repeat(80) + "\n")
    }

    /**
     * Get the performance monitor for accessing raw metrics
     */
    fun getMonitor(): CodecPerformanceMonitor = monitor
}

