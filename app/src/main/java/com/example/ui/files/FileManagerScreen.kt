package com.example.ui.files

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.repository.FileCategory
import com.example.data.repository.FileEntry
import com.example.ui.components.KonsistenBackdrop
import com.example.ui.components.MinimalCard
import com.example.ui.components.ScreenHeader
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SageAccent
import com.example.ui.theme.SageDim
import com.example.ui.theme.SkyDim
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.util.DateUtils
import com.example.util.PermissionUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileManagerScreen(
    filesViewModel: FilesViewModel,
    hasStorageAccess: Boolean,
    onRefreshPermissions: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        if (!filesViewModel.navigateUp()) {
            onBack()
        }
    }

    val context = LocalContext.current
    val selectedCategory by filesViewModel.selectedCategory.collectAsStateWithLifecycle()
    val currentPath by filesViewModel.currentPath.collectAsStateWithLifecycle()
    val searchQuery by filesViewModel.searchQuery.collectAsStateWithLifecycle()
    val entries by filesViewModel.entries.collectAsStateWithLifecycle()
    val isLoading by filesViewModel.isLoading.collectAsStateWithLifecycle()
    val clipboard by filesViewModel.clipboard.collectAsStateWithLifecycle()
    val feedback by filesViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var actionTarget by remember { mutableStateOf<FileEntry?>(null) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<FileEntry?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }

    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshPermissions()
        filesViewModel.refresh()
    }

    LaunchedEffect(hasStorageAccess) {
        if (hasStorageAccess) filesViewModel.refresh()
    }

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        filesViewModel.clearFeedback()
    }

    val relativePath = remember(currentPath) {
        if (currentPath == filesViewModel.rootPath) {
            "Penyimpanan Internal"
        } else {
            currentPath.removePrefix(filesViewModel.rootPath).trimStart('/').replace("/", " › ")
        }
    }

    KonsistenBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                val clip = clipboard
                if (clip != null && selectedCategory == FileCategory.ALL) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceElevated)
                            .border(1.dp, SurfaceBorder)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (clip.mode == ClipboardMode.COPY) "Salin:" else "Pindah:",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberPrimary
                            )
                            Text(
                                text = clip.entry.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = { filesViewModel.clearClipboard() }) {
                            Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = { filesViewModel.pasteHere() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberPrimary,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier.testTag("files_paste_button")
                        ) {
                            Text(stringResource(R.string.files_paste_here))
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .navigationBarsPadding()
            ) {
                ScreenHeader(
                    title = stringResource(R.string.files_title),
                    subtitle = if (selectedCategory == FileCategory.ALL) relativePath else selectedCategory.label,
                    onBack = {
                        if (!filesViewModel.navigateUp()) onBack()
                    },
                    trailing = {
                        if (hasStorageAccess && selectedCategory == FileCategory.ALL) {
                            IconButton(
                                onClick = { showNewFolderDialog = true },
                                modifier = Modifier.testTag("files_new_folder_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CreateNewFolder,
                                    contentDescription = stringResource(R.string.files_new_folder),
                                    tint = AmberPrimary
                                )
                            }
                        }
                    }
                )

                if (!hasStorageAccess) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        MinimalCard(
                            modifier = Modifier.fillMaxWidth(),
                            padding = PaddingValues(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Akses Penyimpanan Diperlukan",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Aktifkan izin penyimpanan agar Konsisten dapat menjelajahi folder, menyalin, memindahkan, mengganti nama, dan menghapus file langsung di perangkat Anda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        PermissionUtils.openStorageSettings(context)
                                    } else {
                                        legacyPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_EXTERNAL_STORAGE,
                                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                                            )
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberPrimary,
                                    contentColor = ObsidianBg
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("files_grant_permission_button")
                            ) {
                                Text(stringResource(R.string.perm_enable))
                            }
                        }
                    }
                    return@Scaffold
                }

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { filesViewModel.updateSearch(it) },
                    placeholder = { Text(stringResource(R.string.files_search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { filesViewModel.updateSearch("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_close))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceCard,
                        unfocusedContainerColor = SurfaceCard,
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = SurfaceBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("files_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FileCategory.entries.forEach { cat ->
                        val selected = cat == selectedCategory
                        FilterChip(
                            selected = selected,
                            onClick = { filesViewModel.selectCategory(cat) },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberDim,
                                selectedLabelColor = AmberPrimary,
                                containerColor = SurfaceCard,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SurfaceBorder,
                                selectedBorderColor = AmberPrimary.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier.testTag("files_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                when {
                    isLoading -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = AmberPrimary)
                    }

                    entries.isEmpty() -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.files_empty_folder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    else -> LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(entries, key = { it.path }) { entry ->
                            FileEntryRow(
                                entry = entry,
                                onOpen = { filesViewModel.openFile(entry) },
                                onMore = { actionTarget = entry }
                            )
                        }
                    }
                }
            }
        }
    }

    val target = actionTarget
    if (target != null) {
        ModalBottomSheet(
            onDismissRequest = { actionTarget = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceElevated
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = target.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(14.dp))
                FileSheetRow(Icons.Rounded.OpenInNew, stringResource(R.string.files_open)) {
                    actionTarget = null
                    filesViewModel.openFile(target)
                }
                FileSheetRow(Icons.Rounded.ContentCopy, stringResource(R.string.files_copy)) {
                    actionTarget = null
                    filesViewModel.startCopy(target)
                }
                FileSheetRow(Icons.Rounded.DriveFileMove, stringResource(R.string.files_move)) {
                    actionTarget = null
                    filesViewModel.startMove(target)
                }
                FileSheetRow(Icons.Rounded.Edit, stringResource(R.string.files_rename)) {
                    actionTarget = null
                    renameTarget = target
                }
                FileSheetRow(
                    Icons.Rounded.DeleteOutline,
                    stringResource(R.string.action_delete),
                    tint = CoralAlert
                ) {
                    actionTarget = null
                    deleteTarget = target
                }
            }
        }
    }

    if (showNewFolderDialog) {
        NameInputDialog(
            title = stringResource(R.string.files_new_folder),
            initialValue = "",
            placeholder = "Nama folder",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = {
                filesViewModel.createFolder(it)
                showNewFolderDialog = false
            }
        )
    }

    val ren = renameTarget
    if (ren != null) {
        NameInputDialog(
            title = stringResource(R.string.files_rename),
            initialValue = ren.name,
            placeholder = "Nama baru",
            onDismiss = { renameTarget = null },
            onConfirm = {
                filesViewModel.renameEntry(ren, it)
                renameTarget = null
            }
        )
    }

    val del = deleteTarget
    if (del != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = SurfaceElevated,
            title = { Text(stringResource(R.string.files_delete_title)) },
            text = { Text("\"${del.name}\" akan dihapus secara permanen dari perangkat.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        filesViewModel.deleteEntry(del)
                        deleteTarget = null
                    },
                    modifier = Modifier.testTag("files_confirm_delete_button")
                ) {
                    Text(stringResource(R.string.action_delete), color = CoralAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun FileEntryRow(
    entry: FileEntry,
    onOpen: () -> Unit,
    onMore: () -> Unit
) {
    val (icon, tint, bg) = fileVisualFor(entry)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceCard)
            .border(1.dp, SurfaceBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = entry.name,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = if (entry.isDirectory) {
                "Folder · ${DateUtils.formatFileDate(entry.lastModified)}"
            } else {
                "${DateUtils.formatFileSize(entry.sizeBytes)} · ${DateUtils.formatFileDate(entry.lastModified)}"
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        IconButton(onClick = onMore) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Opsi file",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun fileVisualFor(entry: FileEntry): Triple<ImageVector, Color, Color> {
    if (entry.isDirectory) return Triple(Icons.Rounded.Folder, AmberPrimary, AmberDim)
    return when (entry.extension) {
        "jpg", "jpeg", "png", "webp", "gif", "heic", "bmp" ->
            Triple(Icons.Rounded.Image, SageAccent, SageDim)
        "mp4", "mkv", "mov", "avi", "webm", "3gp" ->
            Triple(Icons.Rounded.Movie, SkyInfo, SkyDim)
        "apk" ->
            Triple(Icons.Rounded.Android, SageAccent, SageDim)
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "md" ->
            Triple(Icons.Rounded.Description, SkyInfo, SkyDim)
        else ->
            Triple(Icons.Rounded.InsertDriveFile, Color(0xFF9AA0AC), SurfaceElevated)
    }
}

@Composable
private fun FileSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@Composable
private fun NameInputDialog(
    title: String,
    initialValue: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(placeholder) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberPrimary,
                    unfocusedBorderColor = SurfaceBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = ObsidianBg
                )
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
