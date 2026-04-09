// src/main/kotlin/audio/ImplementacionAvCodec.kt
package audio

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import java.io.File

// ---- libavformat — handle the files ----
interface AvFormat : Library {
    fun avformat_open_input(
        ctx: PointerByReference,
        url: String,
        fmt: Pointer?,
        options: Pointer?
    ): Int

    fun avformat_find_stream_info(ctx: Pointer, options: Pointer?): Int
    fun avformat_close_input(ctx: PointerByReference)
    fun av_read_frame(ctx: Pointer, packet: Pointer): Int
}

// ---- libavcodec — decodes the data ----
interface AvCodec : Library {
    fun avcodec_find_decoder(id: Int): Pointer
    fun avcodec_alloc_context3(codec: Pointer): Pointer
    fun avcodec_open2(ctx: Pointer, codec: Pointer, options: Pointer?): Int
    fun avcodec_send_packet(ctx: Pointer, packet: Pointer): Int
    fun avcodec_receive_frame(ctx: Pointer, frame: Pointer): Int
    fun avcodec_free_context(ctx: PointerByReference)
    fun av_packet_alloc(): Pointer
    fun av_packet_free(pkt: PointerByReference)
    fun av_packet_unref(pkt: Pointer)
}

// ---- libavutil — utility and structure ----
interface AvUtil : Library {
    fun av_frame_alloc(): Pointer
    fun av_frame_free(frame: PointerByReference)
    fun av_frame_unref(frame: Pointer)
    fun av_samples_get_buffer_size(
        linesize: IntByReference?,
        channels: Int,
        samples: Int,
        format: Int,
        align: Int
    ): Int
}

object FFmpegDecoder {

    init {
        // Dynamically set the native library path
        val nativeLibPath = determineNativeLibraryPath()
        if (nativeLibPath != null) {
            System.setProperty("jna.library.path", nativeLibPath)
        }
    }

    private fun determineNativeLibraryPath(): String? {
        return when {
            Platform.isMac() -> {
                val homebrewPaths = listOf("/opt/homebrew/lib", "/usr/local/lib")
                homebrewPaths.find { File("$it/libavformat.dylib").exists() }
            }
            Platform.isLinux() -> {
                val linuxPaths = listOf("/usr/lib", "/usr/local/lib", "/usr/lib/x86_64-linux-gnu")
                linuxPaths.find { File("$it/libavformat.so").exists() }
            }
            Platform.isWindows() -> {
                val winPaths = listOf("./", "C:/ffmpeg/lib/")
                winPaths.find { File("$it/avformat.dll").exists() }
            }
            else -> null
        }
    }

    // Handle possible fails
    val avFormat: AvFormat? by lazy { 
        try {
            Native.load("avformat", AvFormat::class.java)
        } catch (e: UnsatisfiedLinkError) {
            println("No se pudo cargar avformat: ${e.message}")
            null
        }
    }
    
    val avCodec: AvCodec? by lazy { 
        try {
            Native.load("avcodec", AvCodec::class.java)
        } catch (e: UnsatisfiedLinkError) {
            println("No se pudo cargar avcodec: ${e.message}")
            null
        }
    }
    
    val avUtil: AvUtil? by lazy { 
        try {
            Native.load("avutil", AvUtil::class.java)
        } catch (e: UnsatisfiedLinkError) {
            println("No se pudo cargar avutil: ${e.message}")
            null
        }
    }

    /**
     * Accept compressed bytes (Codek contract), decode through FFmpeg by using a temp file.
     */
    fun decode(data: ByteArray): ByteArray {
        require(data.isNotEmpty()) { "decode() received empty input." }

        // Verifiy if library is accesible
        val formatLib = avFormat ?: throw IllegalStateException("FFmpeg libraries not available")
        val codecLib = avCodec ?: throw IllegalStateException("FFmpeg libraries not available")
        val utilLib = avUtil ?: throw IllegalStateException("FFmpeg libraries not available")

        val tempInput = File.createTempFile("ffmpeg-input-", ".bin")
        return try {
            tempInput.writeBytes(data)
            decodeFromPath(tempInput.absolutePath, formatLib, codecLib, utilLib)
        } finally {
            tempInput.delete()
        }
    }

    private fun decodeFromPath(
        filePath: String, 
        avFormat: AvFormat, 
        avCodec: AvCodec, 
        avUtil: AvUtil
    ): ByteArray {
        val outputBuffer = mutableListOf<Byte>()

        // Open temp file
        val fmtCtxRef = PointerByReference()
        avFormat.avformat_open_input(fmtCtxRef, filePath, null, null)
        val fmtCtx = fmtCtxRef.value ?: throw RuntimeException("Could not open input")

        // Read info from stream
        avFormat.avformat_find_stream_info(fmtCtx, null)

        // Find MP3 decoder
        val codec = avCodec.avcodec_find_decoder(86017) // ID codec for MP3
        val codecCtx = avCodec.avcodec_alloc_context3(codec)
        avCodec.avcodec_open2(codecCtx, codec, null)

        // Create data containers
        val packet = avCodec.av_packet_alloc()
        val frame = avUtil.av_frame_alloc()

        // Decoding loop
        var result: Int
        do {
            result = avFormat.av_read_frame(fmtCtx, packet)
            if (result >= 0) {
                avCodec.avcodec_send_packet(codecCtx, packet)

                var frameResult: Int
                do {
                    frameResult = avCodec.avcodec_receive_frame(codecCtx, frame)
                    if (frameResult >= 0) {
                        val sizeRef = IntByReference()
                        val size = avUtil.av_samples_get_buffer_size(sizeRef, 2, 1024, 8, 1)
                        if (size > 0) {
                            outputBuffer.addAll(ByteArray(size).toList())
                        }
                        avUtil.av_frame_unref(frame)
                    }
                } while (frameResult >= 0)

                avCodec.av_packet_unref(packet)
            }
        } while (result >= 0)

        // Clean memory
        val packetRef = PointerByReference(packet)
        val frameRef = PointerByReference(frame)
        avCodec.av_packet_free(packetRef)
        avUtil.av_frame_free(frameRef)
        avFormat.avformat_close_input(fmtCtxRef)

        return outputBuffer.toByteArray()
    }
}