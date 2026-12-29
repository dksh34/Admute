package com.example.engine

import android.app.Notification
import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.MuteBeatApp
import com.example.data.MediaSourceApp
import com.example.data.TrackSnapshot

class SpotifyAdListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private val trackedControllers = mutableMapOf<String, MediaController>()

    private val coordinator by lazy {
        (application as MuteBeatApp).container.coordinator
    }

    private val activeSessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            syncControllers(controllers)
        }

    private val controllerCallbacks = mutableMapOf<String, MediaController.Callback>()

    override fun onListenerConnected() {
        super.onListenerConnected()
        coordinator.onListenerConnectionChanged(true)
        registerMediaSessionMonitoring()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        unregisterMediaSessionMonitoring()
        detachAllControllers()
        coordinator.onListenerConnectionChanged(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        if (!AdDetector.isSupportedPackage(posted.packageName)) return
        val sourceApp = AdDetector.detectSourceApp(posted.packageName) ?: return

        val extras = posted.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        val controller = trackedControllers[posted.packageName]
        val controllerMeta = controller?.metadata
        if (controllerMeta != null) {
            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            val metaTitle = controllerMeta.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            val metaArtist = controllerMeta.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
            val metaAlbum = controllerMeta.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
            val durationMs = controllerMeta.getLong(MediaMetadata.METADATA_KEY_DURATION)

            coordinator.handleTrackSnapshot(
                TrackSnapshot(
                    packageName = posted.packageName,
                    title = metaTitle.ifBlank { title },
                    artist = metaArtist.ifBlank { text },
                    album = metaAlbum,
                    subText = subText,
                    extraText = text,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    source = "Notification + MediaSession",
                    sourceApp = sourceApp
                )
            )
            return
        }

        if (title.isNotBlank() || text.isNotBlank()) {
            coordinator.handleTrackSnapshot(
                TrackSnapshot(
                    packageName = posted.packageName,
                    title = title,
                    artist = text,
                    album = "",
                    subText = subText,
                    extraText = text,
                    durationMs = 0L,
                    isPlaying = true,
                    source = "Notification",
                    sourceApp = sourceApp
                )
            )
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val removed = sbn ?: return
        if (AdDetector.isSupportedPackage(removed.packageName)) {
            val sourceApp = AdDetector.detectSourceApp(removed.packageName)
            coordinator.onSourceAppRemoved(sourceApp)
        }
    }

    override fun onDestroy() {
        unregisterMediaSessionMonitoring()
        detachAllControllers()
        super.onDestroy()
    }

    private fun registerMediaSessionMonitoring() {
        runCatching {
            val manager = getSystemService(MediaSessionManager::class.java) ?: return
            mediaSessionManager = manager
            val component = ComponentName(this, SpotifyAdListenerService::class.java)
            manager.addOnActiveSessionsChangedListener(activeSessionsListener, component)
            syncControllers(manager.getActiveSessions(component))
        }
    }

    private fun unregisterMediaSessionMonitoring() {
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
        }
    }

    private fun syncControllers(controllers: List<MediaController>?) {
        val supported = controllers
            ?.filter { AdDetector.isSupportedPackage(it.packageName) }
            .orEmpty()

        val activePackages = supported.map { it.packageName }.toSet()

        // Detach controllers whose package disappeared
        val toRemove = trackedControllers.keys.filter { it !in activePackages }
        for (pkg in toRemove) {
            detachController(pkg)
        }

        // Attach or update active controllers
        for (controller in supported) {
            val pkg = controller.packageName
            val existing = trackedControllers[pkg]
            if (existing?.sessionToken == controller.sessionToken) continue

            detachController(pkg)
            val callback = object : MediaController.Callback() {
                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    if (metadata != null) {
                        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                        emitFromMetadata(pkg, metadata, isPlaying)
                    }
                }

                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    val metadata = controller.metadata
                    val isPlaying = state?.state == PlaybackState.STATE_PLAYING
                    if (isPlaying) {
                        coordinator.setActiveMediaController(controller)
                    }
                    if (metadata != null) {
                        emitFromMetadata(pkg, metadata, isPlaying)
                    }
                }

                override fun onSessionDestroyed() {
                    detachController(pkg)
                    coordinator.onSourceAppRemoved(AdDetector.detectSourceApp(pkg))
                }
            }

            trackedControllers[pkg] = controller
            controllerCallbacks[pkg] = callback
            controller.registerCallback(callback)

            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            if (isPlaying || trackedControllers.size == 1) {
                coordinator.setActiveMediaController(controller)
            }

            controller.metadata?.let { meta ->
                emitFromMetadata(pkg, meta, isPlaying)
            }
        }
    }

    private fun detachController(pkg: String) {
        val controller = trackedControllers.remove(pkg)
        val callback = controllerCallbacks.remove(pkg)
        if (controller != null && callback != null) {
            runCatching { controller.unregisterCallback(callback) }
        }
        if (trackedControllers.isEmpty()) {
            coordinator.setActiveMediaController(null)
        }
    }

    private fun detachAllControllers() {
        val keys = trackedControllers.keys.toList()
        for (pkg in keys) detachController(pkg)
        coordinator.setActiveMediaController(null)
    }

    private fun emitFromMetadata(pkg: String, metadata: MediaMetadata, isPlaying: Boolean) {
        val sourceApp = AdDetector.detectSourceApp(pkg) ?: MediaSourceApp.SPOTIFY
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)

        if (title.isBlank() && artist.isBlank() && durationMs <= 0L) return

        coordinator.handleTrackSnapshot(
            TrackSnapshot(
                packageName = pkg,
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                isPlaying = isPlaying,
                source = "MediaSession",
                sourceApp = sourceApp
            )
        )
    }
}
