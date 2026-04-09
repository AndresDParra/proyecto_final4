// src/main/kotlin/audio/SoundPlayer.kt
package audio
import support.FileManagerOpener
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter
import java.io.File

class SoundPlayer {

    fun reproducirMusica(decodificador: Codek) {
        FileManagerOpener.openDirectory(System.getProperty("user.home"))
        println("buscando musica")
    }

    /**
     * Opens a file chooser dialog and returns the selected audio file path,
     * or null if user cancels.
     *
     * IMPORTANT: Call this from a click handler or background thread,
     * NOT directly from a @Composable function.
     */
    fun seleccionarArchivo(): String? {
        val chooser = JFileChooser(System.getProperty("user.home"))  // Use home directory as default
        chooser.fileSelectionMode = JFileChooser.FILES_ONLY
        chooser.dialogTitle = "Seleccionar archivo de audio"

        // Optional: restrict to audio formats
        val audioFilter = FileNameExtensionFilter(
            "Archivos de audio (MP3, WAV, FLAC, OGG)",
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

    /**
     * Select a file and decode it immediately.
     *
     * IMPORTANT: Call this from a click handler or background thread,
     * NOT directly from a @Composable function.
     */
    fun seleccionarYDecodificar(decodificador: Codek): DecodedAudio? {
        val filePath = seleccionarArchivo() ?: return null
        println("Archivo seleccionado: $filePath")

        return try {
            val bytes = File(filePath).readBytes()
            decodificador.decode(bytes)
        } catch (e: Exception) {
            println("Error al decodificar: ${e.message}")
            null
        }
    }

    /**
     * Compose-safe wrapper: call seleccionarYDecodificar on a background thread
     * and invoke callback with result (or null on cancel).
     */
    fun seleccionarYDecodificarAsync(
        decodificador: Codek,
        onResult: (DecodedAudio?) -> Unit
    ) {
        Thread {
            val decoded = seleccionarYDecodificar(decodificador)
            onResult(decoded)
        }.start()
    }
}