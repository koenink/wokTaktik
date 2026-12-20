package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stadium
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CareerBundle
import com.example.data.FacilityLevelInfo
import com.example.data.SponsorTier
import com.example.data.YouthProspect
import com.example.data.academyInfo
import com.example.data.formatBudget
import com.example.data.stadiumInfo
import com.example.ui.components.PositionBadge
import com.example.ui.components.RatingBadge
import com.example.ui.components.SlimBannerAdSlot
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardRed
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun ClubScreen(
    bundle: CareerBundle,
    isBusy: Boolean,
    onScoutYouth: () -> Unit,
    onPromoteYouth: (YouthProspect) -> Unit,
    onReleaseYouth: (YouthProspect) -> Unit,
    onUpgradeStadium: () -> Unit,
    onUpgradeAcademy: () -> Unit,
    onSignSponsor: (SponsorTier) -> Unit,
    onFreeYouthScout: () -> Unit = {}
) {
    val career = bundle.career ?: return
    var subTab by remember { mutableIntStateOf(0) } // 0 = Akademi, 1 = Stadion, 2 = Sponsor
    val stadium = stadiumInfo(career.stadiumLevel)
    val academy = academyInfo(career.academyLevel)
    val activeSponsor = SponsorTier.fromCode(career.sponsorId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header with club budget & quick status
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Klub & Fasilitas",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Anggaran: ${formatBudget(career.budgetJuta)} · Skuad ${bundle.squad.size}/26",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Sub-navigation segmented buttons
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            SegmentedButton(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                modifier = Modifier.testTag("club_tab_academy")
            ) {
                Text("Akademi (${bundle.youth.size})", style = MaterialTheme.typography.labelMedium)
            }
            SegmentedButton(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                modifier = Modifier.testTag("club_tab_stadium")
            ) {
                Text("Stadion", style = MaterialTheme.typography.labelMedium)
            }
            SegmentedButton(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                modifier = Modifier.testTag("club_tab_sponsor")
            ) {
                Text("Sponsor", style = MaterialTheme.typography.labelMedium)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (subTab) {
                0 -> {
                    // Academy Level & Scout Controls
                    item {
                        FacilitySummaryCard(
                            icon = Icons.Filled.School,
                            accent = BroadcastCyan,
                            info = academy,
                            nextInfo = if (career.academyLevel < 5) academyInfo(career.academyLevel + 1) else null,
                            budgetJuta = career.budgetJuta,
                            isBusy = isBusy,
                            upgradeTag = "upgrade_academy_button",
                            onUpgrade = onUpgradeAcademy
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Talenta Akademi",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Pemain muda tumbuh +2 OVR/musim saat promosi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onScoutYouth,
                                enabled = !isBusy && career.budgetJuta >= 600,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.height(48.dp).testTag("scout_youth_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cari · 600Jt", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    if (bundle.adsConfig.adsEnabled && bundle.adsConfig.rewardedEnabled) {
                        item {
                            OutlinedButton(
                                onClick = onFreeYouthScout,
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.6f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("free_youth_scout_ad_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircle,
                                    contentDescription = null,
                                    tint = TrophyGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Scout Akademi Gratis · Tonton Iklan",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TrophyGold
                                )
                            }
                        }
                    }

                    if (bundle.youth.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.School, contentDescription = null, tint = BroadcastCyan, modifier = Modifier.size(34.dp))
                                    Text(
                                        text = "Belum ada pemain akademi",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Gunakan tombol Cari untuk menemukan talenta muda potensial sesuai level akademimu.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = onScoutYouth,
                                        enabled = !isBusy && career.budgetJuta >= 600,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Cari Talenta Muda (Rp 600 Jt)")
                                    }
                                }
                            }
                        }
                    } else {
                        items(bundle.youth, key = { it.id }) { yp ->
                            YouthProspectCard(
                                prospect = yp,
                                canAfford = career.budgetJuta >= yp.promoteCostJuta,
                                squadHasSpace = bundle.squad.size < 26,
                                isBusy = isBusy,
                                onPromote = { onPromoteYouth(yp) },
                                onRelease = { onReleaseYouth(yp) }
                            )
                        }
                    }
                }

                1 -> {
                    // Stadium Hero Card
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_stadium_hero),
                                contentDescription = stadium.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x440B1117), Color(0xEE0B1117))
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "LEVEL ${stadium.level}/5 · ${stadium.statLabel.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TurfEmerald
                                )
                                Text(
                                    text = stadium.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = stadium.bonusLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    item {
                        FacilitySummaryCard(
                            icon = Icons.Filled.Stadium,
                            accent = TurfEmerald,
                            info = stadium,
                            nextInfo = if (career.stadiumLevel < 5) stadiumInfo(career.stadiumLevel + 1) else null,
                            budgetJuta = career.budgetJuta,
                            isBusy = isBusy,
                            upgradeTag = "upgrade_stadium_button",
                            onUpgrade = onUpgradeStadium
                        )
                    }
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Tingkatan Stadion",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                (1..5).forEach { lvl ->
                                    val info = stadiumInfo(lvl)
                                    val unlocked = career.stadiumLevel >= lvl
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                                contentDescription = null,
                                                tint = if (unlocked) TurfEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Lv.$lvl ${info.title}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "${info.statLabel} · ${info.bonusLabel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.Handshake, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(28.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (activeSponsor == SponsorTier.NONE) "Belum Ada Sponsor Utama"
                                        else "Sponsor Aktif: ${activeSponsor.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (activeSponsor == SponsorTier.NONE) "Pilih mitra sponsor di bawah untuk bonus pendapatan setiap laga."
                                        else "+${formatBudget(activeSponsor.weeklyIncomeJuta)}/pekan · Bonus menang +${formatBudget(activeSponsor.winBonusJuta)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (activeSponsor == SponsorTier.NONE) MaterialTheme.colorScheme.onSurfaceVariant else TrophyGold
                                    )
                                }
                            }
                        }
                    }

                    items(SponsorTier.entries.filter { it != SponsorTier.NONE }, key = { it.code }) { sponsor ->
                        val isActive = sponsor == activeSponsor
                        val unlocked = career.stadiumLevel >= sponsor.minStadiumLevel
                        Surface(
                            color = if (isActive) TrophyGold.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    isActive -> TrophyGold
                                    unlocked -> MaterialTheme.colorScheme.outlineVariant
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sponsor.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${sponsor.category} · ${sponsor.tagline}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!unlocked) {
                                        Surface(
                                            color = WarningAmber.copy(alpha = 0.18f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "Stadion Lv.${sponsor.minStadiumLevel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarningAmber,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "+${formatBudget(sponsor.weeklyIncomeJuta)} / pekan",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TurfEmerald
                                        )
                                        Text(
                                            text = "Bonus menang: +${formatBudget(sponsor.winBonusJuta)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TrophyGold
                                        )
                                    }
                                    if (isActive) {
                                        OutlinedButton(
                                            onClick = { onSignSponsor(SponsorTier.NONE) },
                                            enabled = !isBusy,
                                            modifier = Modifier.height(48.dp).testTag("end_sponsor_${sponsor.code}")
                                        ) {
                                            Text("Aktif · Lepas", style = MaterialTheme.typography.labelSmall)
                                        }
                                    } else {
                                        Button(
                                            onClick = { onSignSponsor(sponsor) },
                                            enabled = unlocked && !isBusy,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(48.dp).testTag("sign_sponsor_${sponsor.code}")
                                        ) {
                                            Text(if (unlocked) "Tanda Tangan" else "Terkunci")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (bundle.adsConfig.adsEnabled && bundle.adsConfig.bannerEnabled) {
                item {
                    SlimBannerAdSlot(config = bundle.adsConfig)
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun FacilitySummaryCard(
    icon: ImageVector,
    accent: Color,
    info: FacilityLevelInfo,
    nextInfo: FacilityLevelInfo?,
    budgetJuta: Int,
    isBusy: Boolean,
    upgradeTag: String,
    onUpgrade: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${info.title} (Lv.${info.level}/5)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${info.statLabel} · ${info.bonusLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            LinearProgressIndicator(
                progress = { (info.level / 5f).coerceIn(0f, 1f) },
                color = accent,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
            )
            if (nextInfo != null) {
                val canAfford = budgetJuta >= info.upgradeCostJuta
                Text(
                    text = "Berikutnya Lv.${nextInfo.level}: ${nextInfo.title} (${nextInfo.bonusLabel})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onUpgrade,
                    enabled = canAfford && !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = MaterialTheme.colorScheme.background),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag(upgradeTag)
                ) {
                    Icon(Icons.Filled.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Upgrade ke Lv.${nextInfo.level} (${formatBudget(info.upgradeCostJuta)})",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            } else {
                Text(
                    text = "Fasilitas telah mencapai level tertinggi!",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun YouthProspectCard(
    prospect: YouthProspect,
    canAfford: Boolean,
    squadHasSpace: Boolean,
    isBusy: Boolean,
    onPromote: () -> Unit,
    onRelease: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RatingBadge(prospect.rating, size = 44.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PositionBadge(prospect.position)
                        Text(
                            text = prospect.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${prospect.age} th · SER ${prospect.attack} · BRT ${prospect.defense}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = TrophyGold, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Potensi ${prospect.potential}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = TrophyGold
                        )
                    }
                }
                IconButton(
                    onClick = onRelease,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("release_youth_${prospect.id}")
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Lepas pemain muda",
                        tint = CardRed
                    )
                }
            }
            Button(
                onClick = onPromote,
                enabled = canAfford && squadHasSpace && !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("promote_youth_${prospect.id}")
            ) {
                Text(
                    text = when {
                        !squadHasSpace -> "Skuad Penuh (Maks. 26)"
                        !canAfford -> "Kurang Dana (${formatBudget(prospect.promoteCostJuta)})"
                        else -> "Promosikan ke Skuad (${formatBudget(prospect.promoteCostJuta)})"
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
