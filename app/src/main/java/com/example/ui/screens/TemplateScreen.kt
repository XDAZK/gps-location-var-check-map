package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.LocationPayloadData
import com.example.domain.MessageTemplateEngine
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalStatusColors
import com.example.ui.viewmodel.MainUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplateScreen(
    uiState: MainUiState,
    onSaveTemplate: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColors = LocalStatusColors.current
    var draftTemplate by rememberSaveable { mutableStateOf(uiState.config.messageTemplate) }
    var initializedFromConfig by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isConfigLoaded, uiState.config.messageTemplate) {
        if (uiState.isConfigLoaded && !initializedFromConfig) {
            draftTemplate = uiState.config.messageTemplate
            initializedFromConfig = true
        }
    }

    val previewData = remember(
        uiState.config.staffName,
        uiState.config.intervalMinutes,
        uiState.runtime.lastLatitude,
        uiState.runtime.lastLongitude,
        uiState.todaySuccessCount,
    ) {
        val lastLog = uiState.logs.firstOrNull { it.latitude != null && it.longitude != null }
        LocationPayloadData(
            timestampMillis = System.currentTimeMillis(),
            latitude = uiState.runtime.lastLatitude ?: lastLog?.latitude ?: 10.776889,
            longitude = uiState.runtime.lastLongitude ?: lastLog?.longitude ?: 106.700806,
            accuracyMeters = uiState.runtime.lastAccuracyMeters ?: lastLog?.accuracyMeters ?: 12f,
            address = uiState.runtime.lastAddress ?: lastLog?.address ?: "Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh",
            batteryPercent = lastLog?.batteryPercent ?: 86,
            countToday = uiState.todaySuccessCount + 1,
            mode = "Tự động (Mỗi ${uiState.config.intervalMinutes} phút)",
            staffName = uiState.config.staffName,
        )
    }

    val renderedPreview by remember(draftTemplate, previewData) {
        derivedStateOf { MessageTemplateEngine.render(draftTemplate, previewData) }
    }

    val hasUnsavedChanges = draftTemplate != uiState.config.messageTemplate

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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.template_screen_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Tùy biến nội dung tin nhắn gửi tới Zalo Bot với các biến vị trí tự động",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Preset selector row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.template_presets_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MessageTemplateEngine.PRESETS.forEach { preset ->
                            val isSelected = draftTemplate.trim() == preset.content.trim()
                            FilterChip(
                                selected = isSelected,
                                onClick = { draftTemplate = preset.content },
                                label = { Text(preset.title) },
                                leadingIcon = if (isSelected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                } else {
                                    null
                                },
                                modifier = Modifier.testTag("preset_${preset.id}"),
                            )
                        }
                    }
                }
            }

            // Template editor field
            item {
                OutlinedTextField(
                    value = draftTemplate,
                    onValueChange = { draftTemplate = it },
                    label = { Text(stringResource(R.string.template_editor_label)) },
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                    ),
                    minLines = 8,
                    maxLines = 16,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_editor_input"),
                )
            }

            // Dynamic placeholder variable chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.template_variables_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MessageTemplateEngine.VARIABLES.forEach { variable ->
                            SuggestionChip(
                                onClick = {
                                    draftTemplate = if (draftTemplate.endsWith(" ") || draftTemplate.endsWith("\n") || draftTemplate.isEmpty()) {
                                        draftTemplate + variable.token
                                    } else {
                                        "$draftTemplate ${variable.token}"
                                    }
                                },
                                label = {
                                    Text(
                                        text = "${variable.token} · ${variable.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                        ),
                                    )
                                },
                                modifier = Modifier.testTag("var_chip_${variable.token.trim('{', '}')}"),
                            )
                        }
                    }
                }
            }

            // Save / Reset buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            draftTemplate = MessageTemplateEngine.DEFAULT_TEMPLATE
                            onShowMessage("Đã đặt lại mẫu mặc định (bấm Lưu để áp dụng)")
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("reset_template_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mặc định")
                    }

                    Button(
                        onClick = { onSaveTemplate(draftTemplate) },
                        enabled = draftTemplate.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_template_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (hasUnsavedChanges) "Lưu mẫu tin" else "Đã lưu")
                    }
                }
            }

            // Live Zalo Chat Bubble Preview
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = statusColors.chatCanvas),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "LP",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.template_preview_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            StatusPill(
                                text = stringResource(R.string.template_preview_badge),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 4.dp,
                                topEnd = 18.dp,
                                bottomEnd = 18.dp,
                                bottomStart = 18.dp,
                            ),
                            color = statusColors.chatBubble,
                            tonalElevation = 1.dp,
                            shadowElevation = 1.dp,
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = renderedPreview,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.align(Alignment.End),
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}
