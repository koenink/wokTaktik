package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdsConfig
import com.example.data.Formation
import com.example.data.MatchEventType
import com.example.data.Mentality
import com.example.data.Player
import com.example.data.Pressing
import com.example.data.formatBudget
import com.example.data.parseHexColor
import com.example.data.tacticalModifier
import com.example.ui.components.ClubCrest
import com.example.ui.components.PositionBadge
import com.example.ui.components.RatingBadge
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardRed
import com.example.ui.theme.PitchGrassDark
import com.example.ui.theme.PitchGrassLight
import com.example.ui.theme.PitchLineColor
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.LiveMatchState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveMatchScreen(
    state: LiveMatchState,
    onTogglePause: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSkipToFullTime: () -> Unit,
    onChangeFormation: (Formation) -> Unit,
    onChangeMentality: (Mentality) -> Unit,
    onChangePressing: (Pressing) -> Unit,
    onSubstitute: (outPlayer: Player, inPlayer: Player) -> Unit,
    onDismissGoalBanner: () -> Unit,
    onClose: () -> Unit,
    adsConfig: AdsConfig = AdsConfig(),
    onWatchDoublePrize: () -> Unit = {}
) {
    BackHandler {
        if (state.isFinished && !state.savingResult) {
            onClose()
        } else if (!state.isFinished) {
            onTogglePause()
        }
    }

    var showTacticsSheet by remember { mutableStateOf(false) }
    var showSubSheet by remember { mutableStateOf(false) }
    var selectedOut by remember { mutableStateOf<Player?>(null) }

    val animBallX by animateFloatAsState(targetValue = state.ballX, animationSpec = spring(stiffness = 220f), label = "ballX")
    val animBallY by animateFloatAsState(targetValue = state.ballY, animationSpec = spring(stiffness = 220f), label = "ballY")
    val clubColor = parseHexColor(state.clubColorHex, TurfEmerald)
    val oppColor = parseHexColor(state.fixture.opponentColorHex, BroadcastCyan)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { if (state.isFinished) onClose() else onTogglePause() },
                    enabled = !state.savingResult
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Surface(
                    color = if (state.isFinished) MaterialTheme.colorScheme.secondaryContainer
                    else if (state.isPaused) WarningAmber.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = when {
                            state.isFinished -> "SELESAI · 90'"
                            state.isPaused -> "JEDA · ${state.minute}'"
                            else -> "LIVE · ${state.minute}'"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = when {
                            state.isFinished -> TrophyGold
                            state.isPaused -> WarningAmber
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = state.matchLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.isKnockout) TrophyGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Broadcast Scoreboard Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(clubColor.copy(alpha = 0.18f), Color.Transparent, oppColor.copy(alpha = 0.18f))
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            ClubCrest(state.clubShort, state.clubColorHex, size = 42.dp)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = state.clubShort,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${state.formation.code} · ${state.mentality.label}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${state.userGoals}",
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = ":",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${state.opponentGoals}",
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            ClubCrest(state.fixture.opponentShort, state.fixture.opponentColorHex, size = 42.dp)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = state.fixture.opponentShort,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "OVR ${state.fixture.opponentStrength}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = BroadcastCyan
                            )
                        }
                    }

                    if (state.userPens > 0 || state.opponentPens > 0) {
                        Text(
                            text = "Adu Penalti: ${state.userPens} - ${state.opponentPens}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TrophyGold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Minute Timeline Bar
                    LinearProgressIndicator(
                        progress = { (state.minute / 90f).coerceIn(0f, 1f) },
                        color = if (state.isFinished) TrophyGold else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                    )

                    // Compact Broadcast Stats Strip
                    val poss = state.userPossessionPct
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniMatchStat("Bola", "$poss%-${100 - poss}%")
                        MiniMatchStat("Tembak", "${state.userShotsTotal}-${state.opponentShotsTotal}")
                        MiniMatchStat("Target", "${state.userShots}-${state.opponentShots}")
                        MiniMatchStat("Corner", "${state.userCorners}-${state.opponentCorners}")
                        MiniMatchStat("Kartu", "${state.userYellowCards}-${state.opponentYellowCards}")
                    }
                }
            }

            // Live 2D Tactical Radar Pitch with Player Dots shifting by Formation & Ball
            val dotBorderColor = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.05f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stripes = 12
                    val sw = size.width / stripes
                    for (i in 0 until stripes) {
                        drawRect(
                            color = if (i % 2 == 0) PitchGrassDark else PitchGrassLight,
                            topLeft = Offset(i * sw, 0f),
                            size = Size(sw, size.height)
                        )
                    }
                    val pad = 14f
                    val fieldW = size.width - pad * 2
                    val fieldH = size.height - pad * 2
                    val stroke = Stroke(width = 2.5f)
                    drawRoundRect(
                        color = PitchLineColor,
                        topLeft = Offset(pad, pad),
                        size = Size(fieldW, fieldH),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = stroke
                    )
                    drawLine(
                        color = PitchLineColor,
                        start = Offset(size.width / 2f, pad),
                        end = Offset(size.width / 2f, size.height - pad),
                        strokeWidth = 2.5f
                    )
                    drawCircle(
                        color = PitchLineColor,
                        radius = size.height * 0.22f,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = stroke
                    )
                    // Penalty boxes left & right
                    val boxW = fieldW * 0.14f
                    val boxH = fieldH * 0.56f
                    drawRect(
                        color = PitchLineColor,
                        topLeft = Offset(pad, (size.height - boxH) / 2f),
                        size = Size(boxW, boxH),
                        style = stroke
                    )
                    drawRect(
                        color = PitchLineColor,
                        topLeft = Offset(size.width - pad - boxW, (size.height - boxH) / 2f),
                        size = Size(boxW, boxH),
                        style = stroke
                    )

                    // Draw User 11 tactical dots based on LIVE formation + momentum shift
                    val shift = if (state.userHasPossession) 0.08f else -0.05f
                    state.formation.slots.forEach { slot ->
                        // Rotate vertical formation coordinates onto horizontal pitch (user defends left -> attacks right)
                        val normX = ((1f - slot.yFraction) * 0.72f + shift).coerceIn(0.05f, 0.88f)
                        val normY = slot.xFraction.coerceIn(0.10f, 0.90f)
                        val px = pad + normX * fieldW
                        val py = pad + normY * fieldH
                        drawCircle(color = dotBorderColor, radius = 9.5f, center = Offset(px, py))
                        drawCircle(color = clubColor, radius = 7.5f, center = Offset(px, py))
                    }

                    // Draw minimal Opponent 4-4-2 shape mirrored on the right
                    val oppShift = if (state.userHasPossession) 0.04f else -0.08f
                    Formation.F442.slots.forEach { slot ->
                        val normX = (1f - ((1f - slot.yFraction) * 0.70f - oppShift)).coerceIn(0.12f, 0.95f)
                        val normY = (1f - slot.xFraction).coerceIn(0.10f, 0.90f)
                        val px = pad + normX * fieldW
                        val py = pad + normY * fieldH
                        drawCircle(color = dotBorderColor, radius = 9f, center = Offset(px, py))
                        drawCircle(color = oppColor.copy(alpha = 0.85f), radius = 6.5f, center = Offset(px, py))
                    }

                    // Moving ball indicator
                    val bx = pad + (1f - animBallY) * fieldW
                    val by = pad + animBallX * fieldH
                    val ringColor = if (state.userHasPossession) clubColor else oppColor
                    drawCircle(color = ringColor.copy(alpha = 0.35f), radius = 24f, center = Offset(bx, by))
                    drawCircle(color = Color.White, radius = 9f, center = Offset(bx, by))
                    drawCircle(color = Color.Black, radius = 3.5f, center = Offset(bx, by))
                }
            }

            // Live Interactive Controls OR Full-Time Banner
            if (!state.isFinished) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = onTogglePause,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("match_pause_button")
                    ) {
                        Icon(
                            if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (state.isPaused) "Lanjut" else "Jeda", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onCycleSpeed,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.weight(0.58f).height(48.dp).testTag("match_speed_button")
                    ) {
                        Text("${state.speedMultiplier}x", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = { showTacticsSheet = true },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.weight(0.95f).height(48.dp).testTag("match_tactics_button")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Taktik", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = { showSubSheet = true },
                        enabled = state.subsUsed < 3 && state.activeBench.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                        modifier = Modifier.weight(0.82f).height(48.dp).testTag("match_sub_button")
                    ) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("${state.subsUsed}/3", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onSkipToFullTime,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.height(48.dp).testTag("match_skip_button")
                    ) {
                        Icon(Icons.Filled.FastForward, contentDescription = "Hasil Instan", modifier = Modifier.size(18.dp))
                    }
                }

                // Quick Mentality Bar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Mentality.entries.forEach { m ->
                        FilterChip(
                            selected = m == state.mentality,
                            onClick = { onChangeMentality(m) },
                            label = { Text(m.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("live_mentality_${m.code}")
                        )
                    }
                }
            } else {
                val hasPens = state.userPens > 0 || state.opponentPens > 0
                val userWonMatch = if (state.userGoals != state.opponentGoals) state.userGoals > state.opponentGoals else state.userPens > state.opponentPens
                val outcomeLabel = when {
                    state.wonTitle && state.cupMatch?.competition == "SUPERCUP" -> "JUARA TANTANGAN ASIA!"
                    state.wonTitle && state.isKnockout -> "JUARA PIALA NUSANTARA!"
                    state.wonTitle -> "JUARA LIGA NUSANTARA!"
                    state.isKnockout && userWonMatch && hasPens -> "LOLOS! (PEN ${state.userPens}-${state.opponentPens})"
                    state.isKnockout && userWonMatch -> "LOLOS BABAK BERIKUTNYA!"
                    state.isKnockout && !userWonMatch && hasPens -> "GUGUR (PEN ${state.userPens}-${state.opponentPens})"
                    state.isKnockout -> "TERHENTI DI ${state.matchLabel.uppercase()}"
                    state.userGoals > state.opponentGoals -> "KEMENANGAN!"
                    state.userGoals == state.opponentGoals -> "HASIL SERI"
                    else -> "KEKALAHAN"
                }
                val outcomeColor = when {
                    state.wonTitle -> TrophyGold
                    userWonMatch -> TurfEmerald
                    !state.isKnockout && state.userGoals == state.opponentGoals -> WarningAmber
                    else -> CardRed
                }
                Surface(
                    color = outcomeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, outcomeColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    if (state.wonTitle) Icons.Filled.EmojiEvents else Icons.Filled.SportsSoccer,
                                    contentDescription = null,
                                    tint = outcomeColor
                                )
                                Column {
                                    Text(
                                        outcomeLabel,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = outcomeColor
                                    )
                                    val netCash = state.prizeJuta - state.wageBillJuta
                                    Text(
                                        text = "Pemasukan +${formatBudget(state.prizeJuta)} · Gaji -${formatBudget(state.wageBillJuta)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Arus kas bersih: ${if (netCash >= 0) "+" else ""}${formatBudget(netCash)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (netCash >= 0) TurfEmerald else CardRed
                                    )
                                }
                            }
                            Button(
                                onClick = onClose,
                                enabled = !state.savingResult,
                                modifier = Modifier.testTag("match_finish_button")
                            ) {
                                if (state.savingResult) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Selesai")
                                }
                            }
                        }
                        if (state.goalScorerNames.isNotEmpty()) {
                            Text(
                                text = "Pencetak gol: ${state.goalScorerNames.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (state.injuryWarning != null) {
                            Text(
                                text = "Laporan medis: ${state.injuryWarning}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CardRed
                            )
                        }
                        if (state.savedToCloud && !state.claimedDoublePrize && adsConfig.adsEnabled && adsConfig.rewardedEnabled) {
                            val mult = adsConfig.rewardMultiplier.coerceIn(2, 5)
                            val extraBonus = state.prizeJuta * (mult - 1)
                            OutlinedButton(
                                onClick = onWatchDoublePrize,
                                border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("match_double_prize_ad_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircle,
                                    contentDescription = null,
                                    tint = TrophyGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Tonton Iklan · Hadiah ${mult}× (+${formatBudget(extraBonus)})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TrophyGold
                                )
                            }
                        }
                    }
                }
            }

            // Live Commentary Feed
            Text(
                text = "Komentar Menit per Menit",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 10.dp)
            ) {
                items(state.events) { ev ->
                    val accent = when (ev.type) {
                        MatchEventType.GOAL -> if (ev.isUserTeam) TurfEmerald else CardRed
                        MatchEventType.INJURY -> CardRed
                        MatchEventType.YELLOW_CARD -> WarningAmber
                        MatchEventType.SAVE -> BroadcastCyan
                        MatchEventType.TACTIC, MatchEventType.SUB -> TrophyGold
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        color = when (ev.type) {
                            MatchEventType.GOAL -> accent.copy(alpha = 0.16f)
                            MatchEventType.INJURY -> CardRed.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.surfaceContainer
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = when (ev.type) {
                            MatchEventType.GOAL, MatchEventType.INJURY -> BorderStroke(1.dp, accent)
                            else -> null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${ev.minute}'",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                modifier = Modifier.width(34.dp)
                            )
                            Text(
                                text = ev.text,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (ev.type == MatchEventType.GOAL) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Animated Goal Flash Banner Overlay
        AnimatedVisibility(
            visible = state.lastGoalBanner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 74.dp, start = 24.dp, end = 24.dp)
        ) {
            state.lastGoalBanner?.let { banner ->
                val color = if (banner.isUserGoal) TurfEmerald else CardRed
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.dp, color),
                    shadowElevation = 10.dp,
                    modifier = Modifier.clickable { onDismissGoalBanner() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.SportsSoccer, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
                        Column {
                            Text(
                                text = if (banner.isUserGoal) "GOLLL! (${banner.minute}')" else "GOL LAWAN (${banner.minute}')",
                                style = MaterialTheme.typography.titleLarge,
                                color = color
                            )
                            Text(
                                text = banner.scorerName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    // Dedicated Live Tactics Modal Bottom Sheet (Formation + Mentality + Pressing)
    if (showTacticsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTacticsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Instruksi Taktik Langsung",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Formation Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Formasi Tim", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Formation.entries.forEach { f ->
                            val selected = f == state.formation
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onChangeFormation(f) }
                                    .testTag("live_formation_${f.code}")
                            ) {
                                Text(
                                    text = f.code,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = state.formation.tacticalModifier().summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Mentality Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gaya Bermain", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Mentality.entries.forEach { m ->
                            FilterChip(
                                selected = m == state.mentality,
                                onClick = { onChangeMentality(m) },
                                label = { Text(m.label) }
                            )
                        }
                    }
                }

                // Pressing Picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Intensitas Pressing", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Pressing.entries.forEach { p ->
                            FilterChip(
                                selected = p == state.pressing,
                                onClick = { onChangePressing(p) },
                                label = { Text("${p.label} (-${p.staminaDrain}% stm)") },
                                modifier = Modifier.testTag("live_pressing_${p.code}")
                            )
                        }
                    }
                }

                Button(
                    onClick = { showTacticsSheet = false },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Terapkan & Lanjutkan")
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showSubSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showSubSheet = false
                selectedOut = null
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (selectedOut == null) "Pilih Pemain Keluar" else "Pilih Pemain Masuk (${selectedOut?.name})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val list = if (selectedOut == null) state.activeStarters else state.activeBench
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(list, key = { it.id }) { p ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (selectedOut == null) {
                                        selectedOut = p
                                    } else {
                                        onSubstitute(selectedOut!!, p)
                                        selectedOut = null
                                        showSubSheet = false
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RatingBadge(p.rating, size = 34.dp)
                                PositionBadge(p.position)
                                Text(
                                    p.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "Stamina ${p.stamina}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun MiniMatchStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
