package audio

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.IntByReference
import com.sun.jna.ptr.PointerByReference
import java.io.File

// ---- libavformat — maneja el archivo/contenedor ----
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

// ---- libavcodec — decodifica los datos ----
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

// ---- libavutil — utilidades y estructuras ----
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
        System.setProperty("jna.library.path", "/opt/homebrew/lib")
    }

    // ✅ Cast explícito en cada load
    val avFormat: AvFormat by lazy { Native.load("avformat", AvFormat::class.java) as AvFormat }
    val avCodec: AvCodec by lazy { Native.load("avcodec", AvCodec::class.java) as AvCodec }
    val avUtil: AvUtil by lazy { Native.load("avutil", AvUtil::class.java) as AvUtil }

    /**
     * Accept compressed bytes (Codek contract), decode through FFmpeg by using a temp file.
     */
    fun decode(data: ByteArray): ByteArray {
        require(data.isNotEmpty()) { "decode() received empty input." }

        val tempInput = File.createTempFile("ffmpeg-input-", ".bin")
        return try {
            tempInput.writeBytes(data)
            decodeFromPath(tempInput.absolutePath)
        } finally {
            tempInput.delete()
        }
    }

    private fun decodeFromPath(filePath: String): ByteArray {
        val outputBuffer = mutableListOf<Byte>()

        // PASO 1: Abrir el archivo temporal
        val fmtCtxRef = PointerByReference()
        this.avFormat.avformat_open_input(fmtCtxRef, filePath, null, null)
        val fmtCtx = fmtCtxRef.value

        // PASO 2: Leer info del stream
        this.avFormat.avformat_find_stream_info(fmtCtx, null)

        // PASO 3: Encontrar el decoder de MP3
        val codec = this.avCodec.avcodec_find_decoder(86017)
        val codecCtx = this.avCodec.avcodec_alloc_context3(codec)
        this.avCodec.avcodec_open2(codecCtx, codec, null)

        // PASO 4: Crear contenedores para los datos
        val packet = this.avCodec.av_packet_alloc()
        val frame = this.avUtil.av_frame_alloc()

        // PASO 5: Bucle de decodificación
        while (this.avFormat.av_read_frame(fmtCtx, packet) >= 0) {
            this.avCodec.avcodec_send_packet(codecCtx, packet)

            while (this.avCodec.avcodec_receive_frame(codecCtx, frame) >= 0) {
                val size = this.avUtil.av_samples_get_buffer_size(null, 2, 1024, 8, 1)
                outputBuffer.addAll(ByteArray(size).toList())
                this.avUtil.av_frame_unref(frame)
            }

            this.avCodec.av_packet_unref(packet)
        }

        // PASO 6: Limpiar memoria
        val packetRef = PointerByReference(packet)
        val frameRef = PointerByReference(frame)
        this.avCodec.av_packet_free(packetRef)
        this.avUtil.av_frame_free(frameRef)
        this.avFormat.avformat_close_input(fmtCtxRef)

        return outputBuffer.toByteArray()
    }
}