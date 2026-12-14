package com.balu.abglassdialer

import android.content.Intent
import android.telecom.Call
import android.telecom.InCallService

class DialerInCallService : InCallService() {
    companion object {
        @Volatile var instance: DialerInCallService? = null
            private set
    }

    private var current: Call? = null
    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            CallState.update(call)
            if (state == Call.STATE_DISCONNECTED) CallState.update(null)
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        current = call
        call.registerCallback(callback)
        CallState.update(call)
        val intent = Intent(this, CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        runCatching { startActivity(intent) }
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        if (current == call) current = null
        CallState.update(current)
        super.onCallRemoved(call)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }
}
