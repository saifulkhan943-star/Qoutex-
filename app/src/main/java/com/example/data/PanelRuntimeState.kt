package com.example.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OverlayRuntimeStatus(
    val isServiceRunning: Boolean = false,
    val isOverlayVisible: Boolean = false,
    val isCollapsed: Boolean = false,
    val isTargetInForeground: Boolean = false,
    val lastForegroundPackage: String? = null,
    val remainingSeconds: Int = PanelSettings.DEFAULT_TIMER_SECONDS,
    val totalSeconds: Int = PanelSettings.DEFAULT_TIMER_SECONDS,
    val isTimerRunning: Boolean = true,
    val previewMode: Boolean = false,
    val activeTargetPackage: String = ""
)

object PanelRuntimeState {
    private val _status = MutableStateFlow(OverlayRuntimeStatus())
    val status: StateFlow<OverlayRuntimeStatus> = _status.asStateFlow()

    fun update(transform: (OverlayRuntimeStatus) -> OverlayRuntimeStatus) {
        _status.update(transform)
    }

    fun resetStopped() {
        _status.value = OverlayRuntimeStatus()
    }
}
