// src/main/kotlin/ui/Libraries.kt
package ui

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import java.io.File

// 1. Set the path FIRST, before any Native.load() call
object AudioLibraries {

    init {
    // Determine the location of the libraries according to the operating system
        val nativeLibPath = determineNativeLibraryPath()
        if (nativeLibPath != null) {
            System.setProperty("jna.library.path", nativeLibPath)
        }
    }

    private fun determineNativeLibraryPath(): String? {
        return when {
            
        // If plaform is Mac, check if Homebrew is installed in the standard location
             
            
            Platform.isMac() -> {
               val homebrewPath = "/opt/homebrew/lib"
                if (File(homebrewPath).exists()) homebrewPath else null
            }

            // If platform is Linux, check standard paths
            
            Platform.isLinux() -> {
                val standardPaths = listOf("/usr/lib", "/usr/local/lib", "/lib")
                standardPaths.find { File("$it/libmpg123.so").exists() }
            }

            // If plaform is Windows, check standard paths

            Platform.isWindows() -> {
                val standardPaths = listOf("./", "C:/Program Files/", "C:/Program Files (x86)/")
                standardPaths.find { File("$it/libmpg123.dll").exists() }
            }
            else -> null
        }
    }

    val mpg123: Mpg123? by lazy {
        try {
            Native.load("mpg123", Mpg123::class.java)
        } catch (e: UnsatisfiedLinkError) {
            println("No se pudo cargar la biblioteca mpg123: ${e.message}")
            null
        }
    }
    
    val lame: Lame? by lazy {
        try {
            Native.load("mp3lame", Lame::class.java)
        } catch (e: UnsatisfiedLinkError) {
            println("No se pudo cargar la biblioteca mp3lame: ${e.message}")
            null
        }
    }
}

interface Mpg123 : Library {
    fun mpg123_init(): Int
    fun mpg123_new(decoder: String?, error: IntArray?): Pointer
    // ...
}

interface Lame : Library {
    fun lame_init(): Pointer
    fun lame_init_params(handle: Pointer): Int
    // ...
}