package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CareerBundle
import com.example.data.LeagueTeam
import com.example.data.Player
import com.example.data.SeasonRecord
import com.example.data.computeSeasonAwards
import com.example.ui.components.PositionBadge
import com.example.ui.components.RatingBadge
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardRed
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.WarningAmber
import java.util.Locale

@Composable
fun LeagueStatsContent(
    bundle: CareerBundle,
    userTeam: LeagueTeam?
) {
    val career = bundle.career ?: return
    val awards = remember(bundle.squad) { computeSeasonAwards(bundle.squad) }
    val topScorers = remember(bundle.squad) {
        bundle.squad
            .filter { it.goals > 0 }
            .sortedWith(compareByDescending<Player> { it.goals }.thenByDescending { it.assists }.thenByDescending { it.rating })
            .take(8)
    }
    val topAssists = remember(bundle.squad) {
        bundle.squad
            .filter { it.assists > 0 }
            .sortedWith(compareByDescending<Player> { it.assists }.thenByDescending { it.goals }.thenByDescending { it.rating })
            .take(8)
    }
    val topContributions = remember(bundle.squad) {
        bundle.squad
            .filter { it.goals + it.assists > 0 }
            .sortedByDescending { it.goals + it.assists }
            .take(5)
    }
    val disciplinedList = remember(bundle.squad) {
        bundle.squad
            .filter { it.yellowAccumulation > 0 || it.suspendedMatches > 0 || it.injuryMatches > 0 }
            .sortedWith(compareByDescending<Player> { it.suspendedMatches }.thenByDescending { it.yellowAccumulation })
            .take(5)
    }

    val played = userTeam?.played ?: 0
    val won = userTeam?.won ?: 0
    val gf = userTeam?.gf ?: 0
    val ga = userTeam?.ga ?: 0
    val pts = userTeam?.points ?: 0
    val winRate = if (played > 0) ((won.toFloat() / played) * 100f).toInt() else 0
    val goalsPerGame = if (played > 0) String.format(Locale.US, "%.1f", gf.toDouble() / played).replace('.', ',') else "0,0"
    val ptsPerGame = if (played > 0) String.format(Locale.US, "%.1f", pts.toDouble() / played).replace('.', ',') else "0,0"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Club Season Statistics Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(Icons.Filled.Assessment, "Statistik Klub · Musim ${career.season}", BroadcastCyan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClubMetricTile("Rasio Menang", "$winRate%", TurfEmerald, Modifier.weight(1f))
                        ClubMetricTile("Gol / Laga", goalsPerGame, TrophyGold, Modifier.weight(1f))
                        ClubMetricTile("Poin / Laga", ptsPerGame, BroadcastCyan, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ClubMetricTile("Gol Cetak", "$gf", TurfEmerald, Modifier.weight(1f))
                        ClubMetricTile("Kebobolan", "$ga", CardRed, Modifier.weight(1f))
                        ClubMetricTile("Trofi Karier", "${career.trophies}", TrophyGold, Modifier.weight(1f))
                    }
                }
            }
        }

        // Seasonal Awards Showcase (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(Icons.Filled.MilitaryTech, "Penghargaan Musim ${career.season}", TrophyGold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AwardTile(
                        title = "Sepatu Emas",
                        playerName = awards.topScorer?.name ?: "-",
                        valueText = "${awards.topScorer?.goals ?: 0} Gol",
                        icon = Icons.Filled.SportsSoccer,
                        accent = TrophyGold,
                        modifier = Modifier.weight(1f)
                    )
                    AwardTile(
                        title = "Raja Assist",
                        playerName = awards.topAssist?.name ?: "-",
                        valueText = "${awards.topAssist?.assists ?: 0} Assist",
                        icon = Icons.Filled.TrendingUp,
                        accent = BroadcastCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AwardTile(
                        title = "Pemain Terbaik",
                        playerName = awards.mvp?.name ?: "-",
                        valueText = "OVR ${awards.mvp?.rating ?: 0}",
                        icon = Icons.Filled.EmojiEvents,
                        accent = TurfEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    AwardTile(
                        title = "Pemain Muda",
                        playerName = awards.bestYoung?.name ?: "-",
                        valueText = "${awards.bestYoung?.age ?: 0} th · OVR ${awards.bestYoung?.rating ?: 0}",
                        icon = Icons.Filled.Star,
                        accent = WarningAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Top Scorers Leaderboard
        item {
            LeaderboardCard(
                icon = Icons.Filled.SportsSoccer,
                title = "Papan Top Skor Tim",
                accent = TrophyGold,
                emptyText = "Belum ada gol tercatat musim ini. Mainkan laga untuk mulai bersaing!",
                players = topScorers,
                valueLabel = { "${it.goals} gol" },
                valueOf = { it.goals }
            )
        }

        // Top Assists Leaderboard
        item {
            LeaderboardCard(
                icon = Icons.Filled.TrendingUp,
                title = "Papan Top Assist Tim",
                accent = BroadcastCyan,
                emptyText = "Belum ada assist tercatat musim ini.",
                players = topAssists,
                valueLabel = { "${it.assists} ast" },
                valueOf = { it.assists }
            )
        }

        // Combined G+A Contributions
        if (topContributions.isNotEmpty()) {
            item {
                LeaderboardCard(
                    icon = Icons.Filled.Star,
                    title = "Kontribusi Gol + Assist (G+A)",
                    accent = TurfEmerald,
                    emptyText = "",
                    players = topContributions,
                    valueLabel = { "${it.goals + it.assists} G+A" },
                    valueOf = { it.goals + it.assists }
                )
            }
        }

        // Discipline & Availability Summary
        if (disciplinedList.isNotEmpty()) {
            item {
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
                        SectionHeader(Icons.Filled.Assessment, "Disiplin & Ketersediaan", WarningAmber)
                        disciplinedList.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PositionBadge(p.position)
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val statusText = buildList {
                                    if (p.injuryMatches > 0) add("Cedera ${p.injuryMatches}")
                                    if (p.suspendedMatches > 0) add("Skors ${p.suspendedMatches}")
                                    if (p.yellowAccumulation > 0) add("KK ${p.yellowAccumulation}/3")
                                }.joinToString(" · ")
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (p.injuryMatches > 0) CardRed else WarningAmber
                                )
                            }
                        }
                    }
                }
            }
        }

        // Season History Header
        item {
            SectionHeader(Icons.Filled.History, "Riwayat Musim (${bundle.seasons.size})", TrophyGold)
        }

        if (bundle.seasons.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
                        Text(
                            text = "Belum ada riwayat musim selesai",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Selesaikan 18 pekan Liga Nusantara untuk mengarsipkan klasemen akhir dan peraih penghargaan musim ini.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(bundle.seasons, key = { it.id }) { sr ->
                SeasonHistoryCard(sr)
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ClubMetricTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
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
private fun AwardTile(
    title: String,
    playerName: String,
    valueText: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = accent)
            }
            Text(
                text = playerName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LeaderboardCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    emptyText: String,
    players: List<Player>,
    valueLabel: (Player) -> String,
    valueOf: (Player) -> Int
) {
    val maxVal = (players.maxOfOrNull(valueOf) ?: 1).coerceAtLeast(1)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(icon, title, accent)
            if (players.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                players.forEachIndexed { idx, p ->
                    val rank = idx + 1
                    val rankColor = when (rank) {
                        1 -> TrophyGold
                        2 -> BroadcastCyan
                        3 -> WarningAmber
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$rank",
                            style = MaterialTheme.typography.labelLarge,
                            color = rankColor,
                            modifier = Modifier.width(18.dp)
                        )
                        RatingBadge(p.rating, size = 30.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = valueLabel(p),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (valueOf(p).toFloat() / maxVal).coerceIn(0f, 1f) },
                                color = accent,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonHistoryCard(sr: SeasonRecord) {
    val borderColor = if (sr.champion) TrophyGold else MaterialTheme.colorScheme.outlineVariant
    Surface(
        color = if (sr.champion) TrophyGold.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (sr.champion) 1.5.dp else 1.dp, borderColor),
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (sr.champion) TrophyGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Musim ${sr.season}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    color = if (sr.champion) TrophyGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (sr.champion) "#1 JUARA" else "Peringkat #${sr.finalRank}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (sr.champion) TrophyGold else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${sr.won}M · ${sr.drawn}S · ${sr.lost}K",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Gol ${sr.gf}-${sr.ga} · ${sr.points} Poin",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = TurfEmerald
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Top Skor: ${sr.topScorerName} (${sr.topScorerGoals})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TrophyGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Assist: ${sr.topAssistName} (${sr.topAssistCount})",
                    style = MaterialTheme.typography.labelSmall,
                    color = BroadcastCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MVP: ${sr.mvpName} (${sr.mvpRating})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TurfEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Muda: ${sr.bestYoungName} (${sr.bestYoungAge}th)",
                    style = MaterialTheme.typography.labelSmall,
                    color = WarningAmber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
