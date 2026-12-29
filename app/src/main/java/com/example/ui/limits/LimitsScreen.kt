package com.example.ui.limits

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.repository.AppUsageEntry
import com.example.data.repository.InstalledApp
import com.example.ui.components.AppIconImage
import com.example.ui.components.KonsistenBackdrop
import com.example.ui.components.MinimalCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SageAccent
import com.example.ui.theme.SageDim
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.util.DateUtils
import com.example.util.PermissionStatusSnapshot
import com.example.util.PermissionUtils
import kotlin.math.roundToInt

@Composable
fun LimitsScreen(
    limitsViewModel: LimitsViewModel,
    installedApps: List<InstalledApp>,
    permSnapshot: PermissionStatusSnapshot,
    initialLimitTarget: InstalledApp?,
    onClearInitialTarget: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val entries by limitsViewModel.entries.collectAsStateWithLifecycle()
    val totalMinutes by limitsViewModel.totalMinutesToday.collectAsStateWithLifecycle()

    var editingEntry by remember { mutableStateOf<AppUsageEntry?>(null) }

    LaunchedEffect(installedApps, permSnapshot.hasUsageStats) {
        limitsViewModel.refresh(installedApps)
    }

    LaunchedEffect(initialLimitTarget, entries) {
        if (initialLimitTarget != null) {
            val found = entries.find { it.packageName == initialLimitTarget.packageName }
                ?: AppUsageEntry(
                    packageName = initialLimitTarget.packageName,
                    label = initialLimitTarget.label,
                    usedMinutes = 0,
                    usedMillis = 0L,
                    limitMinutes = null
                )
            editingEntry = found
            onClearInitialTarget()
        }
    }

    val topFive = remember(entries) {
        entries.filter { it.usedMillis > 0 }.sortedByDescending { it.usedMillis }.take(5)
    }

    KonsistenBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenHeader(
                title = stringResource(R.string.limits_title),
                subtitle = "Reset otomatis pukul 00.00",
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = { limitsViewModel.refresh(installedApps) },
                        modifier = Modifier.testTag("limits_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Permission warning banners
                if (!permSnapshot.hasUsageStats) {
                    item {
                        PermissionBannerCard(
                            title = stringResource(R.string.limits_no_permission_title),
                            description = stringResource(R.string.limits_no_permission_desc),
                            buttonText = stringResource(R.string.limits_open_settings),
                            onClick = { PermissionUtils.openUsageAccessSettings(context) }
                        )
                    }
                } else if (!permSnapshot.hasAccessibility) {
                    item {
                        PermissionBannerCard(
                            title = "Layanan Pemblokir Belum Aktif",
                            description = "Aktifkan Layanan Aksesibilitas agar aplikasi yang habis waktu otomatis diblokir sampai besok, termasuk dari notifikasi.",
                            buttonText = "Aktifkan Aksesibilitas",
                            onClick = { PermissionUtils.openAccessibilitySettings(context) }
                        )
                    }
                }

                // Hero Total Screen Time + Bar Chart
                item {
                    MinimalCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = PaddingValues(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.limits_today_total),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = DateUtils.formatMinutes(totalMinutes),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.testTag("limits_total_time_text")
                                )
                            }
                            StatusPill(
                                text = "${entries.count { it.limitMinutes != null }} dibatasi",
                                dotColor = AmberPrimary,
                                containerColor = AmberDim,
                                contentColor = AmberPrimary
                            )
                        }

                        if (topFive.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = stringResource(R.string.limits_top_apps),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            UsageBarChart(topApps = topFive)
                        }
                    }
                }

                item {
                    Text(
                        text = "Aplikasi & Batas Harian",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                    )
                }

                items(entries, key = { it.packageName }) { entry ->
                    AppUsageLimitRow(
                        entry = entry,
                        iconLoader = { limitsViewModel.loadIcon(it) },
                        onClick = { editingEntry = entry }
                    )
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    val target = editingEntry
    if (target != null) {
        LimitEditorDialog(
            entry = target,
            onDismiss = { editingEntry = null },
            onSave = { minutes ->
                limitsViewModel.setLimit(target.packageName, target.label, minutes, installedApps)
                editingEntry = null
            },
            onRemove = {
                limitsViewModel.removeLimit(target.packageName, installedApps)
                editingEntry = null
            }
        )
    }
}

@Composable
private fun UsageBarChart(topApps: List<AppUsageEntry>) {
    val maxMillis = remember(topApps) {
        (topApps.maxOfOrNull { it.usedMillis } ?: 1L).coerceAtLeast(1L)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        topApps.forEach { app ->
            val ratio = (app.usedMillis.toFloat() / maxMillis.toFloat()).coerceIn(0.05f, 1f)
            val barColor = when {
                app.isBlocked -> CoralAlert
                app.isWarningZone -> AmberPrimary
                else -> SageAccent
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(90.dp)
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                ) {
                    drawRoundRect(
                        color = SurfaceElevated,
                        cornerRadius = CornerRadius(8f, 8f),
                        size = size
                    )
                    drawRoundRect(
                        color = barColor,
                        cornerRadius = CornerRadius(8f, 8f),
                        topLeft = Offset.Zero,
                        size = Size(width = size.width * ratio, height = size.height)
                    )
                }
                Text(
                    text = DateUtils.formatMinutes(app.usedMinutes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(54.dp)
                )
            }
        }
    }
}

@Composable
private fun AppUsageLimitRow(
    entry: AppUsageEntry,
    iconLoader: suspend (String) -> androidx.compose.ui.graphics.ImageBitmap?,
    onClick: () -> Unit
) {
    val progress = entry.limitMinutes?.let { limit ->
        (entry.usedMinutes.toFloat() / limit.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    } ?: 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceCard)
            .border(
                width = 1.dp,
                color = when {
                    entry.isBlocked -> CoralAlert.copy(alpha = 0.5f)
                    entry.isWarningZone -> AmberPrimary.copy(alpha = 0.5f)
                    else -> SurfaceBorder
                },
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("limit_row_${entry.packageName}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            AppIconImage(
                packageName = entry.packageName,
                label = entry.label,
                iconLoader = iconLoader,
                size = 44.dp,
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (entry.limitMinutes != null) {
                    "${DateUtils.formatMinutes(entry.usedMinutes)} / ${DateUtils.formatMinutes(entry.limitMinutes)}"
                } else {
                    "Hari ini: ${DateUtils.formatMinutes(entry.usedMinutes)}"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when {
                entry.isBlocked -> StatusPill(
                    text = "Diblokir",
                    dotColor = CoralAlert,
                    containerColor = CoralDim,
                    contentColor = CoralAlert
                )
                entry.isWarningZone -> StatusPill(
                    text = "Sisa ${entry.remainingMinutes}m",
                    dotColor = AmberPrimary,
                    containerColor = AmberDim,
                    contentColor = AmberPrimary
                )
                entry.limitMinutes != null -> StatusPill(
                    text = "Aktif",
                    dotColor = SageAccent,
                    containerColor = SageDim,
                    contentColor = SageAccent
                )
                else -> Icon(
                    imageVector = Icons.Rounded.HourglassBottom,
                    contentDescription = stringResource(R.string.limits_set_limit),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (entry.limitMinutes != null) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
                color = when {
                    entry.isBlocked -> CoralAlert
                    entry.isWarningZone -> AmberPrimary
                    else -> SageAccent
                },
                trackColor = SurfaceElevated,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun PermissionBannerCard(
    title: String,
    description: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(AmberDim)
            .border(1.dp, AmberPrimary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = AmberPrimary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = AmberPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = ObsidianBg
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(buttonText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun LimitEditorDialog(
    entry: AppUsageEntry,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
    onRemove: () -> Unit
) {
    val presets = listOf(15, 30, 45, 60, 90, 120)
    var sliderValue by remember(entry) {
        mutableFloatStateOf((entry.limitMinutes ?: 30).toFloat())
    }
    val selectedMinutes = sliderValue.roundToInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Column {
                Text(entry.label, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Batas harian (peringatan di sisa 5 menit)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = DateUtils.formatMinutes(selectedMinutes),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
                    color = AmberPrimary
                )
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 5f..240f,
                    steps = 46,
                    colors = SliderDefaults.colors(
                        thumbColor = AmberPrimary,
                        activeTrackColor = AmberPrimary,
                        inactiveTrackColor = SurfaceBorder
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.take(3).forEach { min ->
                        FilterChip(
                            selected = selectedMinutes == min,
                            onClick = { sliderValue = min.toFloat() },
                            label = { Text("${min}m") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberDim,
                                selectedLabelColor = AmberPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.drop(3).forEach { min ->
                        FilterChip(
                            selected = selectedMinutes == min,
                            onClick = { sliderValue = min.toFloat() },
                            label = { Text("${min}m") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberDim,
                                selectedLabelColor = AmberPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedMinutes) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("limit_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            Row {
                if (entry.limitMinutes != null) {
                    TextButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("limit_remove_button")
                    ) {
                        Text(stringResource(R.string.limits_remove_limit), color = CoralAlert)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    )
}
