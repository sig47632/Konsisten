package com.example.ui.todos

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.DayHistoryEntity
import com.example.data.local.TodoEntity
import com.example.ui.components.KonsistenBackdrop
import com.example.ui.components.MinimalCard
import com.example.ui.components.ScreenHeader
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

@Composable
fun TodoStreakScreen(
    todoViewModel: TodoViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val todos by todoViewModel.todayTodos.collectAsStateWithLifecycle()
    val streakState by todoViewModel.streakState.collectAsStateWithLifecycle()
    val recentHistory by todoViewModel.recentHistory.collectAsStateWithLifecycle()
    val isAfter18 by todoViewModel.isAfter18.collectAsStateWithLifecycle()
    val countdownText by todoViewModel.countdownText.collectAsStateWithLifecycle()
    val feedback by todoViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTodo by remember { mutableStateOf<TodoEntity?>(null) }
    var deletingTodo by remember { mutableStateOf<TodoEntity?>(null) }

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        todoViewModel.clearFeedback()
    }

    val historyMap = remember(recentHistory) {
        recentHistory.associateBy { it.dateKey }
    }
    val last7Days = remember { DateUtils.lastSevenDaysKeys() }
    val total = todos.size
    val completed = todos.count { it.isCompleted }
    val progress = if (total == 0) 0f else completed.toFloat() / total.toFloat()

    KonsistenBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = AmberPrimary,
                    contentColor = ObsidianBg,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("todo_add_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.todo_add)
                    )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                ScreenHeader(
                    title = stringResource(R.string.todo_title),
                    subtitle = countdownText,
                    onBack = onBack
                )

                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Hero Streak Card
                    item {
                        MinimalCard(
                            modifier = Modifier.fillMaxWidth(),
                            padding = PaddingValues(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(AmberDim),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = stringResource(R.string.home_streak_title),
                                            tint = AmberPrimary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${streakState.currentStreak}",
                                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 40.sp),
                                                color = MaterialTheme.colorScheme.onBackground,
                                                modifier = Modifier.testTag("todo_streak_count")
                                            )
                                            Text(
                                                text = stringResource(R.string.home_streak_unit),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = AmberPrimary,
                                                modifier = Modifier.padding(bottom = 6.dp)
                                            )
                                        }
                                        Text(
                                            text = "${stringResource(R.string.todo_best_streak)}: ${streakState.bestStreak} hari",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // 7-day consistency dots
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                last7Days.forEach { dayKey ->
                                    val entry = historyMap[dayKey]
                                    val isToday = dayKey == DateUtils.todayKey()
                                    val done = entry?.allDone == true
                                    val partial = entry != null && entry.totalCount > 0 && !entry.allDone
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        done -> SageDim
                                                        partial -> CoralDim
                                                        else -> SurfaceElevated
                                                    }
                                                )
                                                .border(
                                                    width = if (isToday) 1.5.dp else 1.dp,
                                                    color = when {
                                                        done -> SageAccent
                                                        isToday -> AmberPrimary
                                                        partial -> CoralAlert.copy(alpha = 0.6f)
                                                        else -> SurfaceBorder
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (done) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = SageAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = DateUtils.shortDayLabel(dayKey),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isToday) AmberPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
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
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$completed dari $total todo selesai hari ini",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Post-18:00 Lock Banner
                    if (isAfter18) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(CoralDim)
                                    .border(1.dp, CoralAlert.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                                    .testTag("todo_lock_banner"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = CoralAlert,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.todo_lock_notice),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoralAlert
                                )
                            }
                        }
                    }

                    // Todo List Header
                    item {
                        Text(
                            text = "Daftar Hari Ini",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                        )
                    }

                    if (todos.isEmpty()) {
                        item {
                            MinimalCard(
                                modifier = Modifier.fillMaxWidth(),
                                padding = PaddingValues(28.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.TaskAlt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = "Belum ada todo hari ini",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "Tekan tombol + untuk menambahkan target harianmu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(todos, key = { it.id }) { item ->
                            TodoItemRow(
                                todo = item,
                                isDeleteLocked = isAfter18,
                                onToggle = { todoViewModel.toggleTodo(item) },
                                onEdit = { editingTodo = item },
                                onDelete = { deletingTodo = item },
                                onLockedTap = { todoViewModel.deleteTodo(item) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        TodoInputDialog(
            title = stringResource(R.string.todo_add),
            initialText = "",
            onDismiss = { showAddDialog = false },
            onSave = {
                todoViewModel.addTodo(it)
                showAddDialog = false
            }
        )
    }

    val editTarget = editingTodo
    if (editTarget != null) {
        TodoInputDialog(
            title = stringResource(R.string.todo_edit),
            initialText = editTarget.title,
            onDismiss = { editingTodo = null },
            onSave = {
                todoViewModel.editTodo(editTarget, it)
                editingTodo = null
            }
        )
    }

    val deleteTarget = deletingTodo
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deletingTodo = null },
            containerColor = SurfaceElevated,
            title = { Text(stringResource(R.string.todo_delete_confirm_title)) },
            text = { Text("\"${deleteTarget.title}\"\n\n${stringResource(R.string.todo_delete_confirm_msg)}") },
            confirmButton = {
                TextButton(
                    onClick = {
                        todoViewModel.deleteTodo(deleteTarget)
                        deletingTodo = null
                    },
                    modifier = Modifier.testTag("todo_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete), color = CoralAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTodo = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun TodoItemRow(
    todo: TodoEntity,
    isDeleteLocked: Boolean,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onLockedTap: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(
                width = 1.dp,
                color = if (todo.isCompleted) SageAccent.copy(alpha = 0.28f) else SurfaceBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onToggle)
            .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .testTag("todo_item_${todo.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                imageVector = if (todo.isCompleted) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Rounded.RadioButtonUnchecked
                },
                contentDescription = todo.title,
                tint = if (todo.isCompleted) SageAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = todo.title,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (todo.isCompleted) FontWeight.Normal else FontWeight.Medium,
                textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = if (todo.isCompleted) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onEdit,
            modifier = Modifier.testTag("todo_edit_${todo.id}")
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.todo_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
        if (isDeleteLocked) {
            IconButton(
                onClick = onLockedTap,
                modifier = Modifier.testTag("todo_locked_${todo.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.todo_cannot_delete_after_18),
                    tint = CoralAlert.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("todo_delete_${todo.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TodoInputDialog(
    title: String,
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.todo_input_hint)) },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberPrimary,
                    unfocusedBorderColor = SurfaceBorder,
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("todo_input_field")
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("todo_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
