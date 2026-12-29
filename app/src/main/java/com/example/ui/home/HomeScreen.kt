package com.example.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.PreferencesManager
import com.example.data.local.StreakState
import com.example.data.local.TodoEntity
import com.example.data.repository.InstalledApp
import com.example.data.repository.WeatherState
import com.example.ui.components.AppIconImage
import com.example.ui.components.KonsistenBackdrop
import com.example.ui.components.MinimalCard
import com.example.ui.components.StatusPill
import com.example.ui.components.weatherIconForCode
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralDim
import com.example.ui.theme.SageAccent
import com.example.ui.theme.SageDim
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import kotlin.math.roundToInt

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    homeViewModel: HomeViewModel,
    todos: List<TodoEntity>,
    streakState: StreakState,
    missingCorePermissions: Int,
    onToggleTodo: (TodoEntity) -> Unit,
    onOpenApps: () -> Unit,
    onOpenTodos: () -> Unit,
    onOpenLimits: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onDockAppLongPress: (InstalledApp) -> Unit
) {
    val clockText by homeViewModel.clockText.collectAsStateWithLifecycle()
    val dateText by homeViewModel.dateText.collectAsStateWithLifecycle()
    val isAfter18 by homeViewModel.isAfter18.collectAsStateWithLifecycle()
    val weather by homeViewModel.weather.collectAsStateWithLifecycle()
    val showWeather by homeViewModel.showWeatherWidget.collectAsStateWithLifecycle()
    val dockApps by homeViewModel.dockApps.collectAsStateWithLifecycle()

    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    KonsistenBackdrop(
        modifier = Modifier.pointerInput(Unit) {
            detectVerticalDragGestures(
                onDragStart = { dragAccumulated = 0f },
                onVerticalDrag = { _, dragAmount ->
                    dragAccumulated += dragAmount
                    if (dragAccumulated < -120f) {
                        dragAccumulated = 0f
                        onOpenApps()
                    }
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar & Clock Hero
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.4.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (missingCorePermissions > 0) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(AmberDim)
                                    .clickable { onOpenPermissions() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("home_permissions_alert_chip"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = stringResource(R.string.nav_permissions),
                                    tint = AmberPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$missingCorePermissions Izin",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberPrimary
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.nav_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Large Minimalist Clock
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 72.sp,
                        lineHeight = 74.sp,
                        fontWeight = FontWeight.Light
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("home_clock_text")
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (showWeather) {
                    Spacer(modifier = Modifier.height(14.dp))
                    WeatherPill(
                        weather = weather,
                        onRefresh = { homeViewModel.refreshWeather(forceRefresh = true) }
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                // Streak & Daily Todo Preview Card
                StreakAndTodoCard(
                    todos = todos,
                    streakState = streakState,
                    isAfter18 = isAfter18,
                    onToggleTodo = onToggleTodo,
                    onOpenTodos = onOpenTodos
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Quick Navigation Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Apps,
                        label = stringResource(R.string.nav_apps),
                        onClick = onOpenApps,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_apps")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.HourglassBottom,
                        label = stringResource(R.string.nav_limits),
                        onClick = onOpenLimits,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_limits")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.FolderOpen,
                        label = stringResource(R.string.nav_files),
                        onClick = onOpenFiles,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_files")
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Shield,
                        label = stringResource(R.string.nav_permissions),
                        onClick = onOpenPermissions,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_quick_permissions")
                    )
                }
            }

            // Bottom 5-App Dock + Swipe Hint
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onOpenApps() }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("home_drawer_hint"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(SurfaceBorder)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                DockBar(
                    dockApps = dockApps,
                    iconLoader = { homeViewModel.loadIcon(it) },
                    onAppClick = { homeViewModel.launchApp(it.packageName) },
                    onAppLongPress = onDockAppLongPress,
                    onEmptySlotClick = onOpenApps
                )
            }
        }
    }
}

@Composable
private fun WeatherPill(
    weather: WeatherState,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(SurfaceCard)
            .border(1.dp, SurfaceBorder, CircleShape)
            .clickable { onRefresh() }
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .testTag("home_weather_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (weather.isLoading && weather.temperatureC == null) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = AmberPrimary
            )
        } else {
            Icon(
                imageVector = weatherIconForCode(weather.weatherCode, weather.isOffline),
                contentDescription = weather.description,
                tint = if (weather.isOffline && weather.temperatureC == null) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    AmberPrimary
                },
                modifier = Modifier.size(18.dp)
            )
        }
        val tempLabel = weather.temperatureC?.let { "${it.roundToInt()}°C" } ?: "--°"
        Text(
            text = tempLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "${weather.description} · ${weather.cityName}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.action_refresh),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .size(15.dp)
        )
    }
}

@Composable
private fun StreakAndTodoCard(
    todos: List<TodoEntity>,
    streakState: StreakState,
    isAfter18: Boolean,
    onToggleTodo: (TodoEntity) -> Unit,
    onOpenTodos: () -> Unit
) {
    val total = todos.size
    val completed = todos.count { it.isCompleted }
    val progress = if (total == 0) 0f else completed.toFloat() / total.toFloat()

    MinimalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_streak_todo_card"),
        padding = PaddingValues(18.dp),
        onClick = onOpenTodos
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(AmberDim),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = stringResource(R.string.home_streak_title),
                        tint = AmberPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${streakState.currentStreak}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.home_streak_unit),
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberPrimary,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.home_streak_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isAfter18 && total > 0 && completed < total) {
                StatusPill(
                    text = stringResource(R.string.home_lock_after_18),
                    dotColor = CoralAlert,
                    containerColor = CoralDim,
                    contentColor = CoralAlert
                )
            } else if (total > 0 && completed == total) {
                StatusPill(
                    text = stringResource(R.string.home_all_done),
                    dotColor = SageAccent,
                    containerColor = SageDim,
                    contentColor = SageAccent
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.todo_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Todo Hari Ini",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$completed / $total selesai",
                style = MaterialTheme.typography.labelMedium,
                color = if (total > 0 && completed == total) SageAccent else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = if (total > 0 && completed == total) SageAccent else AmberPrimary,
            trackColor = SurfaceElevated,
            strokeCap = StrokeCap.Round
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (todos.isEmpty()) {
            Text(
                text = stringResource(R.string.home_todo_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val preview = todos.take(3)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                preview.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleTodo(item) }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isCompleted) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = item.title,
                            tint = if (item.isCompleted) SageAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (item.isCompleted) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAfter18 && !item.isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.todo_cannot_delete_after_18),
                                tint = CoralAlert.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                if (todos.size > 3) {
                    Text(
                        text = "+${todos.size - 3} todo lainnya",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberPrimary,
                        modifier = Modifier.padding(top = 4.dp, start = 30.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(1.dp, SurfaceBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DockBar(
    dockApps: List<InstalledApp>,
    iconLoader: suspend (String) -> androidx.compose.ui.graphics.ImageBitmap?,
    onAppClick: (InstalledApp) -> Unit,
    onAppLongPress: (InstalledApp) -> Unit,
    onEmptySlotClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceCard.copy(alpha = 0.92f))
            .border(1.dp, SurfaceBorder, RoundedCornerShape(24.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("home_dock_bar"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until PreferencesManager.MAX_DOCK_SLOTS) {
            val app = dockApps.getOrNull(index)
            if (app != null) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongPress(app) }
                        )
                        .testTag("dock_slot_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    AppIconImage(
                        packageName = app.packageName,
                        label = app.label,
                        iconLoader = iconLoader,
                        size = 48.dp,
                        cornerRadius = 14.dp
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceElevated.copy(alpha = 0.6f))
                        .border(1.dp, SurfaceBorder, RoundedCornerShape(16.dp))
                        .clickable { onEmptySlotClick() }
                        .testTag("dock_slot_empty_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.home_dock_empty_slot),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
