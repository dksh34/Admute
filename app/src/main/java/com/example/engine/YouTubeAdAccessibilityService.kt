package com.example.engine

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.MuteBeatApp
import com.example.data.MediaSourceApp

class YouTubeAdAccessibilityService : AccessibilityService() {

    private var lastScanTimeMs: Long = 0L
    private var lastSkipClickMs: Long = 0L
    private var lastAdActive: Boolean = false
    private var lastPackageName: String = AdDetector.YOUTUBE_PACKAGE

    private val coordinator by lazy {
        (application as MuteBeatApp).container.coordinator
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        coordinator.onAccessibilityConnectionChanged(true)
    }

    override fun onInterrupt() {
        if (lastAdActive) {
            lastAdActive = false
            val sourceApp = AdDetector.detectSourceApp(lastPackageName) ?: MediaSourceApp.YOUTUBE
            coordinator.onYouTubeOverlaySignal(
                isAdVisible = false,
                sourceApp = sourceApp,
                reason = "Accessibility interrupted",
                matchedRule = null,
                skipClicked = false
            )
        }
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        coordinator.onAccessibilityConnectionChanged(false)
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (!AdDetector.isYouTubePackage(pkg)) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastScanTimeMs < SCAN_THROTTLE_MS) return
        lastScanTimeMs = now

        lastPackageName = pkg
        val sourceApp = AdDetector.detectSourceApp(pkg) ?: MediaSourceApp.YOUTUBE

        val root = runCatching { rootInActiveWindow }.getOrNull() ?: return
        try {
            val viewIds = mutableListOf<String>()
            val texts = mutableListOf<String>()
            var skipCandidateNode: AccessibilityNodeInfo? = null

            // Bounded DFS scan so CPU overhead stays negligible during 60fps video playback
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(root)
            var visited = 0

            while (queue.isNotEmpty() && visited < MAX_NODES_PER_SCAN) {
                val node = queue.removeFirst()
                visited++

                val resId = node.viewIdResourceName
                if (!resId.isNullOrBlank()) {
                    viewIds.add(resId)
                }

                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()

                if (text.isNotEmpty() && text.length <= 48) texts.add(text)
                if (desc.isNotEmpty() && desc.length <= 48) texts.add(desc)

                val isSkipId = AdDetector.isKnownSkipViewId(resId)
                val isSkipText = (text.isNotEmpty() && AdDetector.isSkipButtonText(text)) ||
                    (desc.isNotEmpty() && AdDetector.isSkipButtonText(desc))

                if (skipCandidateNode == null && (isSkipId || isSkipText)) {
                    skipCandidateNode = node
                }

                val childCount = node.childCount
                for (i in 0 until childCount) {
                    val child = runCatching { node.getChild(i) }.getOrNull()
                    if (child != null) {
                        queue.add(child)
                    }
                }
            }

            val signal = AdDetector.evaluateYouTubeOverlay(viewIds = viewIds, texts = texts)
            var skipClicked = false

            if (signal.isAdVisible &&
                signal.isSkipButtonAvailable &&
                skipCandidateNode != null &&
                coordinator.shouldAutoClickYouTubeSkip() &&
                now - lastSkipClickMs >= SKIP_CLICK_COOLDOWN_MS
            ) {
                skipClicked = tryPerformClick(skipCandidateNode)
                if (skipClicked) {
                    lastSkipClickMs = now
                }
            }

            if (signal.isAdVisible || lastAdActive || skipClicked) {
                lastAdActive = signal.isAdVisible
                coordinator.onYouTubeOverlaySignal(
                    isAdVisible = signal.isAdVisible,
                    sourceApp = sourceApp,
                    reason = signal.reason,
                    matchedRule = signal.matchedRule,
                    skipClicked = skipClicked
                )
            }
        } catch (_: Throwable) {
            // Gracefully ignore transient recycled-node exceptions during fast UI transitions
        }
    }

    private fun tryPerformClick(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 4) {
            if (current.isClickable && current.isEnabled) {
                val clicked = runCatching {
                    current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }.getOrDefault(false)
                if (clicked) return true
            }
            current = runCatching { current.parent }.getOrNull()
            depth++
        }
        return false
    }

    companion object {
        private const val SCAN_THROTTLE_MS = 220L
        private const val SKIP_CLICK_COOLDOWN_MS = 1200L
        private const val MAX_NODES_PER_SCAN = 140
    }
}
