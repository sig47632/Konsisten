package com.example.ui.apps

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.repository.AppSortOrder
import com.example.data.repository.InstalledApp
import com.example.ui.components.AppIconImage
import com.example.ui.components.KonsistenBackdrop
import com.example.ui.components.ScreenHeader
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.util.PermissionUtils

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppDrawerScreen(
    homeViewModel: HomeViewModel,
    limitedPackages: Map<String, Int>,
    onBack: () -> Unit,
    onOpenLimitForApp: (InstalledApp) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val apps by homeViewModel.visibleApps.collectAsStateWithLifecycle()
    val hiddenApps by homeViewModel.hiddenAppsList.collectAsStateWithLifecycle()
    val searchQuery by homeViewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOrder by homeViewModel.sortOrder.collectAsStateWithLifecycle()
    val dockPackages by homeViewModel.dockPackages.collectAsStateWithLifecycle()

    var selectedAppForMenu by remember { mutableStateOf<InstalledApp?>(null) }
    var showBlacklistSheet by remember { mutableStateOf(false) }

    KonsistenBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenHeader(
                title = stringResource(R.string.nav_apps),
                subtitle = "${apps.size} aplikasi tampil",
                onBack = onBack,
                trailing = {
                    IconButton(
                        onClick = { showBlacklistSheet = true },
                        modifier = Modifier.testTag("apps_blacklist_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = stringResource(R.string.apps_blacklist_manage),
                            tint = if (hiddenApps.isNotEmpty()) AmberPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { homeViewModel.updateSearchQuery(it) },
                placeholder = {
                    Text(
                        text = stringResource(R.string.apps_search_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { homeViewModel.updateSearchQuery("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard,
                    focusedBorderColor = AmberPrimary,
                    unfocusedBorderColor = SurfaceBorder,
                    focusedTextColor = MaterialTheme.colorScheme.onBackground,
                    unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("apps_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Sort Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppSortOrder.entries.forEach { order ->
                    val selected = order == sortOrder
                    FilterChip(
                        selected = selected,
                        onClick = { homeViewModel.updateSortOrder(order) },
                        label = {
                            Text(
                                text = order.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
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
                        modifier = Modifier.testTag("apps_sort_${order.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.apps_empty_search),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("apps_grid")
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        val hasLimit = limitedPackages.containsKey(app.packageName)
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .combinedClickable(
                                    onClick = { homeViewModel.launchApp(app.packageName) },
                                    onLongClick = { selectedAppForMenu = app }
                                )
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("app_item_${app.packageName}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box {
                                AppIconImage(
                                    packageName = app.packageName,
                                    label = app.label,
                                    iconLoader = { homeViewModel.loadIcon(it) },
                                    size = 54.dp,
                                    cornerRadius = 16.dp
                                )
                                if (hasLimit) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(AmberDim)
                                            .border(1.dp, AmberPrimary, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.HourglassBottom,
                                            contentDescription = null,
                                            tint = AmberPrimary,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    // Long-press app options bottom sheet
    val menuApp = selectedAppForMenu
    if (menuApp != null) {
        val isPinned = dockPackages.contains(menuApp.packageName)
        ModalBottomSheet(
            onDismissRequest = { selectedAppForMenu = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceElevated,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            AppActionSheetContent(
                app = menuApp,
                isPinned = isPinned,
                iconLoader = { homeViewModel.loadIcon(it) },
                onOpen = {
                    selectedAppForMenu = null
                    homeViewModel.launchApp(menuApp.packageName)
                },
                onToggleDock = {
                    homeViewModel.toggleDock(menuApp.packageName)
                    selectedAppForMenu = null
                },
                onSetLimit = {
                    selectedAppForMenu = null
                    onOpenLimitForApp(menuApp)
                },
                onHide = {
                    homeViewModel.hideApp(menuApp.packageName)
                    selectedAppForMenu = null
                },
                onInfo = {
                    selectedAppForMenu = null
                    PermissionUtils.openAppDetails(context, menuApp.packageName)
                },
                onUninstall = {
                    selectedAppForMenu = null
                    PermissionUtils.requestUninstall(context, menuApp.packageName)
                }
            )
        }
    }

    // Blacklist management sheet
    if (showBlacklistSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBlacklistSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceElevated,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = stringResource(R.string.apps_blacklist_manage),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Aplikasi di daftar ini disembunyikan dari grid daftar aplikasi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (hiddenApps.isEmpty()) {
                    Text(
                        text = "Belum ada aplikasi tersembunyi.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(hiddenApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceCard)
                                    .border(1.dp, SurfaceBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconImage(
                                    packageName = app.packageName,
                                    label = app.label,
                                    iconLoader = { homeViewModel.loadIcon(it) },
                                    size = 38.dp,
                                    cornerRadius = 10.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { homeViewModel.unhideApp(app.packageName) },
                                    modifier = Modifier.testTag("unhide_app_${app.packageName}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Visibility,
                                        contentDescription = stringResource(R.string.apps_action_unhide),
                                        tint = AmberPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppActionSheetContent(
    app: InstalledApp,
    isPinned: Boolean,
    iconLoader: suspend (String) -> androidx.compose.ui.graphics.ImageBitmap?,
    onOpen: () -> Unit,
    onToggleDock: () -> Unit,
    onSetLimit: () -> Unit,
    onHide: () -> Unit,
    onInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 16.dp)
        ) {
            AppIconImage(
                packageName = app.packageName,
                label = app.label,
                iconLoader = iconLoader,
                size = 48.dp,
                cornerRadius = 14.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        HorizontalDivider(color = SurfaceBorder)
        Spacer(modifier = Modifier.height(8.dp))

        SheetActionRow(Icons.Rounded.OpenInNew, stringResource(R.string.apps_action_open), onClick = onOpen)
        SheetActionRow(
            Icons.Rounded.PushPin,
            if (isPinned) stringResource(R.string.apps_action_unpin_dock) else stringResource(R.string.apps_action_pin_dock),
            onClick = onToggleDock
        )
        SheetActionRow(Icons.Rounded.HourglassBottom, stringResource(R.string.apps_action_set_limit), onClick = onSetLimit)
        SheetActionRow(Icons.Rounded.VisibilityOff, stringResource(R.string.apps_action_hide), onClick = onHide)
        SheetActionRow(Icons.Rounded.Info, stringResource(R.string.apps_action_info), onClick = onInfo)
        SheetActionRow(
            Icons.Rounded.DeleteOutline,
            stringResource(R.string.apps_action_uninstall),
            tint = CoralAlert,
            onClick = onUninstall
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onBackground,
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
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
