package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.IndonesianCities
import com.example.ui.components.KonsistenBackdrop
import com.example.ui.components.MinimalCard
import com.example.ui.components.ScreenHeader
import com.example.ui.home.HomeViewModel
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceElevated

@Composable
fun SettingsScreen(
    homeViewModel: HomeViewModel,
    onOpenPermissions: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val showWeather by homeViewModel.showWeatherWidget.collectAsStateWithLifecycle()
    val useGps by homeViewModel.useGpsWeather.collectAsStateWithLifecycle()
    val selectedCity by homeViewModel.selectedCity.collectAsStateWithLifecycle()

    var showCityDialog by remember { mutableStateOf(false) }

    KonsistenBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenHeader(
                title = stringResource(R.string.nav_settings),
                subtitle = "Preferensi lokal Konsisten",
                onBack = onBack
            )

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    MinimalCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Cuaca (Open-Meteo)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingSwitchRow(
                            title = "Tampilkan Widget Cuaca",
                            subtitle = "Muncul di bawah jam pada layar utama",
                            checked = showWeather,
                            onCheckedChange = { homeViewModel.setShowWeatherWidget(it) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        SettingSwitchRow(
                            title = "Gunakan Lokasi Perangkat",
                            subtitle = "Jika izin lokasi aktif, cuaca mengikuti posisi Anda",
                            checked = useGps,
                            onCheckedChange = { homeViewModel.setUseGpsWeather(it) }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCityDialog = true }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationCity,
                                contentDescription = null,
                                tint = AmberPrimary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Kota Default", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    selectedCity.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    MinimalCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenPermissions
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = AmberPrimary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.perm_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    "Periksa status launcher, UsageStats, aksesibilitas, dan penyimpanan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    MinimalCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Privasi & Penyimpanan", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Seluruh todo, streak, batas waktu aplikasi, dan konfigurasi dock disimpan 100% lokal di perangkat Anda tanpa akun dan tanpa pelacakan. Cuaca diambil langsung dari Open-Meteo tanpa API key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCityDialog) {
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            containerColor = SurfaceElevated,
            title = { Text("Pilih Kota Cuaca") },
            text = {
                LazyColumn {
                    items(IndonesianCities.all.size) { index ->
                        val city = IndonesianCities.all[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    homeViewModel.selectCity(city)
                                    showCityDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = city.name == selectedCity.name,
                                onClick = {
                                    homeViewModel.selectCity(city)
                                    showCityDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = AmberPrimary)
                            )
                            Text(city.name, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityDialog = false }) {
                    Text(stringResource(R.string.action_close), color = AmberPrimary)
                }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = AmberPrimary
            )
        )
    }
}
