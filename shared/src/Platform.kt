package com.example.inventory_kmp_ktc

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
