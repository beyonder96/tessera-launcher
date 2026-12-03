package com.tessera.launcher.data.service

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.tessera.launcher.data.model.AppNotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class StandByDndPolicyValues(
    val priorityCategories: Int,
    val priorityCallSenders: Int,
    val priorityMessageSenders: Int,
    val priorityConversationSenders: Int,
    val suppressedVisualEffects: Int
)

internal fun computeStandByQuietPolicyValues(
    existingPriorityCategories: Int,
    existingCallSenders: Int,
    existingSuppressedVisualEffects: Int,
    sdkInt: Int = Build.VERSION.SDK_INT
): StandByDndPolicyValues {
    val allowedCategoriesMask = NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS or
        NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
        NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS or
        NotificationManager.Policy.PRIORITY_CATEGORY_MEDIA or
        NotificationManager.Policy.PRIORITY_CATEGORY_SYSTEM

    val blockedBannerCategoriesMask = NotificationManager.Policy.PRIORITY_CATEGORY_MESSAGES or
        NotificationManager.Policy.PRIORITY_CATEGORY_EVENTS or
        NotificationManager.Policy.PRIORITY_CATEGORY_REMINDERS or
        if (sdkInt >= Build.VERSION_CODES.R) NotificationManager.Policy.PRIORITY_CATEGORY_CONVERSATIONS else 0

    val priorityCategories = ((existingPriorityCategories and blockedBannerCategoriesMask.inv()) or
        NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS or
        NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
        NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS) and allowedCategoriesMask

    val suppressedEffects = if (sdkInt >= Build.VERSION_CODES.P) {
        existingSuppressedVisualEffects or NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK
    } else {
        @Suppress("DEPRECATION")
        existingSuppressedVisualEffects or NotificationManager.Policy.SUPPRESSED_EFFECT_SCREEN_ON
    }

    val conversationSenders = if (sdkInt >= Build.VERSION_CODES.R) {
        NotificationManager.Policy.CONVERSATION_SENDERS_NONE
    } else {
        0
    }

    return StandByDndPolicyValues(
        priorityCategories = priorityCategories,
        priorityCallSenders = existingCallSenders,
        priorityMessageSenders = NotificationManager.Policy.PRIORITY_SENDERS_STARRED,
        priorityConversationSenders = conversationSenders,
        suppressedVisualEffects = suppressedEffects
    )
}

@androidx.compose.runtime.Immutable
data class MediaPlaybackInfo(
    val title: String = "Spotify",
    val artist: String = "Toque para abrir e reproduzir",
    val album: String = "",
    val appDisplayName: String = "Player",
    val isPlaying: Boolean = false,
    val packageName: String? = "com.spotify.music",
    val hasActiveSession: Boolean = false,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val lastPositionUpdateTime: Long = 0L,
    val artwork: Bitmap? = null
) {
    fun getCalculatedPositionMs(currentTimeRealtimeMs: Long = SystemClock.elapsedRealtime()): Long {
        if (!isPlaying || playbackSpeed <= 0f || lastPositionUpdateTime <= 0L) {
            return positionMs
        }
        val elapsed = (currentTimeRealtimeMs - lastPositionUpdateTime).coerceAtLeast(0L)
        val estimated = positionMs + (elapsed * playbackSpeed).toLong()
        return if (durationMs > 0L) estimated.coerceIn(0L, durationMs) else estimated.coerceAtLeast(0L)
    }
}

class TesseraMediaService : NotificationListenerService() {

    companion object {
        val KNOWN_MUSIC_PACKAGES = setOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.deezer.android.app",
            "com.apple.android.music",
            "com.amazon.mp3",
            "com.soundcloud.android",
            "com.audiomack",
            "com.maxmpz.audioplayer"
        )

        val IGNORED_MEDIA_PACKAGES = setOf(
            "ai.perplexity.app",
            "com.android.chrome",
            "com.google.android.googlequicksearchbox",
            "org.mozilla.firefox",
            "com.microsoft.emmx"
        )

        @Volatile
        private var serviceInstance: TesseraMediaService? = null

        private val _mediaState = MutableStateFlow(MediaPlaybackInfo())
        val mediaState: StateFlow<MediaPlaybackInfo> = _mediaState.asStateFlow()

        private val _activeNotifications = MutableStateFlow<Map<String, AppNotificationItem>>(emptyMap())
        private val _recentNotifications = MutableStateFlow<List<AppNotificationItem>>(emptyList())
        val recentNotifications: StateFlow<List<AppNotificationItem>> = _recentNotifications.asStateFlow()

        private val _notificationCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val notificationCounts: StateFlow<Map<String, Int>> = _notificationCounts.asStateFlow()

        @Volatile
        private var activeController: MediaController? = null

        private val standBySuppressionLock = Any()
        @Volatile
        private var isStandBySuppressionDesired: Boolean = false
        private var isStandBySuppressionActive: Boolean = false
        private var savedInterruptionFilter: Int? = null
        private var savedNotificationPolicy: NotificationManager.Policy? = null
        private var appliedViaPolicyAccess: Boolean = false
        private var appliedViaListenerService: Boolean = false

        fun isNotificationAccessGranted(context: Context): Boolean {
            return NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }

        fun isNotificationPolicyAccessGranted(context: Context): Boolean {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            return nm?.isNotificationPolicyAccessGranted == true
        }

        fun openNotificationPolicyAccessSettings(context: Context) {
            runCatching {
                val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }

        fun setStandBySystemHeadsUpSuppressed(context: Context, suppress: Boolean) {
            synchronized(standBySuppressionLock) {
                isStandBySuppressionDesired = suppress
                if (suppress) {
                    applyStandBySuppressionLocked(context)
                } else {
                    restoreStandBySuppressionLocked(context)
                }
            }
        }

        private fun applyStandBySuppressionLocked(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val hasPolicyAccess = nm?.isNotificationPolicyAccessGranted == true

            // Se já estava suprimido apenas pelo Listener e agora temos Policy Access, faz upgrade limpo
            if (isStandBySuppressionActive && appliedViaListenerService && hasPolicyAccess) {
                restoreStandBySuppressionLocked(context)
            }
            if (isStandBySuppressionActive) return

            if (hasPolicyAccess && nm != null) {
                runCatching {
                    val currentFilter = nm.currentInterruptionFilter
                    val currentPolicy = nm.notificationPolicy
                    savedInterruptionFilter = currentFilter
                    savedNotificationPolicy = currentPolicy

                    val values = computeStandByQuietPolicyValues(
                        existingPriorityCategories = currentPolicy?.priorityCategories ?: 0,
                        existingCallSenders = currentPolicy?.priorityCallSenders
                            ?: NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                        existingSuppressedVisualEffects = currentPolicy?.suppressedVisualEffects ?: 0
                    )

                    val standByPolicy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        NotificationManager.Policy(
                            values.priorityCategories,
                            values.priorityCallSenders,
                            values.priorityMessageSenders,
                            values.suppressedVisualEffects,
                            values.priorityConversationSenders
                        )
                    } else {
                        NotificationManager.Policy(
                            values.priorityCategories,
                            values.priorityCallSenders,
                            values.priorityMessageSenders,
                            values.suppressedVisualEffects
                        )
                    }
                    nm.notificationPolicy = standByPolicy
                    if (currentFilter == NotificationManager.INTERRUPTION_FILTER_ALL ||
                        currentFilter == NotificationManager.INTERRUPTION_FILTER_UNKNOWN
                    ) {
                        nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                    }
                    appliedViaPolicyAccess = true
                    appliedViaListenerService = false
                    isStandBySuppressionActive = true
                }
            } else {
                val service = serviceInstance ?: return
                runCatching {
                    val currentFilter = service.currentInterruptionFilter
                    if (currentFilter == INTERRUPTION_FILTER_ALL ||
                        currentFilter == INTERRUPTION_FILTER_UNKNOWN
                    ) {
                        savedInterruptionFilter = currentFilter
                        service.requestInterruptionFilter(INTERRUPTION_FILTER_ALARMS)
                        appliedViaListenerService = true
                        appliedViaPolicyAccess = false
                        isStandBySuppressionActive = true
                    }
                }
            }
        }

        private fun restoreStandBySuppressionLocked(context: Context?) {
            if (!isStandBySuppressionActive) return
            if (appliedViaPolicyAccess && context != null) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (nm?.isNotificationPolicyAccessGranted == true) {
                    runCatching {
                        savedNotificationPolicy?.let { nm.notificationPolicy = it }
                        savedInterruptionFilter?.let { nm.setInterruptionFilter(it) }
                    }
                }
            } else if (appliedViaListenerService) {
                savedInterruptionFilter?.let { prevFilter ->
                    runCatching {
                        serviceInstance?.requestInterruptionFilter(prevFilter)
                    }
                }
            }
            isStandBySuppressionActive = false
            appliedViaPolicyAccess = false
            appliedViaListenerService = false
            savedInterruptionFilter = null
            savedNotificationPolicy = null
        }

        fun togglePlayPause() {
            activeController?.let { controller ->
                val state = controller.playbackState?.state
                if (state == PlaybackState.STATE_PLAYING) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
            }
        }

        fun skipNext() {
            activeController?.transportControls?.skipToNext()
        }

        fun skipPrevious() {
            activeController?.transportControls?.skipToPrevious()
        }

        fun seekTo(positionMs: Long) {
            runCatching {
                activeController?.transportControls?.seekTo(positionMs)
            }
        }

        private fun updateNotificationsState() {
            val items = _activeNotifications.value.values.toList()
            _recentNotifications.value = items.sortedByDescending { it.timestamp }
            val counts = mutableMapOf<String, Int>()
            items.forEach { item ->
                counts[item.packageName] = (counts[item.packageName] ?: 0) + 1
            }
            _notificationCounts.value = counts
        }

        fun dismissNotification(key: String) {
            try {
                serviceInstance?.cancelNotification(key)
            } catch (_: Exception) {}
            val current = _activeNotifications.value.toMutableMap()
            if (current.remove(key) != null) {
                _activeNotifications.value = current
                updateNotificationsState()
            }
        }

        fun dismissAllNotifications() {
            try {
                serviceInstance?.cancelAllNotifications()
            } catch (_: Exception) {}
            _activeNotifications.value = emptyMap()
            updateNotificationsState()
        }

        fun parseNotificationItem(sbn: StatusBarNotification, context: Context): AppNotificationItem? {
            val pkg = sbn.packageName ?: return null
            if (pkg == context.packageName) return null
            val notification = sbn.notification ?: return null

            // Ignora notificações persistentes de sistema do Android
            val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0
            if (pkg == "android" && isOngoing) return null

            val extras = notification.extras ?: return null
            val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0

            val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim() ?: ""
            val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
            val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { line -> line.isNotEmpty() } }
                ?.takeLast(4)
                ?.joinToString("\n")
                .orEmpty()
            val rawText = listOf(bigText, textLines, normalText)
                .maxByOrNull { it.length }
                .orEmpty()

            if (rawTitle.isBlank() && rawText.isBlank()) return null
            if (isGroupSummary && rawText.isBlank()) return null

            val appName = runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)

            val largeIcon: Bitmap? = runCatching {
                notification.getLargeIcon()?.loadDrawable(context)?.let { drawable ->
                    if (drawable is BitmapDrawable && drawable.bitmap != null) {
                        drawable.bitmap
                    } else {
                        val w = drawable.intrinsicWidth.coerceIn(1, 192)
                        val h = drawable.intrinsicHeight.coerceIn(1, 192)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        drawable.setBounds(0, 0, canvas.width, canvas.height)
                        drawable.draw(canvas)
                        bmp
                    }
                }
            }.getOrNull()

            val timestamp = if (sbn.postTime > 0) sbn.postTime else System.currentTimeMillis()

            return AppNotificationItem(
                key = sbn.key,
                packageName = pkg,
                appName = appName,
                title = rawTitle.ifBlank { appName },
                text = rawText,
                timestamp = timestamp,
                largeIcon = largeIcon,
                contentIntent = notification.contentIntent,
                isOngoing = isOngoing
            )
        }
    }

    private var mediaSessionManager: MediaSessionManager? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        serviceInstance = this
    }

    private var cachedTrackSignature: String? = null
    private var cachedTrackArtwork: Bitmap? = null

    override fun onDestroy() {
        synchronized(standBySuppressionLock) {
            restoreStandBySuppressionLocked(this)
        }
        super.onDestroy()
        runCatching { activeController?.unregisterCallback(controllerCallback) }
        activeController = null
        if (serviceInstance == this) {
            serviceInstance = null
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val notifItem = parseNotificationItem(sbn, this)
        if (notifItem != null) {
            val current = _activeNotifications.value.toMutableMap()
            current[sbn.key] = notifItem
            _activeNotifications.value = current
            updateNotificationsState()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        if (sbn == null) return

        if (_activeNotifications.value.containsKey(sbn.key)) {
            val current = _activeNotifications.value.toMutableMap()
            current.remove(sbn.key)
            _activeNotifications.value = current
            updateNotificationsState()
        }
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateFromActiveController(forceRefreshArtwork = false)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateFromActiveController(forceRefreshArtwork = true)
        }

        override fun onSessionDestroyed() {
            updateActiveController()
        }
    }

    private val sessionsChangedListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        updateActiveController(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceInstance = this
        if (isStandBySuppressionDesired) {
            synchronized(standBySuppressionLock) {
                if (isStandBySuppressionDesired) {
                    applyStandBySuppressionLocked(this)
                }
            }
        }
        try {
            mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val component = ComponentName(this, TesseraMediaService::class.java)
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsChangedListener, component)
            val controllers = mediaSessionManager?.getActiveSessions(component)
            updateActiveController(controllers)
        } catch (_: SecurityException) {}

        try {
            val currentNotifs = mutableMapOf<String, AppNotificationItem>()
            activeNotifications?.forEach { sbn ->
                parseNotificationItem(sbn, this)?.let { item ->
                    currentNotifs[sbn.key] = item
                }
            }
            _activeNotifications.value = currentNotifs
            updateNotificationsState()
        } catch (_: Exception) {}
    }

    override fun onListenerDisconnected() {
        synchronized(standBySuppressionLock) {
            restoreStandBySuppressionLocked(this)
        }
        super.onListenerDisconnected()
        if (serviceInstance == this) {
            serviceInstance = null
        }
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsChangedListener)
        } catch (_: Exception) {}
        activeController?.unregisterCallback(controllerCallback)
        activeController = null
    }

    private fun updateActiveController(controllers: List<MediaController>? = null) {
        val list = controllers ?: runCatching {
            val component = ComponentName(this, TesseraMediaService::class.java)
            mediaSessionManager?.getActiveSessions(component)
        }.getOrNull()

        activeController?.unregisterCallback(controllerCallback)

        // 1. Procura primeiro sessão de app de música tocando (ex: Spotify tocando)
        var selected = list?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING &&
                    KNOWN_MUSIC_PACKAGES.contains(it.packageName)
        }

        // 2. Procura qualquer sessão tocando que NÃO seja ignorada (navegadores/IA)
        if (selected == null) {
            selected = list?.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING &&
                        !IGNORED_MEDIA_PACKAGES.contains(it.packageName)
            }
        }

        // 3. Procura sessão de app de música pausada
        if (selected == null) {
            selected = list?.firstOrNull {
                KNOWN_MUSIC_PACKAGES.contains(it.packageName)
            }
        }

        activeController = selected
        selected?.registerCallback(controllerCallback, handler)
        updateFromActiveController(forceRefreshArtwork = true)
    }

    private fun updateFromActiveController(forceRefreshArtwork: Boolean = true) {
        val controller = activeController
        if (controller == null) {
            cachedTrackSignature = null
            cachedTrackArtwork = null
            _mediaState.value = MediaPlaybackInfo(
                title = "Spotify",
                artist = "Toque para abrir e reproduzir",
                isPlaying = false,
                packageName = "com.spotify.music",
                hasActiveSession = false
            )
            return
        }

        val metadata = controller.metadata
        val playbackState = controller.playbackState
        val isPlaying = playbackState?.state == PlaybackState.STATE_PLAYING

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: "Mídia em Reprodução"

        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_AUTHOR)
            ?: "Spotify"

        val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""

        val rawDuration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val durationMs = if (rawDuration > 0L) rawDuration else 0L

        val positionMs = playbackState?.position?.coerceAtLeast(0L) ?: 0L
        val playbackSpeed = playbackState?.playbackSpeed ?: 1f
        val lastPositionUpdateTime = playbackState?.lastPositionUpdateTime?.takeIf { it > 0L }
            ?: SystemClock.elapsedRealtime()

        val appDisplayName = when (controller.packageName) {
            "com.apple.android.music" -> "Apple Music"
            "com.spotify.music" -> "Spotify"
            "com.google.android.apps.youtube.music" -> "YouTube Music"
            "com.deezer.android.app" -> "Deezer"
            "com.amazon.mp3" -> "Amazon Music"
            "com.soundcloud.android" -> "SoundCloud"
            else -> runCatching {
                val pm = packageManager
                val info = pm.getApplicationInfo(controller.packageName, 0)
                pm.getApplicationLabel(info).toString()
            }.getOrDefault("Player")
        }

        val trackSignature = "${controller.packageName}|$title|$artist|$album"
        val canReuseCachedArtwork = !forceRefreshArtwork &&
            trackSignature == cachedTrackSignature &&
            cachedTrackArtwork?.isRecycled == false

        val artwork: Bitmap? = if (canReuseCachedArtwork) {
            cachedTrackArtwork
        } else {
            runCatching {
                val raw = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    ?: metadata?.description?.iconBitmap
                    ?: metadata?.description?.iconUri?.let { uri ->
                        runCatching {
                            contentResolver.openInputStream(uri)?.use { stream ->
                                BitmapFactory.decodeStream(stream)
                            }
                        }.getOrNull()
                    }

                raw?.takeIf { !it.isRecycled }?.let { bmp ->
                    runCatching {
                        bmp.copy(Bitmap.Config.ARGB_8888, false)
                    }.getOrNull() ?: bmp.takeIf { !it.isRecycled }
                }
            }.getOrNull().also { decoded ->
                cachedTrackSignature = trackSignature
                cachedTrackArtwork = decoded ?: cachedTrackArtwork?.takeIf { !it.isRecycled && trackSignature == cachedTrackSignature }
            } ?: cachedTrackArtwork?.takeIf { !it.isRecycled && trackSignature == cachedTrackSignature }
        }

        _mediaState.value = MediaPlaybackInfo(
            title = title,
            artist = artist,
            album = album,
            appDisplayName = appDisplayName,
            isPlaying = isPlaying,
            packageName = controller.packageName,
            hasActiveSession = true,
            durationMs = durationMs,
            positionMs = positionMs,
            playbackSpeed = playbackSpeed,
            lastPositionUpdateTime = lastPositionUpdateTime,
            artwork = artwork
        )
    }
}
