package com.personalkanban.app.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personalkanban.app.BuildConfig
import com.personalkanban.app.domain.model.ReminderPresets
import com.personalkanban.app.domain.model.ThemeMode
import com.personalkanban.app.ui.components.DateTimeFormatters
import com.personalkanban.app.ui.components.OpenGoogleDriveDocument

enum class SettingsSection(val title: String) {
    APPEARANCE("Внешний вид"),
    NOTIFICATIONS("Уведомления и напоминания"),
    SYNC("Резервное копирование"),
    UPDATES("Обновления приложения"),
    DATA("Данные и кэш")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenSection: (SettingsSection) -> Unit,
    onOpenArchiveTrash: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenEpics: () -> Unit,
    onOpenStats: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenArchiveTrash,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Archive, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Архив/Корзина")
                }
                OutlinedButton(
                    onClick = onOpenCustomers,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.PeopleOutline, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Заказчики")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenEpics,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.FolderOpen, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Тематики")
                }
                OutlinedButton(
                    onClick = onOpenStats,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.BarChart, null)
                    Spacer(Modifier.width(4.dp))
                    Text("Статистика")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            SettingsMenuItem(
                icon = Icons.Outlined.Palette,
                title = SettingsSection.APPEARANCE.title,
                subtitle = "${state.settings.themeMode.displayName} · ${if (state.settings.compactCards) "Компактные карточки" else "Обычные карточки"}",
                onClick = { onOpenSection(SettingsSection.APPEARANCE) }
            )
            SettingsMenuItem(
                icon = Icons.Outlined.NotificationsActive,
                title = SettingsSection.NOTIFICATIONS.title,
                subtitle = if (state.settings.notificationsEnabled) "Включены" else "Отключены",
                onClick = { onOpenSection(SettingsSection.NOTIFICATIONS) }
            )
            SettingsMenuItem(
                icon = Icons.Outlined.CloudSync,
                title = SettingsSection.SYNC.title,
                subtitle = state.settings.lastSyncStatus.displayName,
                onClick = { onOpenSection(SettingsSection.SYNC) }
            )
            SettingsMenuItem(
                icon = Icons.Outlined.SystemUpdate,
                title = SettingsSection.UPDATES.title,
                subtitle = "Версия ${BuildConfig.VERSION_NAME}",
                onClick = { onOpenSection(SettingsSection.UPDATES) }
            )
            SettingsMenuItem(
                icon = Icons.Outlined.Storage,
                title = SettingsSection.DATA.title,
                subtitle = "Экспорт JSON/CSV, импорт, очистка кэша",
                onClick = { onOpenSection(SettingsSection.DATA) }
            )
        }
    }
}

@Composable
private fun SettingsMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsDetailScreen(
    section: SettingsSection,
    viewModel: SettingsViewModel,
    autoCheckUpdates: Boolean = false,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var customMinutesInput by remember(state.settings.customReminderMinutes) {
        mutableStateOf(state.settings.customReminderMinutes?.toString().orEmpty())
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.handleGoogleSignInResult(result.data)
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.setNotificationsEnabled(granted)
    }

    val importDumpLauncher = rememberLauncherForActivityResult(
        contract = OpenGoogleDriveDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreFromDumpUri(uri)
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.restoreFromDumpUri(uri)
        }
    }

    val snackbarScope = rememberCoroutineScope()
    val currentSnackbar = snackbarHostState.currentSnackbarData
    LaunchedEffect(currentSnackbar) {
        if (currentSnackbar != null) {
            delay(3_000L)
            currentSnackbar.dismiss()
        }
    }

    LaunchedEffect(autoCheckUpdates, section) {
        if (section == SettingsSection.UPDATES && autoCheckUpdates) {
            viewModel.checkForUpdates()
        }
    }

    LaunchedEffect(Unit) {
        var snackbarJob: Job? = null
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.ShowMessage -> {
                    snackbarJob?.cancel()
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarJob = snackbarScope.launch {
                        snackbarHostState.showSnackbar(event.message, duration = SnackbarDuration.Indefinite)
                    }
                }
                is SettingsEvent.ShareFile -> {
                    val uri = viewModel.createFileUri(event.file)
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = event.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, event.title))
                }
                is SettingsEvent.SendDumpToDrive -> {
                    val uri = viewModel.createFileUri(event.file)
                    val driveIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "TaskFlow Backup")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        setPackage("com.google.android.apps.docs")
                    }
                    if (driveIntent.resolveActivity(context.packageManager) != null) {
                        context.startActivity(driveIntent)
                    } else {
                        val fallback = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "TaskFlow Backup")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(fallback, "Сохранить дамп в Google Диск"))
                    }
                }
                is SettingsEvent.InstallApk -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                        val settingsIntent = Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(settingsIntent)
                    } else {
                        val uri = viewModel.createFileUri(event.file)
                        val installIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(installIntent)
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                key(data) {
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.StartToEnd || value == SwipeToDismissBoxValue.EndToStart) {
                                data.dismiss()
                                true
                            } else {
                                false
                            }
                        }
                    )
                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {},
                        content = { Snackbar(snackbarData = data) }
                    )
                }
            }
        },
        topBar = {
            TopAppBar(
                title = { Text(section.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (section) {
                SettingsSection.APPEARANCE -> {
                    Text("Тема оформления", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = state.settings.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Компактные карточки", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Скрывает описание и лишние бейджи, помещается больше задач",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.settings.compactCards,
                            onCheckedChange = viewModel::setCompactCards
                        )
                    }
                }

                SettingsSection.NOTIFICATIONS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Локальные уведомления", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = state.settings.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setNotificationsEnabled(enabled)
                                }
                            }
                        )
                    }

                    Text("Интервалы напоминаний (можно выбрать несколько)", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ReminderPresets.defaultOptions.forEach { (minutes, label) ->
                            FilterChip(
                                selected = minutes in state.settings.reminderIntervalsMinutes,
                                onClick = { viewModel.toggleReminderInterval(minutes) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customMinutesInput,
                            onValueChange = { customMinutesInput = it.filter(Char::isDigit) },
                            label = { Text("Свой интервал (минут до срока)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = {
                            viewModel.setCustomReminderMinutes(customMinutesInput.toIntOrNull())
                        }) {
                            Text("Задать")
                        }
                    }
                }

                SettingsSection.SYNC -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = state.settings.googleAccountEmail?.let { "Аккаунт: $it" } ?: "Локальный режим / дамп-файл",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Статус: ${state.settings.lastSyncStatus.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            state.settings.lastSyncAt?.let { ts ->
                                Text(
                                    text = "Последнее сохранение: ${DateTimeFormatters.formatTimestamp(ts)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            state.settings.lastSyncError?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (state.settings.googleAccountEmail == null) {
                        Button(
                            onClick = viewModel::sendDumpToGoogleDrive,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.CloudSync, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Отправить дамп в Google Диск")
                        }
                        OutlinedButton(
                            onClick = { importDumpLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.CloudDownload, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Загрузить дамп из Google Диска")
                        }
                        TextButton(
                            onClick = { googleSignInLauncher.launch(viewModel.getGoogleSignInIntent()) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("OAuth-синхронизация (требует SHA-1 в Google Cloud)")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.syncNow(createSnapshot = false) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Синхронизировать")
                            }
                            OutlinedButton(
                                onClick = { viewModel.syncNow(createSnapshot = true) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Создать копию")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = viewModel::verifyBackupIntegrity,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Проверить копию")
                            }
                            OutlinedButton(
                                onClick = { viewModel.requestRestore(null) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Восстановить")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = viewModel::loadSnapshots,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.CloudDownload, null)
                                Spacer(Modifier.width(4.dp))
                                Text("История копий")
                            }
                            TextButton(
                                onClick = viewModel::disconnectGoogleAccount,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Отключить", color = MaterialTheme.colorScheme.error)
                            }
                        }

                        if (state.snapshots.isNotEmpty()) {
                            Text("Доступные резервные копии:", style = MaterialTheme.typography.labelMedium)
                            state.snapshots.forEach { snap ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = snap.fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { viewModel.requestRestore(snap.fileId) }) {
                                        Text("Восстановить")
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSection.UPDATES -> {
                    Text(
                        text = "Текущая версия: ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Button(
                        onClick = viewModel::checkForUpdates,
                        enabled = !state.checkingUpdate,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (state.checkingUpdate) {
                            CircularProgressIndicator(modifier = Modifier.height(18.dp).width(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.SystemUpdate, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Проверить обновления")
                        }
                    }

                    state.updateStatusMessage?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    state.availableRelease?.let { release ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Новая версия: ${release.versionName}", style = MaterialTheme.typography.titleSmall)
                                if (release.releaseNotes.isNotBlank()) {
                                    Text(release.releaseNotes, style = MaterialTheme.typography.bodySmall)
                                }
                                state.downloadProgressPercent?.let { pct ->
                                    if (pct < 0) {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        Text("Загрузка...", style = MaterialTheme.typography.labelSmall)
                                    } else {
                                        LinearProgressIndicator(
                                            progress = { pct / 100f },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text("Загрузка: $pct%", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Button(
                                    onClick = { viewModel.downloadAndInstallUpdate(release) },
                                    enabled = state.downloadProgressPercent == null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Скачать и установить")
                                }
                            }
                        }
                    }
                }

                SettingsSection.DATA -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = viewModel::exportJson,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Экспорт JSON")
                        }
                        OutlinedButton(
                            onClick = viewModel::exportCsv,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Экспорт CSV")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                importJsonLauncher.launch(
                                    arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Импорт JSON")
                        }
                        OutlinedButton(
                            onClick = viewModel::clearLocalCache,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Очистить кэш")
                        }
                    }
                }
            }
        }
    }

    if (state.showOverwriteConfirmDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissOverwriteConfirm,
            title = { Text("Есть несинхронизированные изменения") },
            text = {
                Text("На устройстве есть локальные изменения, которые ещё не отправлены в Google Drive. Перезаписать их резервной копией?")
            },
            confirmButton = {
                Button(onClick = { viewModel.requestRestore(state.pendingRestoreFileId, force = true) }) {
                    Text("Перезаписать")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissOverwriteConfirm) {
                    Text("Отмена")
                }
            }
        )
    }
}
