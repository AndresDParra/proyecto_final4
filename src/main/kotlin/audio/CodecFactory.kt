// src/main/kotlin/audio/CodecFactory.kt
package audio

/**
 * Factory for creating and managing different codec implementations.
 * Allows switching between codecs and selecting the best one for specific use cases.
 */
object CodecFactory {
    private val availableCodecs = mutableMapOf<String, Codek>()

    init {
        // Register default codecs - verificar disponibilidad
        registerCodec("JavaSound", JavaSoundCodek)
        
        // Solo registrar FFmpeg si las bibliotecas están disponibles
        try {
            FFmpegDecoder.avFormat // Intentar acceder a la biblioteca
            registerCodec("FFmpeg", FFmpegCodec)
            println("FFmpeg codec registrado correctamente")
        } catch (e: Exception) {
            println("FFmpeg no disponible: ${e.message}")
        }
    }

    /**
     * Register a new codec implementation
     */
    fun registerCodec(name: String, codec: Codek) {
        availableCodecs[name] = codec
        println("Codec registrado: $name")
    }

    /**
     * Get a codec by name
     */
    fun getCodec(name: String): Codek? = availableCodecs[name]

    private val compressedFormats = setOf("mp3", "m4a", "aac", "flac", "ogg")

    enum class RoutingPolicy {
        STABLE_JAVASOUND,
        FFMPEG_PREFERRED
    }

    @Volatile
    private var routingPolicy: RoutingPolicy = RoutingPolicy.STABLE_JAVASOUND

    /**
     * Set the routing policy for codec selection
     */
    fun setRoutingPolicy(policy: RoutingPolicy) {
        routingPolicy = policy
    }

    /**
     * Get the current routing policy
     */
    fun getRoutingPolicy(): RoutingPolicy = routingPolicy

    /**
     * JavaSound is currently the reliable production codec.
     */
    fun getDefault(): Codek = availableCodecs["JavaSound"] ?: JavaSoundCodek

    /**
     * Get all available codec names
     */
    fun getAvailableCodecs(): List<String> = availableCodecs.keys.toList()

    /**
     * Picks a codec based on active policy. FFmpeg mode uses JavaSound as fallback.
     */
    fun getCodecForFormat(fileExtension: String): Codek {
        val ext = fileExtension.lowercase()
        val defaultCodec = getDefault()

        if (routingPolicy == RoutingPolicy.STABLE_JAVASOUND) {
            return defaultCodec
        }

        if (routingPolicy == RoutingPolicy.FFMPEG_PREFERRED && ext in compressedFormats) {
            val ffmpeg = availableCodecs["FFmpeg"]
            return if (ffmpeg != null) {
                Codek { data ->
                    try {
                        ffmpeg.decode(data)
                    } catch (_: Exception) {
                        defaultCodec.decode(data)
                    }
                }
            } else {
                defaultCodec
            }
        }

        return defaultCodec
    }
}