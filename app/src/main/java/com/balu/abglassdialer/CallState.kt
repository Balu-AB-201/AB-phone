package com.balu.abglassdialer

import android.telecom.Call
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveCall(
    val number: String,
    val state: Int,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false
)

object CallState {
    private val _call = MutableStateFlow<Call?>(null)
    val call = _call.asStateFlow()
    fun update(value: Call?) { _call.value = value }
}
