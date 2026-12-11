package com.aura.island.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class IslandSignal(
    val title: String,
    val detail: String,
    val accent: Long = 0xFF00E5FF,
)

object IslandEventHub {
    private val mutableSignal = MutableStateFlow<IslandSignal?>(null)
    val signal = mutableSignal.asStateFlow()

    fun post(title: String, detail: String, accent: Long = 0xFF00E5FF) {
        mutableSignal.value = IslandSignal(title, detail, accent)
    }

    fun clear() {
        mutableSignal.value = null
    }
}
