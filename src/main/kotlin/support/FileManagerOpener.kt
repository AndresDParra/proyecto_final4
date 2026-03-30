package support
import java.awt.Desktop
import java.io.File

object FileManagerOpener {

    fun openDirectory(path: String) {
        val dir = File(path)

        require(dir.exists()) { "Path does not exist: $path" }
        require(dir.isDirectory) { "Path is not a directory: $path" }

        // 1) Preferred: Java Desktop API
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Desktop.getDesktop().open(dir)
            return
        }

        // 2) Fallback: OS commands
        val os = System.getProperty("os.name").lowercase()
        val command = when {
            os.contains("mac") -> listOf("open", dir.absolutePath)
            os.contains("win") -> listOf("explorer", dir.absolutePath)
            else -> listOf("xdg-open", dir.absolutePath) // Linux
        }

        ProcessBuilder(command).start()
    }
}
