package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CareerBundle
import com.example.data.CupMatch
import com.example.data.Fixture
import com.example.data.LeagueGenerator
import com.example.data.SponsorTier
import com.example.data.TrainingFocus
import com.example.data.calculateTeamOverall
import com.example.data.formatBudget
import com.example.data.stadiumInfo
import com.example.ui.components.AdminAnnouncementStrip
import com.example.ui.components.ClubCrest
import com.example.ui.components.FormPill
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardRed
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun HomeScreen(
    bundle: CareerBundle,
    isBusy: Boolean,
    onPlayMatch: (Fixture) -> Unit,
    onPlayCupMatch: (CupMatch) -> Unit = {},
    onRunTraining: (TrainingFocus) -> Unit,
    onNextSeason: () -> Unit,
    onOpenProfile: () -> Unit,
    onNavigateToSquad: () -> Unit,
    onNavigateToLeague: () -> Unit,
    onNavigateToClub: () -> Unit = {},
    onWatchRecovery: () -> Unit = {}
) {
    val career = bundle.career ?: return
    val overall = calculateTeamOverall(bundle.squad)
    val standings = LeagueGenerator.sortedStandings(bundle.teams)
    val userRank = (standings.indexOfFirst { it.playerClub } + 1).coerceAtLeast(1)
    val nextFixture = bundle.fixtures.firstOrNull { !it.played }
    val seasonFinished = career.matchday >= 19 || nextFixture == null
    val trainingDone = career.trainingDoneMatchday >= career.matchday
    val topScorer = bundle.squad.maxByOrNull { it.goals }?.takeIf { it.goals > 0 }
    val injuredCount = bundle.squad.count { it.injuryMatches > 0 }
    val suspendedCount = bundle.squad.count { it.suspendedMatches > 0 }
    val expiringCount = bundle.squad.count { it.contractSeasons <= 1 }
    val weeklyWageBill = bundle.squad.sumOf { it.wageJuta }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Stadium Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_stadium_hero),
                    contentDescription = "Stadion klub",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x660B1117), Color(0xBB0B1117), Color(0xFF0B1117))
                            )
                        )
                )

                // Top Header Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (seasonFinished) "MUSIM ${career.season} · SELESAI"
                            else "MUSIM ${career.season} · PEKAN ${career.matchday}/18",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("open_manager_profile_button")
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Profil Manajer",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                    }
                }

                // Club Identity Bottom Overlay
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ClubCrest(
                        shortName = career.clubShort,
                        colorHex = career.clubColorHex,
                        size = 58.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = career.clubName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        Text(
                            text = "Manajer: ${career.managerName} · Gaji ${formatBudget(weeklyWageBill)}/pkn",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val stadiumLabel = stadiumInfo(career.stadiumLevel).title
                        val sponsorLabel = SponsorTier.fromCode(career.sponsorId).label
                        Text(
                            text = "$stadiumLabel (Lv.${career.stadiumLevel}) · $sponsorLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable { onNavigateToClub() }
                        )
                    }
                }
            }
        }

        // KPI Ribbon
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard(
                    icon = Icons.Filled.Leaderboard,
                    label = "Peringkat",
                    value = "#$userRank",
                    accent = BroadcastCyan,
                    modifier = Modifier.weight(1f).clickable { onNavigateToLeague() }
                )
                KpiCard(
                    icon = Icons.Filled.Shield,
                    label = "OVR Tim",
                    value = "$overall",
                    accent = TurfEmerald,
                    modifier = Modifier.weight(1f).clickable { onNavigateToSquad() }
                )
                KpiCard(
                    icon = Icons.Filled.AccountBalanceWallet,
                    label = "Anggaran",
                    value = formatBudget(career.budgetJuta).replace("Rp ", ""),
                    accent = TrophyGold,
                    modifier = Modifier.weight(1.25f)
                )
                KpiCard(
                    icon = Icons.Filled.EmojiEvents,
                    label = "Trofi",
                    value = "${career.trophies}",
                    accent = TrophyGold,
                    modifier = Modifier.weight(0.85f)
                )
            }
        }

        // Admin Global Announcement Banner
        if (bundle.adsConfig.announcementText.isNotBlank()) {
            item {
                AdminAnnouncementStrip(
                    text = bundle.adsConfig.announcementText,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Squad Health / Suspension / Contract Alert Banner
        if (injuredCount > 0 || suspendedCount > 0 || expiringCount > 0) {
            item {
                val alertParts = buildList {
                    if (injuredCount > 0) add("$injuredCount cedera")
                    if (suspendedCount > 0) add("$suspendedCount skorsing")
                    if (expiringCount > 0) add("$expiringCount kontrak menipis")
                }
                val accent = if (injuredCount > 0) CardRed else WarningAmber
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigateToSquad() }
                        .testTag("squad_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Laporan Skuad: ${alertParts.joinToString(" · ")}",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                            Text(
                                text = "Ketuk untuk mengatur pemain, medis, atau perpanjang kontrak.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Next Match Card OR Season Finished Card
        item {
            if (seasonFinished) {
                SeasonCompleteCard(
                    season = career.season,
                    rank = userRank,
                    clubName = career.clubName,
                    topScorerText = topScorer?.let { "${it.name} (${it.goals} gol)" } ?: "-",
                    isBusy = isBusy,
                    onNextSeason = onNextSeason,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                NextMatchCard(
                    clubName = career.clubName,
                    clubShort = career.clubShort,
                    clubColorHex = career.clubColorHex,
                    userOverall = overall,
                    fixture = nextFixture,
                    onPlayMatch = { onPlayMatch(nextFixture) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Active Cup / Super Cup Shortcut Card
        val activeCupMatch = bundle.cupMatches
            .filter { it.involvesUser && !it.played && it.isReady }
            .sortedWith(compareBy<CupMatch> { if (it.competition == "CUP") 0 else 1 }.thenBy { it.round })
            .firstOrNull()
        if (activeCupMatch != null) {
            item {
                val oppName = if (activeCupMatch.homeIsUser) activeCupMatch.awayName else activeCupMatch.homeName
                val oppShort = if (activeCupMatch.homeIsUser) activeCupMatch.awayShort else activeCupMatch.homeShort
                val oppColor = if (activeCupMatch.homeIsUser) activeCupMatch.awayColorHex else activeCupMatch.homeColorHex
                val isSuper = activeCupMatch.competition == "SUPERCUP"
                val accent = if (isSuper) BroadcastCyan else TrophyGold
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClubCrest(oppShort, oppColor, size = 36.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSuper) "TANTANGAN ASIA · SUPER CUP" else "PIALA NUSANTARA · ${activeCupMatch.roundLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Text(
                                text = "vs $oppName",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "Hadiah menang ${formatBudget(activeCupMatch.prizeJuta)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onPlayCupMatch(activeCupMatch) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_play_cup_button")
                        ) {
                            Text("Main", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Training Center Card
        if (!seasonFinished) {
            item {
                val showRewardedRecovery = bundle.adsConfig.adsEnabled && bundle.adsConfig.rewardedEnabled
                TrainingCenterCard(
                    trainingDone = trainingDone,
                    budgetJuta = career.budgetJuta,
                    isBusy = isBusy,
                    showRewardedRecovery = showRewardedRecovery,
                    recoveryBoost = bundle.adsConfig.rewardRecoveryStamina.coerceIn(5, 40),
                    onRunTraining = onRunTraining,
                    onWatchRecovery = onWatchRecovery,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Recent Form & Latest Round Results
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Performa Terakhir",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (career.lastForm.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                career.lastForm.forEach { FormPill(it) }
                            }
                        } else {
                            Text(
                                text = "Belum ada laga",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (career.lastRoundScores.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Hasil Pekan Terakhir Liga Nusantara",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            career.lastRoundScores.forEach { line ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Mainkan laga perdana untuk melihat skor pekan ini dan posisi klubmu di klasemen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NextMatchCard(
    clubName: String,
    clubShort: String,
    clubColorHex: String,
    userOverall: Int,
    fixture: Fixture,
    onPlayMatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.SportsSoccer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "LAGA BERIKUTNYA · PEKAN ${fixture.matchday}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (fixture.homeMatch) "KANDANG" else "TANDANG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    ClubCrest(clubShort, clubColorHex, size = 50.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = clubName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "OVR $userOverall",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    ClubCrest(fixture.opponentShort, fixture.opponentColorHex, size = 50.dp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = fixture.opponentName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "OVR ${fixture.opponentStrength}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            val ratio = userOverall.toFloat() / (userOverall + fixture.opponentStrength).coerceAtLeast(1)
            LinearProgressIndicator(
                progress = { ratio },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Button(
                onClick = onPlayMatch,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("play_next_match_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_play_match),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun TrainingCenterCard(
    trainingDone: Boolean,
    budgetJuta: Int,
    isBusy: Boolean,
    showRewardedRecovery: Boolean = false,
    recoveryBoost: Int = 18,
    onRunTraining: (TrainingFocus) -> Unit,
    onWatchRecovery: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Pusat Latihan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = if (trainingDone) "Selesai pekan ini" else "Tersedia",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (trainingDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrainingFocus.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { focus ->
                            val enabled = !trainingDone && !isBusy && budgetJuta >= focus.costJuta
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = enabled) { onRunTraining(focus) }
                                    .testTag("training_${focus.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = focus.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = formatBudget(focus.costJuta),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showRewardedRecovery) {
                OutlinedButton(
                    onClick = onWatchRecovery,
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("home_rewarded_recovery_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircle,
                        contentDescription = null,
                        tint = TrophyGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Pemulihan Sponsor · +$recoveryBoost% Stamina (Iklan)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TrophyGold
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonCompleteCard(
    season: Int,
    rank: Int,
    clubName: String,
    topScorerText: String,
    isBusy: Boolean,
    onNextSeason: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isChampion = rank == 1
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, TrophyGold),
        modifier = modifier.fillMaxWidth()
    ) {
        Box {
            Image(
                painter = painterResource(id = R.drawable.img_trophy_banner),
                contentDescription = "Trofi Liga Nusantara",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xF00B1117), Color(0xBB0B1117))
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isChampion) "JUARA LIGA NUSANTARA!" else "MUSIM $season BERAKHIR",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TrophyGold
                )
                Text(
                    text = "$clubName finis di peringkat #$rank. Top skor tim: $topScorerText.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isChampion) "Bonus juara Rp 15,0 M & subsidi musim baru Rp 5,0 M telah ditambahkan!"
                    else "Subsidi musim baru Rp 5,0 M menanti untuk memperkuat skuad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onNextSeason,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrophyGold,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("start_next_season_button")
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mulai Musim ${season + 1}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
