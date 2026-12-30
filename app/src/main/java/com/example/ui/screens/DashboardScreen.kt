package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.LocationLogEntity
import com.example.domain.MessageTemplateEngine
import com.example.ui.components.LogDetailDialog
import com.example.ui.components.LogItemCard
import com.example.ui.components.MetricTile
import com.example.ui.components.openInMaps
import com.example.ui.theme.HeroDarkOverlayEnd
import com.example.ui.theme.HeroDarkOverlayStart
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors
import com.example.ui.viewmodel.MainUiState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    hasLocationPermission: Boolean,
    hasNotificationPermission: Boolean,
    onToggleService: () -> Unit,
    onSendNow: () -> Unit,
    onRequestPermissions: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onDeleteLog: (Long) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val statusColors = LocalStatusColors.current
    var selectedLog by remember { mutableStateOf<LocationLogEntity?>(null) }

    // Live countdown ticker when service is running
    var remainingSeconds by remember { mutableLongStateOf(0L) }
    LaunchedEffect(uiState.runtime.isRunning, uiState.runtime.nextTriggerElapsedRealtime) {
        if (!uiState.runtime.isRunning || uiState.runtime.nextTriggerElapsedRealtime <= 0L) {
            remainingSeconds = 0L
            return@LaunchedEffect
        }
        while (true) {
            val diffMs = (uiState.runtime.nextTriggerElapsedRealtime - SystemClock.elapsedRealtime())
                .coerceAtLeast(0L)
            remainingSeconds = diffMs / 1000L
            delay(1_000L)
        }
    }

    val latestCoordLat = uiState.runtime.lastLatitude ?: uiState.logs.firstOrNull { it.latitude != null }?.latitude
    val latestCoordLng = uiState.runtime.lastLongitude ?: uiState.logs.firstOrNull { it.longitude != null }?.longitude
    val latestAccuracy = uiState.runtime.lastAccuracyMeters ?: uiState.logs.firstOrNull { it.accuracyMeters != null }?.accuracyMeters
    val recentLogs = remember(uiState.logs) { uiState.logs.take(3) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // App brand header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.app_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "Mỗi ${uiState.config.intervalMinutes} phút",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Hero Radar Status Card
            item {
                HeroTrackingCard(
                    isRunning = uiState.runtime.isRunning,
                    isSending = uiState.runtime.isSending,
                    remainingSeconds = remainingSeconds,
                    intervalMinutes = uiState.config.intervalMinutes,
                    lastLat = latestCoordLat,
                    lastLng = latestCoordLng,
                    lastAddress = uiState.runtime.lastAddress
                        ?: uiState.logs.firstOrNull { !it.address.isNullOrBlank() }?.address,
                    onToggleService = onToggleService,
                    onSendNow = onSendNow,
                    onOpenMap = {
                        if (latestCoordLat != null && latestCoordLng != null) {
                            openInMaps(context, latestCoordLat, latestCoordLng)
                        }
                    },
                )
            }

            // Permission reminder card if missing permissions
            item {
                AnimatedVisibility(visible = !hasLocationPermission || !hasNotificationPermission) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = statusColors.warningContainer),
                        border = BorderStroke(1.dp, statusColors.warning.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (!hasLocationPermission) Icons.Outlined.LocationOff else Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                tint = statusColors.warning,
                                modifier = Modifier.size(26.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!hasLocationPermission) {
                                        stringResource(R.string.permission_location_title)
                                    } else {
                                        stringResource(R.string.permission_notification_title)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (!hasLocationPermission) {
                                        stringResource(R.string.permission_location_desc)
                                    } else {
                                        stringResource(R.string.permission_notification_desc)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            FilledTonalButton(
                                onClick = onRequestPermissions,
                                modifier = Modifier.testTag("grant_permission_button"),
                            ) {
                                Text(stringResource(R.string.action_grant_permission))
                            }
                        }
                    }
                }
            }

            // 3 Metrics Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTile(
                        label = stringResource(R.string.metric_sent_today),
                        value = uiState.todaySuccessCount.toString(),
                        icon = Icons.Rounded.CheckCircle,
                        accentColor = statusColors.success,
                        containerColor = statusColors.successContainer,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = stringResource(R.string.metric_failed_total),
                        value = uiState.totalFailedCount.toString(),
                        icon = Icons.Outlined.ErrorOutline,
                        accentColor = statusColors.error,
                        containerColor = statusColors.errorContainer,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = stringResource(R.string.metric_accuracy),
                        value = latestAccuracy?.let { "±${it.toInt()}m" } ?: "--",
                        icon = Icons.Rounded.GpsFixed,
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Recent Activity Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.recent_activity),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (uiState.logs.isNotEmpty()) {
                        TextButton(
                            onClick = onNavigateToLogs,
                            modifier = Modifier.testTag("view_all_logs_button"),
                        ) {
                            Text(stringResource(R.string.view_all))
                        }
                    }
                }
            }

            if (recentLogs.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Radar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = stringResource(R.string.logs_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.logs_empty_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(recentLogs, key = { it.id }) { log ->
                    LogItemCard(
                        log = log,
                        onClick = { selectedLog = log },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }

    selectedLog?.let { log ->
        LogDetailDialog(
            log = log,
            onDismiss = { selectedLog = null },
            onDelete = {
                onDeleteLog(log.id)
                selectedLog = null
            },
            onCopied = { onShowMessage(context.getString(R.string.copied_to_clipboard)) },
        )
    }
}

@Composable
private fun HeroTrackingCard(
    isRunning: Boolean,
    isSending: Boolean,
    remainingSeconds: Long,
    intervalMinutes: Int,
    lastLat: Double?,
    lastLng: Double?,
    lastAddress: String?,
    onToggleService: () -> Unit,
    onSendNow: () -> Unit,
    onOpenMap: () -> Unit,
) {
    val statusColors = LocalStatusColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_radar)
    } else {
        null
    }

    val pulseTransition = rememberInfiniteTransition(label = "radar_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_scale",
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_alpha",
    )

    val countdownText = remember(remainingSeconds, isRunning, isSending) {
        when {
            isSending -> "--:--"
            isRunning -> {
                val m = remainingSeconds / 60
                val s = remainingSeconds % 60
                String.format(Locale.US, "%02d:%02d", m, s)
            }

            else -> String.format(Locale.US, "%02d:00", intervalMinutes)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(),
        ) {
            AsyncImage(
                model = R.drawable.img_hero_radar,
                contentDescription = stringResource(R.string.cd_hero_background),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(HeroDarkOverlayStart, HeroDarkOverlayEnd),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Status indicator row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isRunning) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .scale(pulseScale)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34D399)),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (isRunning) Color(0xFF34D399) else Color(0xFF94A3B8)),
                            )
                        }
                        Text(
                            text = when {
                                isSending -> stringResource(R.string.status_sending)
                                isRunning -> stringResource(R.string.status_running)
                                else -> stringResource(R.string.status_stopped)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                    }
                    if (lastLat != null && lastLng != null) {
                        IconButton(
                            onClick = onOpenMap,
                            modifier = Modifier.testTag("hero_open_map_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = stringResource(R.string.action_open_map),
                                tint = Color(0xFF93C5FD),
                            )
                        }
                    }
                }

                // Countdown Timer display
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isRunning) stringResource(R.string.next_ping_label) else "Chu kỳ thiết lập",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = Color.White,
                    )
                }

                // Last location snippet
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = if (lastLat != null) Color(0xFF34D399) else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (lastLat != null && lastLng != null) {
                            buildString {
                                append(MessageTemplateEngine.formatCoord(lastLat))
                                append(", ")
                                append(MessageTemplateEngine.formatCoord(lastLng))
                                if (!lastAddress.isNullOrBlank()) {
                                    append(" • ")
                                    append(lastAddress)
                                }
                            }
                        } else {
                            "Chưa có tọa độ GPS nào được gửi"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (lastLat != null) JetBrainsMonoFontFamily else MaterialTheme.typography.bodySmall.fontFamily,
                        ),
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onToggleService,
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .testTag("toggle_service_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) statusColors.error else Color(0xFF10B981),
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) {
                                stringResource(R.string.action_stop_service)
                            } else {
                                stringResource(R.string.action_start_service)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    FilledTonalButton(
                        onClick = onSendNow,
                        enabled = !isSending,
                        modifier = Modifier
                            .weight(0.95f)
                            .height(50.dp)
                            .testTag("send_now_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                            disabledContainerColor = Color.White.copy(alpha = 0.08f),
                            disabledContentColor = Color.White.copy(alpha = 0.5f),
                        ),
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_send_now),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
