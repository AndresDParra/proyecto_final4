package ui

// src/main/kotlin/audio/AudioLibraries.kt

import com.sun.jna.Library
import com.sun.jna.Native
import com.sun.jna.Pointer

// 1. Set the path FIRST, before any Native.load() call
object AudioLibraries {

    init {
        System.setProperty("jna.library.path", "/opt/homebrew/lib")
    }

    // 2. Load each library once
    val mpg123: Mpg123 by lazy { Native.load("mpg123", Mpg123::class.java) }
    val lame: Lame by lazy { Native.load("mp3lame", Lame::class.java) }
}

// 3. Your interfaces in the same file or separate files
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