package audio

fun interface Codek {
    fun decode(data: ByteArray): DecodedAudio
}