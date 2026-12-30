package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.service.TrackingResume
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.MainUiState

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    hasLocationPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSaveSettings: (apiUrl: String, chatId: String, staffName: String, intervalMinutes: Int, highAccuracy: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var apiUrl by rememberSaveable { mutableStateOf(uiState.config.apiUrl) }
    var chatId by rememberSaveable { mutableStateOf(uiState.config.chatId) }
    var staffName by rememberSaveable { mutableStateOf(uiState.config.staffName) }
    var intervalMinutes by rememberSaveable { mutableIntStateOf(uiState.config.intervalMinutes) }
    var highAccuracy by rememberSaveable { mutableStateOf(uiState.config.highAccuracy) }
    var showApiUrl by rememberSaveable { mutableStateOf(false) }
    var initializedFromConfig by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isConfigLoaded) {
        if (uiState.isConfigLoaded && !initializedFromConfig) {
            apiUrl = uiState.config.apiUrl
            chatId = uiState.config.chatId
            staffName = uiState.config.staffName
            intervalMinutes = uiState.config.intervalMinutes
            highAccuracy = uiState.config.highAccuracy
            initializedFromConfig = true
        }
    }

    val intervalPresets = listOf(1, 5, 10, 15, 30, 60)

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
                        text = stringResource(R.string.settings_screen_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Thông tin endpoint được lưu cục bộ an toàn trong DataStore",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                BootResumeCard(hasLocationPermission, onRequestPermissions, onShowMessage)
            }

            // API connection section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_api_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        OutlinedTextField(
                            value = apiUrl,
                            onValueChange = { apiUrl = it },
                            label = { Text(stringResource(R.string.settings_api_url_label)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Link, contentDescription = null)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showApiUrl = !showApiUrl },
                                    modifier = Modifier.testTag("toggle_api_url_visibility"),
                                ) {
                                    Icon(
                                        imageVector = if (showApiUrl) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = stringResource(R.string.cd_toggle_visibility),
                                    )
                                }
                            },
                            visualTransformation = if (showApiUrl) VisualTransformation.None else PasswordVisualTransformation(),
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_api_url_input"),
                        )

                        OutlinedTextField(
                            value = chatId,
                            onValueChange = { chatId = it },
                            label = { Text(stringResource(R.string.settings_chat_id_label)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Tag, contentDescription = null)
                            },
                            supportingText = {
                                Text(stringResource(R.string.settings_chat_id_hint))
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_chat_id_input"),
                        )

                        OutlinedTextField(
                            value = staffName,
                            onValueChange = { staffName = it },
                            label = { Text(stringResource(R.string.settings_staff_label)) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Person, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_staff_input"),
                        )
                    }
                }
            }

            // Schedule & Accuracy section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_schedule_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Text(
                            text = "${stringResource(R.string.settings_interval_label)}: $intervalMinutes phút",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            intervalPresets.forEach { mins ->
                                FilterChip(
                                    selected = intervalMinutes == mins,
                                    onClick = { intervalMinutes = mins },
                                    label = {
                                        Text(
                                            text = "${mins}p",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                            ),
                                        )
                                    },
                                    modifier = Modifier.testTag("interval_chip_$mins"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GpsFixed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_high_accuracy_label),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_high_accuracy_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Switch(
                                checked = highAccuracy,
                                onCheckedChange = { highAccuracy = it },
                                modifier = Modifier.testTag("high_accuracy_switch"),
                            )
                        }
                    }
                }
            }

            // Save Button
            item {
                Button(
                    onClick = {
                        onSaveSettings(apiUrl, chatId, staffName, intervalMinutes, highAccuracy)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_settings_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.action_save))
                }
            }

            // Battery Optimization Tips
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BatterySaver,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = stringResource(R.string.settings_battery_section),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = stringResource(R.string.settings_battery_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_battery_settings_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = "Tối ưu pin",
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null),
                                        )
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_app_settings_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Thông tin app",
                                    maxLines = 1,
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

@Composable
private fun BootResumeCard(
    hasLocationPermission: Boolean,
    requestLocation: () -> Unit,
    showMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val resume = remember(context) { TrackingResume(context) }
    var enabled by remember { mutableStateOf(resume.enabled) }
    var bootStatus by remember { mutableStateOf(resume.status()) }
    var permitted by remember { mutableStateOf(resume.hasPermission()) }
    val background = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permitted = resume.hasPermission()
    }
    LifecycleResumeEffect(context) {
        bootStatus = resume.status()
        permitted = resume.hasPermission()
        onPauseOrDispose { }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Tự chạy sau khi khởi động lại máy",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Switch(checked = enabled, onCheckedChange = { checked ->
                    if (resume.setEnabled(checked)) enabled = checked
                    else showMessage("Không lưu được tùy chọn tự chạy.")
                })
            }
            Text(
                "Tự gửi vị trí trong nền sau khi mở khóa máy. Bấm Dừng chỉ dừng đến lần khởi động máy tiếp theo.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (enabled) {
                Text(bootStatus, style = MaterialTheme.typography.bodySmall)
            }
            if (enabled && !permitted) {
                Text(
                    "Chưa thể tự chạy. Trong Quyền → Vị trí, chọn “Luôn cho phép”.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = {
                    when {
                        !hasLocationPermission -> requestLocation()
                        Build.VERSION.SDK_INT == Build.VERSION_CODES.Q ->
                            background.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        else -> context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                        )
                    }
                }) { Text("Cấp quyền vị trí") }
            }
        }
    }
}
