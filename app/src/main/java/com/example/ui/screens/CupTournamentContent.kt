package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CareerBundle
import com.example.data.CupMatch
import com.example.data.formatBudget
import com.example.ui.components.ClubCrest
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardRed
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald

@Composable
fun CupTournamentContent(
    bundle: CareerBundle,
    isBusy: Boolean,
    onPlayCupMatch: (CupMatch) -> Unit,
    onDrawCupBracket: () -> Unit
) {
    val career = bundle.career ?: return
    val cupOnly = bundle.cupMatches.filter { it.competition == "CUP" }
    val superCup = bundle.cupMatches.firstOrNull { it.competition == "SUPERCUP" }
    val qfMatches = cupOnly.filter { it.round == 1 }.sortedBy { it.slot }
    val sfMatches = cupOnly.filter { it.round == 2 }.sortedBy { it.slot }
    val finalMatch = cupOnly.firstOrNull { it.round == 3 }
    val cupChampion = finalMatch?.takeIf { it.played }?.winnerName

    if (cupOnly.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = TrophyGold,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Piala Nusantara & Tantangan Asia",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Turnamen gugur 8 tim (Perempat Final → Final) lengkap dengan adu penalti dan laga spesial melawan klub elite Asia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onDrawCupBracket,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TrophyGold,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("cup_draw_bracket_button")
                    ) {
                        Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Undi Bracket Musim ${career.season}", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Super Cup / Tantangan Asia Showcase Card
        if (superCup != null) {
            item {
                SuperCupCard(
                    match = superCup,
                    clubName = career.clubName,
                    isBusy = isBusy,
                    onPlay = { onPlayCupMatch(superCup) }
                )
            }
        }

        // Cup Champion Banner if final decided
        if (!cupChampion.isNullOrBlank()) {
            item {
                val userWonCup = cupChampion == career.clubName
                val accent = if (userWonCup) TrophyGold else BroadcastCyan
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.WorkspacePremium,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(30.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Juara Piala Nusantara Musim ${career.season}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            Text(
                                text = cupChampion,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Prize Pool Strip
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    PrizeMiniChip("Perempat Final", formatBudget(2500))
                    PrizeMiniChip("Semifinal", formatBudget(4500))
                    PrizeMiniChip("Final", "${formatBudget(10000)} + 🏆")
                }
            }
        }

        // Final
        if (finalMatch != null) {
            item {
                BracketRoundHeader("Final Piala Nusantara", TrophyGold)
            }
            item {
                CupMatchCard(
                    match = finalMatch,
                    clubName = career.clubName,
                    isBusy = isBusy,
                    highlightBorder = true,
                    onPlay = { onPlayCupMatch(finalMatch) }
                )
            }
        }

        // Semifinals
        if (sfMatches.isNotEmpty()) {
            item {
                BracketRoundHeader("Semifinal", TurfEmerald)
            }
            items(sfMatches, key = { it.id }) { match ->
                CupMatchCard(
                    match = match,
                    clubName = career.clubName,
                    isBusy = isBusy,
                    highlightBorder = false,
                    onPlay = { onPlayCupMatch(match) }
                )
            }
        }

        // Quarter-Finals
        if (qfMatches.isNotEmpty()) {
            item {
                BracketRoundHeader("Perempat Final", BroadcastCyan)
            }
            items(qfMatches, key = { it.id }) { match ->
                CupMatchCard(
                    match = match,
                    clubName = career.clubName,
                    isBusy = isBusy,
                    highlightBorder = false,
                    onPlay = { onPlayCupMatch(match) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun SuperCupCard(
    match: CupMatch,
    clubName: String,
    isBusy: Boolean,
    onPlay: () -> Unit
) {
    val userWon = match.played && match.winnerName == clubName
    val accent = when {
        userWon -> TrophyGold
        match.played -> CardRed
        else -> BroadcastCyan
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(Icons.Filled.Public, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "TANTANGAN ASIA · SUPER CUP",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                }
                Text(
                    text = "Hadiah ${formatBudget(match.prizeJuta)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = TrophyGold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ClubCrest(match.homeShort, match.homeColorHex, size = 40.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = match.homeName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("OVR ${match.homeStrength}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (match.played) {
                        Text(
                            text = "${match.homeGoals} - ${match.awayGoals}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = accent
                        )
                        if (match.homePens > 0 || match.awayPens > 0) {
                            Text(
                                text = "Pen ${match.homePens}-${match.awayPens}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TrophyGold
                            )
                        }
                    } else {
                        Text(
                            text = "VS",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    ClubCrest(match.awayShort, match.awayColorHex, size = 40.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = match.awayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("OVR ${match.awayStrength}", style = MaterialTheme.typography.labelSmall, color = BroadcastCyan)
                }
            }

            if (match.played) {
                Text(
                    text = if (userWon) "Kemenangan bersejarah! Trofi Tantangan Asia diraih."
                    else "Pemenang: ${match.winnerName}. Coba lagi musim depan!",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Button(
                    onClick = onPlay,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("play_supercup_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mainkan Tantangan Asia", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun BracketRoundHeader(title: String, accent: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = accent
        )
    }
}

@Composable
private fun CupMatchCard(
    match: CupMatch,
    clubName: String,
    isBusy: Boolean,
    highlightBorder: Boolean,
    onPlay: () -> Unit
) {
    val playable = match.involvesUser && !match.played && match.isReady
    val borderColor = when {
        playable -> MaterialTheme.colorScheme.primary
        highlightBorder -> TrophyGold.copy(alpha = 0.7f)
        match.involvesUser -> TurfEmerald.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        color = if (playable) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.30f)
        else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (playable || highlightBorder) 1.2.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClubCrest(match.homeShort, match.homeColorHex, size = 28.dp)
                Text(
                    text = match.homeName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (match.homeIsUser || (match.played && match.winnerName == match.homeName)) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (match.homeName == "TBD") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (match.played) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${match.homeGoals} - ${match.awayGoals}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (match.involvesUser) {
                                if (match.winnerName == clubName) TurfEmerald else CardRed
                            } else MaterialTheme.colorScheme.onSurface
                        )
                        if (match.homePens > 0 || match.awayPens > 0) {
                            Text(
                                text = "Pen ${match.homePens}-${match.awayPens}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TrophyGold
                            )
                        }
                    }
                } else {
                    Text(
                        text = "vs",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = match.awayName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = if (match.awayIsUser || (match.played && match.winnerName == match.awayName)) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (match.awayName == "TBD") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
                ClubCrest(match.awayShort, match.awayColorHex, size = 28.dp)
            }

            if (playable) {
                Button(
                    onClick = onPlay,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("play_cup_${match.id}")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mainkan ${match.roundLabel}", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun PrizeMiniChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = TrophyGold
        )
    }
}
