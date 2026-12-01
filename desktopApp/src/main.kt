package com.example.inventory_kmp_ktc

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() = application {
    Window(onCloseRequest = ::exitApplication, title = "inventory-kmp-ktc") {
        App()
    }
}
