package com.example.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmberWait
import com.example.ui.theme.AmberWaitContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOnContainer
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

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    localizedContext: Context,
    onRequestOverlayPermission: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onPackageInputChanged: (String) -> Unit,
    onSavePackage: () -> Unit,
    onClearPackage: () -> Unit,
    onAutoRepeatChanged: (Boolean) -> Unit,
    onPreviewModeChanged: (Boolean) -> Unit,
    onStartPanel: () -> Unit,
    onStopPanel: () -> Unit,
    onResetTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LiveStatusHeroCard(
            localizedContext = localizedContext,
            runtime = uiState.runtime
        )

        // Permissions Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeading(
                    icon = Icons.Rounded.Security,
                    title = localizedContext.getString(R.string.section_permissions),
                    tint = EmeraldPrimary
                )

                PermissionRowItem(
                    icon = Icons.Rounded.Layers,
                    title = localizedContext.getString(R.string.perm_overlay_title),
                    description = localizedContext.getString(R.string.perm_overlay_desc),
                    isGranted = uiState.permissions.hasOverlay,
                    grantedLabel = localizedContext.getString(R.string.badge_granted),
                    missingLabel = localizedContext.getString(R.string.badge_missing),
                    optionalLabel = localizedContext.getString(R.string.badge_optional),
                    actionLabel = localizedContext.getString(
                        if (uiState.permissions.hasOverlay) R.string.btn_settings else R.string.btn_grant
                    ),
                    testTag = "grant_overlay_button",
                    onActionClick = onRequestOverlayPermission
                )

                PermissionRowItem(
                    icon = Icons.Rounded.QueryStats,
                    title = localizedContext.getString(R.string.perm_usage_title),
                    description = localizedContext.getString(R.string.perm_usage_desc),
                    isGranted = uiState.permissions.hasUsageAccess,
                    grantedLabel = localizedContext.getString(R.string.badge_granted),
                    missingLabel = localizedContext.getString(R.string.badge_missing),
                    optionalLabel = localizedContext.getString(R.string.badge_optional),
                    actionLabel = localizedContext.getString(
                        if (uiState.permissions.hasUsageAccess) R.string.btn_settings else R.string.btn_grant
                    ),
                    testTag = "grant_usage_button",
                    onActionClick = onRequestUsageAccess
                )

                PermissionRowItem(
                    icon = Icons.Rounded.NotificationsActive,
                    title = localizedContext.getString(R.string.perm_notif_title),
                    description = localizedContext.getString(R.string.perm_notif_desc),
                    isGranted = uiState.permissions.hasNotifications,
                    isOptional = true,
                    grantedLabel = localizedContext.getString(R.string.badge_granted),
                    missingLabel = localizedContext.getString(R.string.badge_missing),
                    optionalLabel = localizedContext.getString(R.string.badge_optional),
                    actionLabel = localizedContext.getString(
                        if (uiState.permissions.hasNotifications) R.string.btn_settings else R.string.btn_grant
                    ),
                    testTag = "grant_notification_button",
                    onActionClick = onRequestNotificationPermission
                )
            }
        }

        // Target Package Configuration Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeading(
                    icon = Icons.Rounded.Apps,
                    title = localizedContext.getString(R.string.section_target_app),
                    tint = SkyCyanSecondary
                )

                Text(
                    text = localizedContext.getString(R.string.target_package_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = uiState.packageInput,
                    onValueChange = onPackageInputChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_package_input"),
                    label = {
                        Text(text = localizedContext.getString(R.string.target_package_label))
                    },
                    placeholder = {
                        Text(
                            text = localizedContext.getString(R.string.target_package_placeholder),
                            fontFamily = JetBrainsMonoFontFamily,
                            color = TextMuted
                        )
                    },
                    trailingIcon = {
                        if (uiState.packageInput.isNotEmpty()) {
                            IconButton(
                                onClick = onClearPackage,
                                modifier = Modifier.testTag("clear_package_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Clear,
                                    contentDescription = localizedContext.getString(R.string.btn_clear_package),
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = TextPrimary
                    ),
                    isError = uiState.packageError != PackageInputError.NONE,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            onSavePackage()
                        }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = SlateOutline,
                        errorBorderColor = CoralError,
                        focusedLabelColor = EmeraldPrimary,
                        unfocusedLabelColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(14.dp)
                )

                if (uiState.packageError != PackageInputError.NONE) {
                    val errorMsg = when (uiState.packageError) {
                        PackageInputError.EMPTY ->
                            localizedContext.getString(R.string.target_package_error_empty)
                        PackageInputError.INVALID_FORMAT ->
                            localizedContext.getString(R.string.target_package_error_invalid)
                        PackageInputError.NONE -> ""
                    }
                    InlineAlertBanner(message = errorMsg)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (uiState.settings.targetPackageName.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(EmeraldContainer.copy(alpha = 0.7f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = localizedContext.getString(
                                    R.string.package_saved_chip,
                                    uiState.settings.targetPackageName
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldOnContainer
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    OutlinedButton(
                        onClick = {
                            focusManager.clearFocus()
                            onSavePackage()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("save_package_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SkyCyanSecondary.copy(alpha = 0.6f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            tint = SkyCyanSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = localizedContext.getString(R.string.btn_save_package),
                            color = SkyCyanSecondary
                        )
                    }
                }
            }
        }

        // Panel Options & Preview Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SlateSurface,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeading(
                    icon = Icons.Rounded.Tune,
                    title = localizedContext.getString(R.string.section_overlay_options),
                    tint = AmberWait
                )

                ToggleOptionRow(
                    title = localizedContext.getString(R.string.option_auto_loop_title),
                    subtitle = localizedContext.getString(R.string.option_auto_loop_desc),
                    checked = uiState.settings.autoRepeatTimer,
                    testTag = "auto_repeat_switch",
                    onCheckedChange = onAutoRepeatChanged
                )

                ToggleOptionRow(
                    title = localizedContext.getString(R.string.option_preview_mode_title),
                    subtitle = localizedContext.getString(R.string.option_preview_mode_desc),
                    checked = uiState.settings.previewEverywhere,
                    testTag = "preview_mode_switch",
                    onCheckedChange = onPreviewModeChanged
                )

                // Miniature static preview of what the floating widget looks like
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBg.copy(alpha = 0.8f))
                        .border(1.dp, SlateOutline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = localizedContext.getString(R.string.preview_card_title),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = localizedContext.getString(R.string.preview_card_note),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp),
                            color = TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SlateSurfaceElevated)
                            .border(1.dp, SlateOutline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = localizedContext.getString(R.string.overlay_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AmberWaitContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = localizedContext.getString(R.string.overlay_signal_wait),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = AmberWait
                                )
                            }
                            Text(
                                text = "00:${String.format("%02d", uiState.runtime.remainingSeconds)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = SkyCyanSecondary
                            )
                        }
                    }
                }
            }
        }

        // Primary Service Action Buttons
        if (uiState.runtime.isServiceRunning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onResetTimer,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("reset_timer_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SkyCyanSecondary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = SkyCyanSecondary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = localizedContext.getString(R.string.btn_reset_timer),
                        color = SkyCyanSecondary
                    )
                }

                Button(
                    onClick = onStopPanel,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(54.dp)
                        .testTag("stop_panel_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralError,
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = localizedContext.getString(R.string.btn_stop_panel))
                }
            }
        } else {
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onStartPanel()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("start_panel_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = ObsidianBg
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = localizedContext.getString(R.string.btn_start_panel),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateSurfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = EmeraldPrimary,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SlateSurfaceElevated
            )
        )
    }
}
