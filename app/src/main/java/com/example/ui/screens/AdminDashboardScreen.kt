package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ADMIN_EMAIL
import com.example.data.AdsConfig
import com.example.data.CareerBundle
import com.example.data.formatBudget
import com.example.ui.components.AdminAnnouncementStrip
import com.example.ui.components.SlimBannerAdSlot
import com.example.ui.components.SponsoredNativeAdCard
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald

@Composable
fun AdminDashboardScreen(
    bundle: CareerBundle,
    userEmail: String?,
    isBusy: Boolean,
    onSaveConfig: (AdsConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val initial = bundle.adsConfig
    var adsEnabled by remember(initial) { mutableStateOf(initial.adsEnabled) }
    var testMode by remember(initial) { mutableStateOf(initial.testMode) }
    var rewardedEnabled by remember(initial) { mutableStateOf(initial.rewardedEnabled) }
    var nativeEnabled by remember(initial) { mutableStateOf(initial.nativeEnabled) }
    var interstitialEnabled by remember(initial) { mutableStateOf(initial.interstitialEnabled) }
    var bannerEnabled by remember(initial) { mutableStateOf(initial.bannerEnabled) }
    var interstitialEveryN by remember(initial) { mutableIntStateOf(initial.interstitialEveryNMatches) }
    var rewardMultiplier by remember(initial) { mutableIntStateOf(initial.rewardMultiplier) }
    var rewardRecoveryStamina by remember(initial) { mutableIntStateOf(initial.rewardRecoveryStamina) }
    var rewardedUnitId by remember(initial) { mutableStateOf(initial.rewardedAdUnitId) }
    var nativeUnitId by remember(initial) { mutableStateOf(initial.nativeAdUnitId) }
    var interstitialUnitId by remember(initial) { mutableStateOf(initial.interstitialAdUnitId) }
    var bannerUnitId by remember(initial) { mutableStateOf(initial.bannerAdUnitId) }
    var houseAdEnabled by remember(initial) { mutableStateOf(initial.houseAdEnabled) }
    var houseAdTitle by remember(initial) { mutableStateOf(initial.houseAdTitle) }
    var houseAdSubtitle by remember(initial) { mutableStateOf(initial.houseAdSubtitle) }
    var houseAdCta by remember(initial) { mutableStateOf(initial.houseAdCta) }
    var announcementText by remember(initial) { mutableStateOf(initial.announcementText) }

    val draftConfig = AdsConfig(
        adsEnabled = adsEnabled,
        testMode = testMode,
        rewardedEnabled = rewardedEnabled,
        nativeEnabled = nativeEnabled,
        interstitialEnabled = interstitialEnabled,
        bannerEnabled = bannerEnabled,
        interstitialEveryNMatches = interstitialEveryN,
        rewardMultiplier = rewardMultiplier,
        rewardRecoveryStamina = rewardRecoveryStamina,
        rewardedAdUnitId = rewardedUnitId,
        nativeAdUnitId = nativeUnitId,
        interstitialAdUnitId = interstitialUnitId,
        bannerAdUnitId = bannerUnitId,
        houseAdEnabled = houseAdEnabled,
        houseAdTitle = houseAdTitle,
        houseAdSubtitle = houseAdSubtitle,
        houseAdCta = houseAdCta,
        announcementText = announcementText,
        updatedBy = userEmail ?: ADMIN_EMAIL
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Dashboard Admin",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = TurfEmerald, modifier = Modifier.size(14.dp))
                    Text(
                        text = userEmail ?: ADMIN_EMAIL,
                        style = MaterialTheme.typography.labelSmall,
                        color = TurfEmerald
                    )
                }
            }
            Surface(
                color = TrophyGold.copy(alpha = 0.16f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = TrophyGold,
                    modifier = Modifier.padding(8.dp).size(22.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Admin Quick Status Overview
            bundle.career?.let { c ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AdminStatTile("Musim", "${c.season}", BroadcastCyan)
                            AdminStatTile("Pekan", "${c.matchday}/18", TurfEmerald)
                            AdminStatTile("Kas Klub", formatBudget(c.budgetJuta).replace("Rp ", ""), TrophyGold)
                            AdminStatTile("Skuad", "${bundle.squad.size}", MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Master Ads Toggle Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, if (adsEnabled) TurfEmerald.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Tune, contentDescription = null, tint = TurfEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Kontrol Iklan Global (Real-Time)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        AdminToggleRow(
                            title = "Aktifkan Semua Iklan",
                            subtitle = "Master switch untuk seluruh pemain Taktik FC",
                            checked = adsEnabled,
                            onCheckedChange = { adsEnabled = it },
                            tag = "admin_toggle_ads_master"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        AdminToggleRow(
                            title = "Mode Uji (Test Mode)",
                            subtitle = "Tampilkan label uji & cegah penayangan unit produksi",
                            checked = testMode,
                            onCheckedChange = { testMode = it },
                            tag = "admin_toggle_test_mode"
                        )
                        AdminToggleRow(
                            title = "Rewarded Ads (Opsional)",
                            subtitle = "Hadiah laga berlipat, medis gratis & scout gratis",
                            checked = rewardedEnabled,
                            onCheckedChange = { rewardedEnabled = it },
                            tag = "admin_toggle_rewarded"
                        )
                        AdminToggleRow(
                            title = "Native Ads (Bursa Transfer)",
                            subtitle = "Kartu sponsor elegan di sela daftar transfer",
                            checked = nativeEnabled,
                            onCheckedChange = { nativeEnabled = it },
                            tag = "admin_toggle_native"
                        )
                        AdminToggleRow(
                            title = "Banner Tipis (Halaman Klub)",
                            subtitle = "Adaptif di bagian bawah layar statis",
                            checked = bannerEnabled,
                            onCheckedChange = { bannerEnabled = it },
                            tag = "admin_toggle_banner"
                        )
                        AdminToggleRow(
                            title = "Interstitial (Pasca-Laga)",
                            subtitle = "Dibatasi ketat hanya di jeda antar laga",
                            checked = interstitialEnabled,
                            onCheckedChange = { interstitialEnabled = it },
                            tag = "admin_toggle_interstitial"
                        )
                    }
                }
            }

            // Frequency & Reward Multipliers
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Aturan Frekuensi & Hadiah",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text("Frekuensi Interstitial (setiap N laga)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4, 5).forEach { n ->
                                FilterChip(
                                    selected = interstitialEveryN == n,
                                    onClick = { interstitialEveryN = n },
                                    label = { Text("${n} laga") },
                                    modifier = Modifier.testTag("admin_freq_$n")
                                )
                            }
                        }
                        Text("Pengali Hadiah Laga (Rewarded)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(2, 3, 4).forEach { m ->
                                FilterChip(
                                    selected = rewardMultiplier == m,
                                    onClick = { rewardMultiplier = m },
                                    label = { Text("${m}×") },
                                    modifier = Modifier.testTag("admin_mult_$m")
                                )
                            }
                        }
                        Text("Bonus Stamina Medis (Rewarded)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(10, 15, 20, 30).forEach { s ->
                                FilterChip(
                                    selected = rewardRecoveryStamina == s,
                                    onClick = { rewardRecoveryStamina = s },
                                    label = { Text("+$s%") },
                                    modifier = Modifier.testTag("admin_stamina_$s")
                                )
                            }
                        }
                    }
                }
            }

            // House Sponsor Ad & Global Announcement
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Sponsor Internal & Pengumuman",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        AdminToggleRow(
                            title = "Tampilkan Sponsor Internal",
                            subtitle = "Mengisi slot native dengan promo turnamen/event",
                            checked = houseAdEnabled,
                            onCheckedChange = { houseAdEnabled = it },
                            tag = "admin_toggle_house_ad"
                        )
                        OutlinedTextField(
                            value = houseAdTitle,
                            onValueChange = { houseAdTitle = it.take(60) },
                            label = { Text("Judul Sponsor") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = houseAdSubtitle,
                            onValueChange = { houseAdSubtitle = it.take(120) },
                            label = { Text("Deskripsi Singkat") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = houseAdCta,
                            onValueChange = { houseAdCta = it.take(28) },
                            label = { Text("Label Sponsor / CTA") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = announcementText,
                            onValueChange = { announcementText = it.take(160) },
                            label = { Text("Pengumuman Global (Beranda Pemain)") },
                            placeholder = { Text("Kosongkan untuk menyembunyikan banner") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("admin_announcement_input")
                        )
                    }
                }
            }

            // AdMob Unit IDs
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ad Unit ID (AdMob)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedButton(
                                onClick = {
                                    rewardedUnitId = "ca-app-pub-3940256099942544/5224354917"
                                    nativeUnitId = "ca-app-pub-3940256099942544/2247696110"
                                    interstitialUnitId = "ca-app-pub-3940256099942544/1033173712"
                                    bannerUnitId = "ca-app-pub-3940256099942544/6300978111"
                                    testMode = true
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("ID Uji Resmi", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        OutlinedTextField(
                            value = rewardedUnitId,
                            onValueChange = { rewardedUnitId = it.take(120) },
                            label = { Text("Rewarded Ad Unit ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = nativeUnitId,
                            onValueChange = { nativeUnitId = it.take(120) },
                            label = { Text("Native Ad Unit ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = interstitialUnitId,
                            onValueChange = { interstitialUnitId = it.take(120) },
                            label = { Text("Interstitial Ad Unit ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = bannerUnitId,
                            onValueChange = { bannerUnitId = it.take(120) },
                            label = { Text("Banner Ad Unit ID") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Live Preview Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Pratinjau Langsung di Aplikasi Pemain",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (announcementText.isNotBlank()) {
                        AdminAnnouncementStrip(text = announcementText)
                    }
                    SponsoredNativeAdCard(config = draftConfig)
                    SlimBannerAdSlot(config = draftConfig)
                    if (!adsEnabled && announcementText.isBlank()) {
                        Text(
                            text = "Seluruh iklan sedang dinonaktifkan (Master Switch OFF).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }

        // Sticky Save Footer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { onSaveConfig(draftConfig) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TurfEmerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(50.dp)
                    .testTag("admin_save_config_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Simpan ke Cloud (/appConfig/ads)", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AdminToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun AdminStatTile(label: String, value: String, accent: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
