package com.example.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.MuteBeatApp
import com.example.data.TrackSnapshot

class SpotifyBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context ?: return
        val action = intent?.action ?: return
        val app = ctx.applicationContext as? MuteBeatApp ?: return
        val coordinator = app.container.coordinator

        when (action) {
            ACTION_METADATA_CHANGED -> {
                val track = intent.getStringExtra("track").orEmpty()
                val artist = intent.getStringExtra("artist").orEmpty()
                val album = intent.getStringExtra("album").orEmpty()
                val lengthMs = intent.getIntExtra("length", 0).toLong()
                val isPlaying = intent.getBooleanExtra("playing", true)
                coordinator.handleTrackSnapshot(
                    TrackSnapshot(
                        packageName = "com.spotify.music",
                        title = track,
                        artist = artist,
                        album = album,
                        durationMs = lengthMs,
                        isPlaying = isPlaying,
                        source = "Device Broadcast"
                    )
                )
            }

            ACTION_PLAYBACK_STATE_CHANGED -> {
                val isPlaying = intent.getBooleanExtra("playing", true)
                val last = coordinator.snapshot.value.lastTrack
                if (last != null) {
                    coordinator.handleTrackSnapshot(
                        last.copy(
                            isPlaying = isPlaying,
                            source = "Device Broadcast",
                            timestampMs = System.currentTimeMillis()
                        )
                    )
                }
            }
        }
    }

    companion object {
        const val ACTION_METADATA_CHANGED = "com.spotify.music.metadatachanged"
        const val ACTION_PLAYBACK_STATE_CHANGED = "com.spotify.music.playbackstatechanged"
    }
}
