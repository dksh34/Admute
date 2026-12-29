package com.example.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MuteBeatApp

class MuteActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context ?: return
        if (intent?.action == ACTION_UNMUTE_NOW) {
            val app = ctx.applicationContext as? MuteBeatApp ?: return
            app.container.coordinator.forceUnmuteNow(logEvent = true)
        }
    }

    companion object {
        const val ACTION_UNMUTE_NOW = "com.aistudio.mutebeat.ACTION_UNMUTE_NOW"
    }
}
