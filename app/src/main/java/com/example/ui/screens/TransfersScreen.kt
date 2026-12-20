package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CareerBundle
import com.example.data.MarketPlayer
import com.example.data.Player
import com.example.data.formatBudget
import com.example.ui.components.PositionBadge
import com.example.ui.components.RatingBadge
import com.example.ui.components.SponsoredNativeAdCard
import com.example.ui.theme.BroadcastCyan
import com.example.ui.theme.CardRed
import com.example.ui.theme.TrophyGold
import com.example.ui.theme.TurfEmerald
import com.example.ui.theme.WarningAmber
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class MarketSort(val label: String) {
    RATING("OVR Tertinggi"),
    CHEAPEST("Termurah"),
    PRICIEST("Termahal"),
    YOUNGEST("Termuda")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransfersScreen(
    bundle: CareerBundle,
    isBusy: Boolean,
    onBuyPlayer: (MarketPlayer, Int, Int) -> Unit,
    onSellPlayer: (Player) -> Unit,
    onRefreshMarket: () -> Unit,
    onFreeScout: () -> Unit = {}
) {
    val career = bundle.career ?: return
    val weeklyWageBill = remember(bundle.squad) { bundle.squad.sumOf { it.wageJuta } }
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Beli, 1 = Jual
    var selectedPos by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSort by remember { mutableStateOf(MarketSort.RATING) }
    var inspectedMarketPlayer by remember { mutableStateOf<MarketPlayer?>(null) }

    val filteredMarket = remember(bundle.market, selectedPos, searchQuery, selectedSort) {
        val q = searchQuery.trim().lowercase()
        val base = bundle.market.filter { mp ->
            (selectedPos == "ALL" || mp.position == selectedPos) &&
                (q.isEmpty() || mp.name.lowercase().contains(q) || mp.originClub.lowercase().contains(q))
        }
        when (selectedSort) {
            MarketSort.RATING -> base.sortedByDescending { it.rating }
            MarketSort.CHEAPEST -> base.sortedBy { it.priceJuta }
            MarketSort.PRICIEST -> base.sortedByDescending { it.priceJuta }
            MarketSort.YOUNGEST -> base.sortedBy { it.age }
        }
    }

    val sellableSquad = bundle.squad.filter {
        !it.starter && (selectedPos == "ALL" || it.position == selectedPos)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header with budget & scout refresh
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Bursa Transfer",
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
                Text(
                    text = "Gaji tim: ${formatBudget(weeklyWageBill)}/pekan",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (tabIndex == 0) {
                OutlinedButton(
                    onClick = onRefreshMarket,
                    enabled = !isBusy && career.budgetJuta >= 500,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("refresh_market_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Scout · 500Jt", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Buy / Sell Segmented Switch
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            SegmentedButton(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("transfer_tab_buy")
            ) {
                Text("Beli Pemain (${bundle.market.size})")
            }
            SegmentedButton(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("transfer_tab_sell")
            ) {
                Text("Jual Cadangan (${bundle.squad.count { !it.starter }})")
            }
        }

        if (tabIndex == 0 && bundle.adsConfig.adsEnabled && bundle.adsConfig.rewardedEnabled) {
            OutlinedButton(
                onClick = onFreeScout,
                enabled = !isBusy,
                border = BorderStroke(1.dp, TrophyGold.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(48.dp)
                    .testTag("free_market_scout_ad_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayCircle,
                    contentDescription = null,
                    tint = TrophyGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Scout Bursa Gratis · Tonton Iklan",
                    style = MaterialTheme.typography.labelLarge,
                    color = TrophyGold
                )
            }
        }

        if (tabIndex == 0) {
            // Search input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari nama pemain atau klub asal...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("transfer_search_input")
            )
        }

        // Position Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "Semua", "GK" to "GK", "DEF" to "DEF", "MID" to "MID", "FWD" to "FWD").forEach { (code, label) ->
                FilterChip(
                    selected = selectedPos == code,
                    onClick = { selectedPos = code },
                    label = { Text(label) },
                    modifier = Modifier.testTag("transfer_filter_$code")
                )
            }
        }

        if (tabIndex == 0) {
            // Sort Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MarketSort.entries.forEach { sort ->
                    FilterChip(
                        selected = selectedSort == sort,
                        onClick = { selectedSort = sort },
                        label = { Text(sort.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("transfer_sort_${sort.name.lowercase()}")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (tabIndex == 0) {
                if (filteredMarket.isEmpty()) {
                    item {
                        EmptyTransferState(
                            title = "Tidak ada pemain ditemukan",
                            subtitle = "Ubah filter posisi/pencarian atau gunakan pemandu bakat (Scout) untuk membuka daftar target baru."
                        )
                    }
                } else {
                    val showNativeAd = bundle.adsConfig.adsEnabled &&
                        (bundle.adsConfig.nativeEnabled || (bundle.adsConfig.houseAdEnabled && bundle.adsConfig.houseAdTitle.isNotBlank()))
                    val adInsertIndex = 2.coerceAtMost((filteredMarket.size - 1).coerceAtLeast(0))
                    itemsIndexed(filteredMarket, key = { _, mp -> mp.id }) { index, mp ->
                        val affordable = career.budgetJuta >= mp.priceJuta
                        val canBuy = affordable && bundle.squad.size < 26
                        val currentBestAtPos = bundle.squad
                            .filter { it.position == mp.position }
                            .maxByOrNull { it.rating }
                        val diff = currentBestAtPos?.let { mp.rating - it.rating }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (affordable) MaterialTheme.colorScheme.outlineVariant
                                else CardRed.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { inspectedMarketPlayer = mp }
                                .testTag("market_card_${mp.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RatingBadge(mp.rating, size = 46.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        PositionBadge(mp.position)
                                        Text(
                                            text = mp.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = "${mp.originClub} · ${mp.age} th · Gaji ${formatBudget(mp.wageJuta)}/pkn",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "SER ${mp.attack} · BRT ${mp.defense}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BroadcastCyan
                                        )
                                        if (diff != null && diff > 0) {
                                            Text(
                                                text = "+$diff OVR",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = TurfEmerald
                                            )
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Button(
                                        onClick = { inspectedMarketPlayer = mp },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (canBuy) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = if (canBuy) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("inspect_market_${mp.id}")
                                    ) {
                                        Text(
                                            text = formatBudget(mp.priceJuta).replace("Rp ", ""),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    if (!affordable) {
                                        Text(
                                            text = "Kurang dana",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CardRed
                                        )
                                    }
                                }
                            }
                        }
                        if (showNativeAd && index == adInsertIndex) {
                            Spacer(modifier = Modifier.height(10.dp))
                            SponsoredNativeAdCard(config = bundle.adsConfig)
                        }
                    }
                }
            } else {
                if (sellableSquad.isEmpty()) {
                    item {
                        EmptyTransferState(
                            title = "Tidak ada pemain cadangan",
                            subtitle = "Hanya pemain cadangan yang bisa dijual. Pindahkan pemain inti ke bangku cadangan lewat tab Skuad."
                        )
                    }
                } else {
                    items(sellableSquad, key = { it.id }) { player ->
                        val salePrice = (player.valueJuta * 0.90).toInt().coerceAtLeast(500)
                        PlayerRosterCard(
                            player = player,
                            onClick = {},
                            trailing = {
                                Button(
                                    onClick = { onSellPlayer(player) },
                                    enabled = !isBusy && bundle.squad.size > 11,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Jual\n${formatBudget(salePrice).replace("Rp ", "")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Player Scouting, Negotiation & Recruitment Detail Sheet
    inspectedMarketPlayer?.let { mp ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var offerPercent by remember(mp.id) { mutableIntStateOf(90) }
        var attemptsUsed by remember(mp.id) { mutableIntStateOf(0) }
        var negotiatedAccepted by remember(mp.id) { mutableStateOf(false) }
        var agreedPrice by remember(mp.id) { mutableIntStateOf(mp.priceJuta) }
        var agreedWage by remember(mp.id) { mutableIntStateOf(mp.wageJuta) }
        var negotiationMessage by remember(mp.id) { mutableStateOf<String?>(null) }
        var counterOfferPrice by remember(mp.id) { mutableStateOf<Int?>(null) }

        val currentOfferPrice = remember(mp.priceJuta, offerPercent) {
            ((mp.priceJuta * offerPercent) / 100.0).roundToInt().coerceAtLeast(100)
        }
        val activePrice = if (negotiatedAccepted) agreedPrice else currentOfferPrice
        val activeWage = if (negotiatedAccepted) agreedWage else mp.wageJuta
        val remaining = career.budgetJuta - activePrice
        val affordable = remaining >= 0
        val squadHasSpace = bundle.squad.size < 26
        val acceptChancePct = when {
            offerPercent >= 98 -> 100
            offerPercent >= 92 -> 82
            offerPercent >= 85 -> 58
            offerPercent >= 78 -> 34
            else -> 16
        }
        val chanceColor = when {
            acceptChancePct >= 80 -> TurfEmerald
            acceptChancePct >= 50 -> WarningAmber
            else -> CardRed
        }
        val chanceLabel = when {
            acceptChancePct >= 99 -> "Pasti Diterima"
            acceptChancePct >= 80 -> "Tinggi ($acceptChancePct%)"
            acceptChancePct >= 50 -> "Sedang ($acceptChancePct%)"
            else -> "Berisiko ($acceptChancePct%)"
        }
        val bestSamePos = bundle.squad
            .filter { it.position == mp.position }
            .maxByOrNull { it.rating }

        ModalBottomSheet(
            onDismissRequest = { inspectedMarketPlayer = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RatingBadge(mp.rating, size = 54.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mp.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PositionBadge(mp.position)
                            Text(
                                text = "${mp.originClub} · ${mp.age} th",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Detailed Stat Bars
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatProgressRow("Overall (OVR)", mp.rating, TrophyGold)
                    StatProgressRow("Serangan (SER)", mp.attack, TurfEmerald)
                    StatProgressRow("Pertahanan (BRT)", mp.defense, BroadcastCyan)
                }

                // Comparison with squad's current best at same position
                if (bestSamePos != null) {
                    val diff = mp.rating - bestSamePos.rating
                    val diffColor = if (diff > 0) TurfEmerald else if (diff == 0) TrophyGold else CardRed
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = diffColor)
                            Text(
                                text = when {
                                    diff > 0 -> "+$diff lebih kuat dari ${bestSamePos.name} (${bestSamePos.rating})"
                                    diff == 0 -> "Setara dengan ${bestSamePos.name} (${bestSamePos.rating})"
                                    else -> "$diff di bawah ${bestSamePos.name} (${bestSamePos.rating})"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Interactive Negotiation Section
                if (!negotiatedAccepted) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Negosiasi Tawaran ($offerPercent%)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = chanceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = chanceColor
                            )
                        }
                        Slider(
                            value = offerPercent.toFloat(),
                            onValueChange = { offerPercent = it.roundToInt().coerceIn(70, 100) },
                            valueRange = 70f..100f,
                            steps = 29,
                            enabled = attemptsUsed < 2 && !isBusy,
                            modifier = Modifier.testTag("negotiation_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(80 to "-20%", 90 to "-10%", 100 to "Penuh").forEach { (pct, label) ->
                                FilterChip(
                                    selected = offerPercent == pct,
                                    onClick = { offerPercent = pct },
                                    enabled = attemptsUsed < 2 && !isBusy,
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("offer_chip_$pct")
                                )
                            }
                        }
                    }
                }

                if (negotiationMessage != null) {
                    val isOk = negotiatedAccepted
                    Surface(
                        color = if (isOk) TurfEmerald.copy(alpha = 0.14f) else WarningAmber.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isOk) TurfEmerald else WarningAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = negotiationMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val counter = counterOfferPrice
                            if (!negotiatedAccepted && counter != null) {
                                OutlinedButton(
                                    onClick = {
                                        agreedPrice = counter
                                        agreedWage = mp.wageJuta
                                        negotiatedAccepted = true
                                        negotiationMessage = "Tawaran balasan ${formatBudget(counter)} diterima!"
                                    },
                                    enabled = career.budgetJuta >= counter && squadHasSpace && !isBusy,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("accept_counter_offer_button")
                                ) {
                                    Text("Terima Tawaran Balasan (${formatBudget(counter)})")
                                }
                            }
                        }
                    }
                }

                // Budget Breakdown
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Harga Diminta", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatBudget(mp.priceJuta), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tawaran / Sepakat", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("-${formatBudget(activePrice)}", style = MaterialTheme.typography.labelLarge, color = TrophyGold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Gaji Mingguan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${formatBudget(activeWage)}/pekan", style = MaterialTheme.typography.labelMedium, color = BroadcastCyan)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Sisa Anggaran", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = if (affordable) formatBudget(remaining) else "Kurang ${formatBudget(-remaining)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (affordable) TurfEmerald else CardRed
                        )
                    }
                }

                if (!affordable || !squadHasSpace) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (!affordable) "Anggaran tidak mencukupi. Turunkan tawaran atau jual pemain cadangan."
                                else "Skuad sudah penuh (maks. 26 pemain).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (negotiatedAccepted || offerPercent >= 100) {
                    Button(
                        onClick = {
                            onBuyPlayer(mp, activePrice, activeWage)
                            inspectedMarketPlayer = null
                        },
                        enabled = affordable && squadHasSpace && !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_recruit_button")
                    ) {
                        Text(
                            text = if (affordable && squadHasSpace) "Rekrut Sekarang (${formatBudget(activePrice)})"
                            else "Tidak Dapat Direkrut",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val roll = Random.nextInt(100)
                                attemptsUsed += 1
                                if (roll < acceptChancePct) {
                                    agreedPrice = currentOfferPrice
                                    agreedWage = if (offerPercent < 85) (mp.wageJuta * 1.1).roundToInt() else mp.wageJuta
                                    negotiatedAccepted = true
                                    counterOfferPrice = null
                                    negotiationMessage = "${mp.originClub} menerima tawaran ${formatBudget(currentOfferPrice)}! Klik Rekrut untuk menuntaskan."
                                } else {
                                    val counter = ((mp.priceJuta + currentOfferPrice) / 2.0).roundToInt()
                                    counterOfferPrice = counter
                                    negotiationMessage = if (attemptsUsed >= 2) {
                                        "${mp.originClub} menolak tawaranmu. Tawaran akhir mereka: ${formatBudget(counter)}."
                                    } else {
                                        "${mp.originClub} menolak, mereka meminta ${formatBudget(counter)}. Sisa 1 kesempatan menawar."
                                    }
                                }
                            },
                            enabled = affordable && squadHasSpace && attemptsUsed < 2 && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("submit_offer_button")
                        ) {
                            Text(
                                text = "Tawar ${formatBudget(currentOfferPrice)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onBuyPlayer(mp, mp.priceJuta, mp.wageJuta)
                                inspectedMarketPlayer = null
                            },
                            enabled = career.budgetJuta >= mp.priceJuta && squadHasSpace && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp).testTag("buy_full_price_button")
                        ) {
                            Text("Penuh", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun StatProgressRow(label: String, value: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$value", style = MaterialTheme.typography.labelLarge, color = color)
        }
        LinearProgressIndicator(
            progress = { (value / 99f).coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun EmptyTransferState(title: String, subtitle: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Filled.ShoppingBag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
