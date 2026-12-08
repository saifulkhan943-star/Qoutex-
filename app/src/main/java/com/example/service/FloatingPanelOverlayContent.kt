package com.example.service

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.OverlayRuntimeStatus
import com.example.ui.theme.AmberWait
import com.example.ui.theme.AmberWaitContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SkyCyanSecondary
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.PackageValidator
import kotlin.math.abs

@Composable
fun FloatingPanelOverlayContent(
    status: OverlayRuntimeStatus,
    localizedContext: Context,
    onDragDelta: (dx: Int, dy: Int) -> Unit,
    onToggleCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onResetTimer: () -> Unit,
    onClosePanel: () -> Unit
) {
    AnimatedContent(
        targetState = status.isCollapsed,
        transitionSpec = {
            fadeIn(spring(stiffness = Spring.StiffnessMedium)) togetherWith
                fadeOut(spring(stiffness = Spring.StiffnessMedium))
        },
        label = "overlay_collapse_transition"
    ) { collapsed ->
        if (collapsed) {
            CollapsedFloatingPill(
                status = status,
                localizedContext = localizedContext,
                onDragDelta = onDragDelta,
                onExpand = onToggleCollapse,
                onClose = onClosePanel
            )
        } else {
            ExpandedFloatingCard(
                status = status,
                localizedContext = localizedContext,
                onDragDelta = onDragDelta,
                onCollapse = onToggleCollapse,
                onTogglePlayPause = onTogglePlayPause,
                onResetTimer = onResetTimer,
                onClose = onClosePanel
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ExpandedFloatingCard(
    status: OverlayRuntimeStatus,
    localizedContext: Context,
    onDragDelta: (dx: Int, dy: Int) -> Unit,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onResetTimer: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop }
    var lastRawX by remember { mutableFloatStateOf(0f) }
    var lastRawY by remember { mutableFloatStateOf(0f) }

    val progress = if (status.totalSeconds > 0) {
        status.remainingSeconds.toFloat() / status.totalSeconds.toFloat()
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "timer_arc_progress"
    )
    val arcColor by animateColorAsState(
        targetValue = if (status.remainingSeconds <= 10) AmberWait else SkyCyanSecondary,
        label = "timer_arc_color"
    )

    Surface(
        modifier = Modifier
            .width(228.dp)
            .testTag("floating_panel_expanded"),
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, SlateOutline),
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(SlateSurfaceElevated.copy(alpha = 0.6f), ObsidianBg.copy(alpha = 0.96f))
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Top Draggable Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .pointerInteropFilter { event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    lastRawX = event.rawX
                                    lastRawY = event.rawY
                                    true
                                }
                                MotionEvent.ACTION_MOVE -> {
                                    val dx = (event.rawX - lastRawX).toInt()
                                    val dy = (event.rawY - lastRawY).toInt()
                                    if (abs(dx) > 0 || abs(dy) > 0) {
                                        onDragDelta(dx, dy)
                                        lastRawX = event.rawX
                                        lastRawY = event.rawY
                                    }
                                    true
                                }
                                else -> abs(event.rawX - lastRawX) > touchSlop
                            }
                        }
                        .padding(vertical = 4.dp)
                        .testTag("floating_drag_handle"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = localizedContext.getString(R.string.cd_drag_panel),
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(EmeraldPrimary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = localizedContext.getString(R.string.overlay_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("floating_collapse_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = localizedContext.getString(R.string.cd_collapse_panel),
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("floating_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = localizedContext.getString(R.string.cd_close_panel),
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Target / Mode Pill
            val badgeText = if (status.previewMode) {
                localizedContext.getString(R.string.overlay_preview_badge)
            } else {
                localizedContext.getString(
                    R.string.overlay_target_badge,
                    PackageValidator.formatShortLabel(status.activeTargetPackage, 18)
                )
            }
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = SkyCyanSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(SlateSurfaceVariant.copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // WAIT Signal Safety Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AmberWaitContainer.copy(alpha = 0.65f))
                    .border(1.dp, AmberWait.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = localizedContext.getString(R.string.overlay_signal_label),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = AmberWait.copy(alpha = 0.85f)
                    )
                    Text(
                        text = localizedContext.getString(R.string.overlay_signal_disclaimer),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AmberWait)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = localizedContext.getString(R.string.overlay_signal_wait),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = ObsidianBg
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 60-Second Local Countdown Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 4.dp.toPx()
                            drawArc(
                                color = Color(0xFF23324D),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth)
                            )
                            drawArc(
                                color = arcColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = String.format("%02d", status.remainingSeconds),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextPrimary,
                            modifier = Modifier.testTag("floating_timer_text")
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = localizedContext.getString(R.string.overlay_timer_label),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = TextSecondary
                        )
                        Text(
                            text = "00:${String.format("%02d", status.remainingSeconds)}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = arcColor
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(SlateSurfaceVariant)
                            .testTag("floating_timer_play_pause")
                    ) {
                        Icon(
                            imageVector = if (status.isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = localizedContext.getString(R.string.cd_play_pause_timer),
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = onResetTimer,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(SlateSurfaceVariant)
                            .testTag("floating_timer_reset")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = localizedContext.getString(R.string.cd_reset_timer),
                            tint = SkyCyanSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun CollapsedFloatingPill(
    status: OverlayRuntimeStatus,
    localizedContext: Context,
    onDragDelta: (dx: Int, dy: Int) -> Unit,
    onExpand: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop }
    var downRawX by remember { mutableFloatStateOf(0f) }
    var downRawY by remember { mutableFloatStateOf(0f) }
    var lastRawX by remember { mutableFloatStateOf(0f) }
    var lastRawY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.testTag("floating_panel_collapsed"),
        shape = RoundedCornerShape(999.dp),
        color = SlateSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.65f)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .pointerInteropFilter { event ->
                        when (event.actionMasked) {
                            MotionEvent.ACTION_DOWN -> {
                                downRawX = event.rawX
                                downRawY = event.rawY
                                lastRawX = event.rawX
                                lastRawY = event.rawY
                                isDragging = false
                                true
                            }
                            MotionEvent.ACTION_MOVE -> {
                                if (!isDragging &&
                                    (abs(event.rawX - downRawX) > touchSlop ||
                                        abs(event.rawY - downRawY) > touchSlop)
                                ) {
                                    isDragging = true
                                }
                                if (isDragging) {
                                    val dx = (event.rawX - lastRawX).toInt()
                                    val dy = (event.rawY - lastRawY).toInt()
                                    if (abs(dx) > 0 || abs(dy) > 0) {
                                        onDragDelta(dx, dy)
                                        lastRawX = event.rawX
                                        lastRawY = event.rawY
                                    }
                                }
                                true
                            }
                            MotionEvent.ACTION_UP -> {
                                if (!isDragging) {
                                    onExpand()
                                }
                                isDragging = false
                                true
                            }
                            else -> true
                        }
                    }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AmberWait)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = localizedContext.getString(R.string.overlay_signal_wait),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = AmberWait
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${String.format("%02d", status.remainingSeconds)}s",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = localizedContext.getString(R.string.cd_expand_panel),
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("floating_collapsed_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = localizedContext.getString(R.string.cd_close_panel),
                    tint = TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
