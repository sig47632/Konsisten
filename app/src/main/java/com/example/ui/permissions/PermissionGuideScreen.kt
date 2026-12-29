package com.example.ui.permissions

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.KonsistenBackdrop
import com.example.ui.components.MinimalCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberDim
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SageAccent
import com.example.ui.theme.SageDim
import com.example.ui.theme.SurfaceBorder
import com.example.ui.theme.SurfaceElevated
import com.example.util.PermissionStatusSnapshot
import com.example.util.PermissionUtils

@Composable
fun PermissionGuideScreen(
    permSnapshot: PermissionStatusSnapshot,
    onRefreshPermissions: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val storageLegacyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { onRefreshPermissions() }

    KonsistenBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenHeader(
                title = stringResource(R.string.perm_title),
                subtitle = "${permSnapshot.activeCount} dari 6 izin aktif",
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    MinimalCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Semua data tetap di HP Anda",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Konsisten tidak menggunakan akun atau server eksternal. Izin berikut hanya digunakan di perangkat untuk menjalankan fitur launcher, todo, batas waktu, dan pengelola file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        LinearProgressIndicator(
                            progress = { permSnapshot.activeCount / 6f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (permSnapshot.activeCount == 6) SageAccent else AmberPrimary,
                            trackColor = SurfaceElevated,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                item {
                    PermissionGuideCard(
                        icon = Icons.Rounded.Home,
                        title = "Jadikan Launcher Utama",
                        description = "Agar Konsisten tampil setiap kali Anda menekan tombol Beranda.",
                        granted = permSnapshot.isDefaultLauncher,
                        testTag = "perm_btn_home",
                        onClick = { PermissionUtils.openHomeSettings(context) }
                    )
                }

                item {
                    PermissionGuideCard(
                        icon = Icons.Rounded.BarChart,
                        title = "Akses Penggunaan (UsageStats)",
                        description = "Diperlukan untuk menghitung waktu layar harian total dan per aplikasi secara akurat.",
                        granted = permSnapshot.hasUsageStats,
                        testTag = "perm_btn_usage",
                        onClick = { PermissionUtils.openUsageAccessSettings(context) }
                    )
                }

                item {
                    PermissionGuideCard(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "Layanan Aksesibilitas",
                        description = "Memblokir aplikasi yang batas waktu hariannya sudah habis sampai pukul 00.00, termasuk jika dibuka lewat notifikasi.",
                        granted = permSnapshot.hasAccessibility,
                        testTag = "perm_btn_accessibility",
                        onClick = { PermissionUtils.openAccessibilitySettings(context) }
                    )
                }

                item {
                    PermissionGuideCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Izin Notifikasi",
                        description = "Mengirim pengingat todo pukul 18.00 & 21.00 serta peringatan sisa 5 menit batas aplikasi.",
                        granted = permSnapshot.hasNotifications,
                        testTag = "perm_btn_notifications",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permSnapshot.hasNotifications) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                PermissionUtils.openAppDetails(context, context.packageName)
                            }
                        }
                    )
                }

                item {
                    PermissionGuideCard(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Akses Penyimpanan",
                        description = "Untuk fitur pengelola file lokal: jelajahi folder, salin, pindah, ganti nama, dan hapus file.",
                        granted = permSnapshot.hasStorageAccess,
                        testTag = "perm_btn_storage",
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                PermissionUtils.openStorageSettings(context)
                            } else {
                                storageLegacyLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_EXTERNAL_STORAGE,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                    )
                                )
                            }
                        }
                    )
                }

                item {
                    PermissionGuideCard(
                        icon = Icons.Rounded.LocationOn,
                        title = "Lokasi Perkiraan (Opsional)",
                        description = "Digunakan untuk cuaca lokal otomatis via Open-Meteo. Jika tidak aktif, cuaca memakai kota pilihan Anda.",
                        granted = permSnapshot.hasLocation,
                        testTag = "perm_btn_location",
                        onClick = {
                            if (!permSnapshot.hasLocation) {
                                locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            } else {
                                PermissionUtils.openAppDetails(context, context.packageName)
                            }
                        }
                    )
                }

                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun PermissionGuideCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    MinimalCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (granted) SageAccent.copy(alpha = 0.35f) else SurfaceBorder
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (granted) SageDim else AmberDim),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (granted) SageAccent else AmberPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                StatusPill(
                    text = if (granted) stringResource(R.string.perm_active) else stringResource(R.string.perm_inactive),
                    dotColor = if (granted) SageAccent else AmberPrimary,
                    containerColor = if (granted) SageDim else AmberDim,
                    contentColor = if (granted) SageAccent else AmberPrimary
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (granted) {
            OutlinedButton(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Text(stringResource(R.string.perm_manage))
            }
        } else {
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag(testTag)
            ) {
                Text(stringResource(R.string.perm_enable))
            }
        }
    }
}
