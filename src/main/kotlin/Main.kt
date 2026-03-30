package org.example

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import ui.MusicPlayer

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "Music Player") {
        MusicPlayer()
    }
}
