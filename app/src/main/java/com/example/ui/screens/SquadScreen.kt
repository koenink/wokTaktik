package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CareerBundle
import com.example.data.Formation
import com.example.data.Mentality
import com.example.data.Player
import com.example.data.Pressing
import com.example.data.calculateTeamOverall
import com.example.data.formatBudget
import com.example.ui.components.PositionBadge
import com.example.ui.components.RatingBadge
import com.example.ui.components.StaminaBar
import com.example.ui.components.TacticalPitchCanvas
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardRed
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SquadScreen(
    bundle: CareerBundle,
    isBusy: Boolean = false,
    onUpdateTactics: (Formation, Mentality, Pressing) -> Unit,
    onSwapPlayers: (Player, Player) -> Unit,
    onRenewContract: (Player, Int, Int, Int) -> Unit,
    onSellPlayer: (Player) -> Unit
) {
    val career = bundle.career ?: return
    val formation = Formation.fromCode(career.formation)
    val mentality = Mentality.fromCode(career.mentality)
    val pressing = Pressing.fromCode(career.pressing)

    var viewMode by remember { mutableIntStateOf(0) } // 0 = Papan Taktik, 1 = Daftar
    var swapCandidate by remember { mutableStateOf<Player?>(null) }
    var inspectedPlayer by remember { mutableStateOf<Player?>(null) }

    val starters = bundle.squad.filter { it.starter }
    val bench = bundle.squad.filter { !it.starter }
    val overall = calculateTeamOverall(bundle.squad)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Skuad & Taktik",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${bundle.squad.size} pemain · OVR Inti $overall",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            SingleChoiceSegmentedButtonRow {
                SegmentedButton(
                    selected = viewMode == 0,
                    onClick = { viewMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("squad_tab_pitch")
                ) {
                    Text("Taktik", style = MaterialTheme.typography.labelLarge)
                }
                SegmentedButton(
                    selected = viewMode == 1,
                    onClick = { viewMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("squad_tab_list")
                ) {
                    Text("Daftar", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (swapCandidate != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Filled.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "Pilih pemain untuk bertukar dengan ${swapCandidate?.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    OutlinedButton(onClick = { swapCandidate = null }) {
                        Text("Batal")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (viewMode == 0) {
                item {
                    TacticalPitchCanvas(
                        formation = formation,
                        starters = starters,
                        clubColorHex = career.clubColorHex,
                        selectedPlayerId = swapCandidate?.id,
                        onPlayerTap = { tapped ->
                            val pending = swapCandidate
                            if (pending != null && pending.id != tapped.id) {
                                onSwapPlayers(pending, tapped)
                                swapCandidate = null
                            } else {
                                inspectedPlayer = tapped
                            }
                        }
                    )
                }

                // Formation Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Formasi",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Formation.entries.forEach { f ->
                                FilterChip(
                                    selected = f == formation,
                                    onClick = { onUpdateTactics(f, mentality, pressing) },
                                    label = { Text(f.code) },
                                    modifier = Modifier.testTag("formation_chip_${f.code}")
                                )
                            }
                        }
                    }
                }

                // Mentality Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Gaya Bermain",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            Mentality.entries.forEach { m ->
                                FilterChip(
                                    selected = m == mentality,
                                    onClick = { onUpdateTactics(formation, m, pressing) },
                                    label = { Text(m.label) },
                                    modifier = Modifier.testTag("mentality_chip_${m.code}")
                                )
                            }
                        }
                    }
                }

                // Pressing Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Intensitas Pressing",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pressing.entries.forEach { p ->
                                FilterChip(
                                    selected = p == pressing,
                                    onClick = { onUpdateTactics(formation, mentality, p) },
                                    label = { Text(p.label) },
                                    modifier = Modifier.testTag("pressing_chip_${p.code}")
                                )
                            }
                        }
                    }
                }

                // Bench header
                item {
                    Text(
                        text = "Pemain Cadangan (${bench.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                items(bench, key = { it.id }) { player ->
                    PlayerRosterCard(
                        player = player,
                        isSelected = swapCandidate?.id == player.id,
                        onClick = {
                            val pending = swapCandidate
                            if (pending != null && pending.id != player.id) {
                                onSwapPlayers(pending, player)
                                swapCandidate = null
                            } else {
                                inspectedPlayer = player
                            }
                        }
                    )
                }
            } else {
                item {
                    Text(
                        text = "Sebelas Pertama (${starters.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(starters, key = { it.id }) { player ->
                    PlayerRosterCard(
                        player = player,
                        isSelected = swapCandidate?.id == player.id,
                        onClick = {
                            val pending = swapCandidate
                            if (pending != null && pending.id != player.id) {
                                onSwapPlayers(pending, player)
                                swapCandidate = null
                            } else {
                                inspectedPlayer = player
                            }
                        }
                    )
                }
                item {
                    Text(
                        text = "Pemain Cadangan (${bench.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(bench, key = { it.id }) { player ->
                    PlayerRosterCard(
                        player = player,
                        isSelected = swapCandidate?.id == player.id,
                        onClick = {
                            val pending = swapCandidate
                            if (pending != null && pending.id != player.id) {
                                onSwapPlayers(pending, player)
                                swapCandidate = null
                            } else {
                                inspectedPlayer = player
                            }
                        }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    inspectedPlayer?.let { player ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedPlayer = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RatingBadge(player.rating, size = 50.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PositionBadge(player.position)
                            Text(
                                text = "${player.age} th · ${if (player.starter) "Inti" else "Cadangan"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!player.available) {
                    Surface(
                        color = (if (player.injuryMatches > 0) CardRed else WarningAmber).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (player.injuryMatches > 0) CardRed else WarningAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = buildString {
                                if (player.injuryMatches > 0) append("Cedera · Absen ${player.injuryMatches} laga lagi. ")
                                if (player.suspendedMatches > 0) append("Skorsing · Absen ${player.suspendedMatches} laga lagi.")
                            }.trim(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (player.injuryMatches > 0) CardRed else WarningAmber,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlayerStatBox("Serang", player.attack.toString(), Modifier.weight(1f))
                    PlayerStatBox("Bertahan", player.defense.toString(), Modifier.weight(1f))
                    PlayerStatBox("Gol", player.goals.toString(), Modifier.weight(1f))
                    PlayerStatBox("Kartu K", "${player.yellowAccumulation}/3", Modifier.weight(1f))
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Stamina",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StaminaBar(player.stamina, modifier = Modifier.fillMaxWidth())

                    val moraleColor = when {
                        player.morale >= 75 -> TurfEmerald
                        player.morale >= 50 -> WarningAmber
                        else -> CardRed
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Moral Pemain", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${player.morale}%", style = MaterialTheme.typography.labelSmall, color = moraleColor)
                    }
                    LinearProgressIndicator(
                        progress = { (player.morale / 100f).coerceIn(0f, 1f) },
                        color = moraleColor,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Contract & Renewal Info
                val bonus2 = (player.wageJuta * 2.5).toInt().coerceAtLeast(250)
                val wage2 = (player.wageJuta * 1.05).toInt().coerceAtLeast(player.wageJuta)
                val bonus3 = (player.wageJuta * 4.0).toInt().coerceAtLeast(400)
                val wage3 = (player.wageJuta * 1.12).toInt().coerceAtLeast(player.wageJuta)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Gaji Mingguan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatBudget(player.wageJuta)}/pekan", style = MaterialTheme.typography.labelLarge, color = BroadcastCyan)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sisa Kontrak", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (player.contractSeasons <= 0) "Habis (segera perpanjang!)" else "${player.contractSeasons} musim",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (player.contractSeasons <= 1) CardRed else TrophyGold
                        )
                    }
                    Text(
                        text = "Nilai pasar: ${formatBudget(player.valueJuta)} (jual ~${formatBudget((player.valueJuta * 0.9).toInt())})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                if (player.contractSeasons < 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onRenewContract(player, 2, wage2, bonus2)
                                inspectedPlayer = null
                            },
                            enabled = !isBusy && career.budgetJuta >= bonus2,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("renew_contract_2y")
                        ) {
                            Text("+2M · ${formatBudget(bonus2)}", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                onRenewContract(player, 3, wage3, bonus3)
                                inspectedPlayer = null
                            },
                            enabled = !isBusy && career.budgetJuta >= bonus3,
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("renew_contract_3y")
                        ) {
                            Text("+3M · ${formatBudget(bonus3)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            swapCandidate = player
                            inspectedPlayer = null
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tukar Posisi")
                    }
                    if (!player.starter && bundle.squad.size > 11) {
                        OutlinedButton(
                            onClick = {
                                onSellPlayer(player)
                                inspectedPlayer = null
                            },
                            modifier = Modifier.weight(0.8f).height(48.dp)
                        ) {
                            Text("Jual", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerRosterCard(
    player: Player,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Surface(
        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            when {
                isSelected -> MaterialTheme.colorScheme.secondary
                player.injuryMatches > 0 -> CardRed.copy(alpha = 0.55f)
                player.suspendedMatches > 0 -> WarningAmber.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RatingBadge(player.rating, size = 40.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PositionBadge(player.position)
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${player.age}th · SER ${player.attack} · BRT ${player.defense} · Moral ${player.morale}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StaminaBar(player.stamina, modifier = Modifier.fillMaxWidth(0.76f))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (player.injuryMatches > 0) {
                        StatusChip("CEDERA ${player.injuryMatches}", CardRed)
                    }
                    if (player.suspendedMatches > 0) {
                        StatusChip("SKORS ${player.suspendedMatches}", WarningAmber)
                    }
                    if (player.yellowAccumulation > 0) {
                        StatusChip("KK ${player.yellowAccumulation}/3", WarningAmber)
                    }
                    StatusChip(
                        text = if (player.contractSeasons <= 0) "Ktr Habis" else "Ktr ${player.contractSeasons}M",
                        tint = if (player.contractSeasons <= 1) CardRed else BroadcastCyan
                    )
                }
            }
            if (trailing != null) {
                trailing()
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (player.starter) "INTI" else "CAD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (player.starter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (player.goals > 0) {
                        Text(
                            text = "${player.goals} gol",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, tint: Color) {
    Surface(
        color = tint.copy(alpha = 0.16f),
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(0.5.dp, tint.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = tint,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun PlayerStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
