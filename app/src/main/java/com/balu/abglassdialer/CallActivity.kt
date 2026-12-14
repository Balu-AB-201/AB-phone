package com.balu.abglassdialer

import android.os.Bundle
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val call by CallState.call.collectAsState()
            val number = call?.details?.handle?.schemeSpecificPart ?: "Call"
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF07111F), Color(0xFF1B3550)))),
                contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(number, color = Color.White, fontSize = 27.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(stateLabel(call?.state), color = Color.White.copy(.65f))
                    Spacer(Modifier.height(70.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(30.dp)) {
                        IconButton(onClick = { DialerInCallService.instance?.setMuted(true) }) {
                            Icon(Icons.Default.Mic, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        IconButton(onClick = { DialerInCallService.instance?.setAudioRoute(android.telecom.CallAudioState.ROUTE_SPEAKER) }) {
                            Icon(Icons.Default.VolumeUp, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                    Spacer(Modifier.height(35.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(35.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (call?.state == Call.STATE_RINGING) {
                            Button(onClick = { call?.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF24B77A))) {
                                Icon(Icons.Default.Call, null); Text(" Answer")
                            }
                        }
                        IconButton(onClick = { call?.disconnect(); finish() }, modifier = Modifier.size(68.dp).background(Color(0xFFE34E5B), CircleShape)) {
                            Icon(Icons.Default.CallEnd, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }
    }
    private fun stateLabel(s: Int?) = when(s) {
        Call.STATE_RINGING -> "Incoming call"
        Call.STATE_DIALING -> "Calling…"
        Call.STATE_ACTIVE -> "Connected"
        Call.STATE_HOLDING -> "On hold"
        else -> "Call"
    }
}
