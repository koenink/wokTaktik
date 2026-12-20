package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Formation
import com.example.data.Player
import com.example.data.PlayerPosition
import com.example.data.parseHexColor
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardRed
import com.example.ui.theme.PitchGrassDark
import com.example.ui.theme.PitchGrassLight
import com.example.ui.theme.PitchLineColor
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.WarningAmber

@Composable
fun ClubCrest(
    shortName: String,
    colorHex: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val clubColor = parseHexColor(colorHex, MaterialTheme.colorScheme.primary)
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.28f),
        color = clubColor.copy(alpha = 0.22f),
        border = BorderStroke(1.5.dp, clubColor.copy(alpha = 0.9f))
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.background(
                Brush.linearGradient(
                    colors = listOf(clubColor.copy(alpha = 0.35f), Color.Transparent)
                )
            )
        ) {
            Text(
                text = shortName.take(3).uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = (size.value * 0.28f).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PositionBadge(positionCode: String, modifier: Modifier = Modifier) {
    val pos = PlayerPosition.fromCode(positionCode)
    val tint = when (pos) {
        PlayerPosition.GK -> TrophyGold
        PlayerPosition.DEF -> BroadcastCyan
        PlayerPosition.MID -> TurfEmerald
        PlayerPosition.FWD -> CardRed
    }
    Surface(
        color = tint.copy(alpha = 0.18f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = pos.code,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = tint,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun RatingBadge(rating: Int, size: Dp = 36.dp, modifier: Modifier = Modifier) {
    val tint = when {
        rating >= 82 -> TrophyGold
        rating >= 75 -> TurfEmerald
        rating >= 70 -> BroadcastCyan
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = tint.copy(alpha = 0.16f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.6f)),
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = rating.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = (size.value * 0.42f).sp),
                color = tint
            )
        }
    }
}

@Composable
fun StaminaBar(stamina: Int, modifier: Modifier = Modifier) {
    val frac = (stamina.coerceIn(0, 100)) / 100f
    val color = when {
        stamina >= 75 -> TurfEmerald
        stamina >= 50 -> WarningAmber
        else -> CardRed
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
        Text(
            text = "$stamina%",
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun FormPill(code: String, modifier: Modifier = Modifier) {
    val (label, tint) = when (code) {
        "W" -> "M" to TurfEmerald
        "D" -> "S" to WarningAmber
        else -> "K" to CardRed
    }
    Surface(
        color = tint.copy(alpha = 0.2f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = modifier.size(26.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tint
            )
        }
    }
}

@Composable
fun TacticalPitchCanvas(
    formation: Formation,
    starters: List<Player>,
    clubColorHex: String,
    selectedPlayerId: String? = null,
    onPlayerTap: (Player) -> Unit,
    modifier: Modifier = Modifier
) {
    val clubColor = parseHexColor(clubColorHex, MaterialTheme.colorScheme.primary)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(0.76f)
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        val w = maxWidth
        val h = maxHeight

        // Pitch turf stripes and crisp markings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stripes = 10
            val stripeH = size.height / stripes
            for (i in 0 until stripes) {
                drawRect(
                    color = if (i % 2 == 0) PitchGrassDark else PitchGrassLight,
                    topLeft = Offset(0f, i * stripeH),
                    size = Size(size.width, stripeH)
                )
            }
            val pad = size.width * 0.05f
            val fieldW = size.width - pad * 2
            val fieldH = size.height - pad * 2
            val stroke = Stroke(width = 3f)

            // Outer boundary
            drawRoundRect(
                color = PitchLineColor,
                topLeft = Offset(pad, pad),
                size = Size(fieldW, fieldH),
                cornerRadius = CornerRadius(10f, 10f),
                style = stroke
            )
            // Halfway line
            drawLine(
                color = PitchLineColor,
                start = Offset(pad, size.height / 2f),
                end = Offset(size.width - pad, size.height / 2f),
                strokeWidth = 3f
            )
            // Center circle
            drawCircle(
                color = PitchLineColor,
                radius = size.width * 0.13f,
                center = Offset(size.width / 2f, size.height / 2f),
                style = stroke
            )
            drawCircle(
                color = PitchLineColor,
                radius = 5f,
                center = Offset(size.width / 2f, size.height / 2f)
            )
            // Top penalty box
            val boxW = fieldW * 0.56f
            val boxH = fieldH * 0.17f
            drawRect(
                color = PitchLineColor,
                topLeft = Offset((size.width - boxW) / 2f, pad),
                size = Size(boxW, boxH),
                style = stroke
            )
            // Bottom penalty box
            drawRect(
                color = PitchLineColor,
                topLeft = Offset((size.width - boxW) / 2f, size.height - pad - boxH),
                size = Size(boxW, boxH),
                style = stroke
            )
            // Six-yard boxes
            val smallW = fieldW * 0.28f
            val smallH = fieldH * 0.07f
            drawRect(
                color = PitchLineColor,
                topLeft = Offset((size.width - smallW) / 2f, pad),
                size = Size(smallW, smallH),
                style = stroke
            )
            drawRect(
                color = PitchLineColor,
                topLeft = Offset((size.width - smallW) / 2f, size.height - pad - smallH),
                size = Size(smallW, smallH),
                style = stroke
            )
        }

        // Map starters onto formation slots safely
        val slottedMap = starters.associateBy { it.slotIndex }
        val unassigned = starters.filter { it.slotIndex !in 0..10 }.toMutableList()

        formation.slots.forEach { slot ->
            val player = slottedMap[slot.index] ?: unassigned.removeFirstOrNull()
            if (player != null) {
                val isSelected = player.id == selectedPlayerId
                val nodeSize = 48.dp
                val xOffset = (w * slot.xFraction) - nodeSize / 2
                val yOffset = (h * slot.yFraction) - nodeSize / 2

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .offset(x = xOffset, y = yOffset)
                        .minimumInteractiveComponentSize()
                        .clickable { onPlayerTap(player) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.secondary
                                        !player.available -> CardRed.copy(alpha = 0.85f)
                                        else -> clubColor.copy(alpha = 0.92f)
                                    }
                                )
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.5.dp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.background,
                                    shape = CircleShape
                                )
                        ) {
                            Text(
                                text = player.rating.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.background
                            )
                        }
                        if (player.injuryMatches > 0 || player.suspendedMatches > 0) {
                            val badgeColor = if (player.injuryMatches > 0) CardRed else WarningAmber
                            val badgeText = if (player.injuryMatches > 0) "+" else "S"
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 3.dp, y = (-3).dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(badgeColor)
                                    .border(1.dp, MaterialTheme.colorScheme.background, CircleShape)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.background.copy(alpha = 0.86f),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = player.name.substringAfterLast(" ").take(9),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}
