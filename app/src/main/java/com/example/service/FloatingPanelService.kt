package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.PanelPreferencesRepository
import com.example.data.PanelRuntimeState
import com.example.data.PanelSettings
import com.example.ui.theme.QuotexPanelTheme
import com.example.util.ForegroundAppDetector
import com.example.util.LocaleHelper
import com.example.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FloatingPanelService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var preferencesRepository: PanelPreferencesRepository
    private lateinit var foregroundAppDetector: ForegroundAppDetector
    private lateinit var windowManager: WindowManager
    private lateinit var notificationManager: NotificationManager

    private val settingsState = MutableStateFlow(PanelSettings())
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var overlayComposeView: ComposeView? = null
    private var windowParams: WindowManager.LayoutParams? = null

    private var monitorJob: Job? = null
    private var timerJob: Job? = null
    private var settingsJob: Job? = null

    private var lastNotificationContent: String? = null

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PanelPreferencesRepository(applicationContext)
        foregroundAppDetector = ForegroundAppDetector(applicationContext)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopServiceCleanly()
                return START_NOT_STICKY
            }
            ACTION_RESET_TIMER -> {
                resetCountdown()
                return START_STICKY
            }
            ACTION_TOGGLE_TIMER -> {
                toggleTimerRunning()
                return START_STICKY
            }
            else -> {
                startForegroundMonitoring()
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitorJob?.cancel()
        timerJob?.cancel()
        settingsJob?.cancel()
        removeOverlayView()
        PanelRuntimeState.resetStopped()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundMonitoring() {
        val currentSettings = settingsState.value
        val notification = buildNotification(
            settings = currentSettings,
            isOverlayVisible = false
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        PanelRuntimeState.update {
            it.copy(
                isServiceRunning = true,
                remainingSeconds = currentSettings.timerDurationSeconds,
                totalSeconds = currentSettings.timerDurationSeconds,
                isTimerRunning = true
            )
        }

        if (settingsJob == null) {
            settingsJob = serviceScope.launch {
                preferencesRepository.settingsFlow.collectLatest { settings ->
                    settingsState.value = settings
                    PanelRuntimeState.update {
                        it.copy(
                            previewMode = settings.previewEverywhere,
                            activeTargetPackage = settings.targetPackageName,
                            totalSeconds = settings.timerDurationSeconds
                        )
                    }
                    updateNotificationIfNeeded(
                        settings = settings,
                        isOverlayVisible = PanelRuntimeState.status.value.isOverlayVisible
                    )
                }
            }
        }

        if (monitorJob == null) {
            monitorJob = serviceScope.launch {
                while (isActive) {
                    evaluateForegroundAndOverlay()
                    delay(POLL_INTERVAL_MS)
                }
            }
        }

        if (timerJob == null) {
            timerJob = serviceScope.launch {
                while (isActive) {
                    delay(1_000L)
                    tickCountdown()
                }
            }
        }
    }

    private suspend fun evaluateForegroundAndOverlay() {
        if (!PermissionHelper.hasOverlayPermission(this)) {
            stopServiceCleanly()
            return
        }

        val settings = settingsState.value
        val targetPackage = settings.targetPackageName.trim()
        val hasUsageAccess = PermissionHelper.hasUsageAccessPermission(this)

        val detectedForeground = if (hasUsageAccess) {
            withContext(Dispatchers.Default) {
                foregroundAppDetector.detectForegroundPackage()
            }
        } else {
            null
        }

        val isTargetForeground = targetPackage.isNotEmpty() &&
            detectedForeground != null &&
            detectedForeground.equals(targetPackage, ignoreCase = true)

        val shouldShowOverlay = settings.previewEverywhere || isTargetForeground

        if (shouldShowOverlay) {
            showOverlayView()
        } else {
            removeOverlayView()
        }

        PanelRuntimeState.update {
            it.copy(
                isServiceRunning = true,
                isOverlayVisible = shouldShowOverlay,
                isTargetInForeground = isTargetForeground,
                lastForegroundPackage = detectedForeground,
                previewMode = settings.previewEverywhere,
                activeTargetPackage = targetPackage
            )
        }

        updateNotificationIfNeeded(settings = settings, isOverlayVisible = shouldShowOverlay)
    }

    private fun tickCountdown() {
        val current = PanelRuntimeState.status.value
        if (!current.isTimerRunning) return

        val settings = settingsState.value
        val nextSeconds = if (current.remainingSeconds > 1) {
            current.remainingSeconds - 1
        } else if (current.remainingSeconds == 1) {
            if (settings.autoRepeatTimer) settings.timerDurationSeconds else 0
        } else {
            if (settings.autoRepeatTimer) settings.timerDurationSeconds else 0
        }

        val keepRunning = nextSeconds > 0 || settings.autoRepeatTimer
        PanelRuntimeState.update {
            it.copy(
                remainingSeconds = nextSeconds,
                isTimerRunning = keepRunning
            )
        }
    }

    private fun resetCountdown() {
        val duration = settingsState.value.timerDurationSeconds
        PanelRuntimeState.update {
            it.copy(
                remainingSeconds = duration,
                totalSeconds = duration,
                isTimerRunning = true
            )
        }
    }

    private fun toggleTimerRunning() {
        val current = PanelRuntimeState.status.value
        val duration = settingsState.value.timerDurationSeconds
        val restartFromZero = !current.isTimerRunning && current.remainingSeconds == 0
        PanelRuntimeState.update {
            it.copy(
                remainingSeconds = if (restartFromZero) duration else it.remainingSeconds,
                isTimerRunning = !current.isTimerRunning
            )
        }
    }

    private fun showOverlayView() {
        if (overlayComposeView != null) return

        val density = resources.displayMetrics.density
        val initialX = (16 * density).toInt()
        val initialY = (120 * density).toInt()

        val existingParams = windowParams ?: WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
        }
        windowParams = existingParams

        val lifecycleOwner = OverlayLifecycleOwner().apply {
            onCreate()
            onResume()
        }
        overlayLifecycleOwner = lifecycleOwner

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setContent {
                val status by PanelRuntimeState.status.collectAsState()
                val settings by settingsState.collectAsState()
                val localizedCtx = LocaleHelper.localizedContext(
                    this@FloatingPanelService,
                    settings.languageCode
                )
                QuotexPanelTheme {
                    FloatingPanelOverlayContent(
                        status = status,
                        localizedContext = localizedCtx,
                        onDragDelta = { dx, dy -> updateWindowPosition(dx, dy) },
                        onToggleCollapse = {
                            PanelRuntimeState.update { it.copy(isCollapsed = !it.isCollapsed) }
                        },
                        onTogglePlayPause = { toggleTimerRunning() },
                        onResetTimer = { resetCountdown() },
                        onClosePanel = { stopServiceCleanly() }
                    )
                }
            }
        }

        val added = runCatching {
            windowManager.addView(composeView, existingParams)
        }.isSuccess

        if (added) {
            overlayComposeView = composeView
        } else {
            lifecycleOwner.onPause()
            lifecycleOwner.onDestroy()
            overlayLifecycleOwner = null
        }
    }

    private fun removeOverlayView() {
        val view = overlayComposeView
        val owner = overlayLifecycleOwner
        overlayComposeView = null
        overlayLifecycleOwner = null

        if (view != null) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
        if (owner != null) {
            owner.onPause()
            owner.onDestroy()
        }
    }

    private fun updateWindowPosition(dx: Int, dy: Int) {
        val view = overlayComposeView ?: return
        val params = windowParams ?: return
        val metrics = resources.displayMetrics
        val maxX = (metrics.widthPixels - view.width).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - view.height).coerceAtLeast(0)

        params.x = (params.x + dx).coerceIn(0, maxX)
        params.y = (params.y + dy).coerceIn(0, maxY)
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    private fun stopServiceCleanly() {
        monitorJob?.cancel()
        monitorJob = null
        timerJob?.cancel()
        timerJob = null
        removeOverlayView()
        PanelRuntimeState.resetStopped()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val localized = LocaleHelper.localizedContext(this, settingsState.value.languageCode)
            val channel = NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = localized.getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun updateNotificationIfNeeded(settings: PanelSettings, isOverlayVisible: Boolean) {
        val localized = LocaleHelper.localizedContext(this, settings.languageCode)
        val text = resolveNotificationText(localized, settings, isOverlayVisible)
        if (text != lastNotificationContent) {
            lastNotificationContent = text
            notificationManager.notify(NOTIFICATION_ID, buildNotification(settings, isOverlayVisible))
        }
    }

    private fun resolveNotificationText(
        localized: Context,
        settings: PanelSettings,
        isOverlayVisible: Boolean
    ): String {
        val target = settings.targetPackageName.ifBlank { "—" }
        return when {
            settings.previewEverywhere -> localized.getString(R.string.notif_text_preview)
            isOverlayVisible -> localized.getString(R.string.notif_text_visible, target)
            else -> localized.getString(R.string.notif_text_waiting, target)
        }
    }

    private fun buildNotification(settings: PanelSettings, isOverlayVisible: Boolean): Notification {
        val localized = LocaleHelper.localizedContext(this, settings.languageCode)
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingPanelService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val contentText = resolveNotificationText(localized, settings, isOverlayVisible)
        lastNotificationContent = contentText

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(localized.getString(R.string.notif_title_active))
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(
                0,
                localized.getString(R.string.notif_action_stop),
                stopIntent
            )
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "quotex_floating_panel_channel"
        private const val NOTIFICATION_ID = 4091
        private const val POLL_INTERVAL_MS = 650L

        const val ACTION_START = "com.example.action.START_PANEL"
        const val ACTION_STOP = "com.example.action.STOP_PANEL"
        const val ACTION_RESET_TIMER = "com.example.action.RESET_TIMER"
        const val ACTION_TOGGLE_TIMER = "com.example.action.TOGGLE_TIMER"

        fun start(context: Context) {
            val intent = Intent(context, FloatingPanelService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingPanelService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }

        fun resetTimer(context: Context) {
            val intent = Intent(context, FloatingPanelService::class.java).apply {
                action = ACTION_RESET_TIMER
            }
            context.startService(intent)
        }
    }
}
