package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class PlayerPosition(val code: String, val label: String) {
    GK("GK", "Kiper"),
    DEF("DEF", "Bek"),
    MID("MID", "Gelandang"),
    FWD("FWD", "Penyerang");

    companion object {
        fun fromCode(raw: String): PlayerPosition =
            entries.firstOrNull { it.code == raw } ?: MID
    }
}

enum class Formation(val code: String, val label: String, val slots: List<PitchSlot>) {
    F433(
        code = "4-3-3",
        label = "4-3-3 Menyerang",
        slots = listOf(
            PitchSlot(0, PlayerPosition.GK, 0.50f, 0.88f, "GK"),
            PitchSlot(1, PlayerPosition.DEF, 0.16f, 0.71f, "LB"),
            PitchSlot(2, PlayerPosition.DEF, 0.38f, 0.74f, "CB"),
            PitchSlot(3, PlayerPosition.DEF, 0.62f, 0.74f, "CB"),
            PitchSlot(4, PlayerPosition.DEF, 0.84f, 0.71f, "RB"),
            PitchSlot(5, PlayerPosition.MID, 0.25f, 0.49f, "CM"),
            PitchSlot(6, PlayerPosition.MID, 0.50f, 0.54f, "CDM"),
            PitchSlot(7, PlayerPosition.MID, 0.75f, 0.49f, "CM"),
            PitchSlot(8, PlayerPosition.FWD, 0.20f, 0.25f, "LW"),
            PitchSlot(9, PlayerPosition.FWD, 0.50f, 0.18f, "ST"),
            PitchSlot(10, PlayerPosition.FWD, 0.80f, 0.25f, "RW")
        )
    ),
    F442(
        code = "4-4-2",
        label = "4-4-2 Klasik",
        slots = listOf(
            PitchSlot(0, PlayerPosition.GK, 0.50f, 0.88f, "GK"),
            PitchSlot(1, PlayerPosition.DEF, 0.16f, 0.72f, "LB"),
            PitchSlot(2, PlayerPosition.DEF, 0.38f, 0.74f, "CB"),
            PitchSlot(3, PlayerPosition.DEF, 0.62f, 0.74f, "CB"),
            PitchSlot(4, PlayerPosition.DEF, 0.84f, 0.72f, "RB"),
            PitchSlot(5, PlayerPosition.MID, 0.18f, 0.48f, "LM"),
            PitchSlot(6, PlayerPosition.MID, 0.40f, 0.52f, "CM"),
            PitchSlot(7, PlayerPosition.MID, 0.60f, 0.52f, "CM"),
            PitchSlot(8, PlayerPosition.MID, 0.82f, 0.48f, "RM"),
            PitchSlot(9, PlayerPosition.FWD, 0.35f, 0.22f, "ST"),
            PitchSlot(10, PlayerPosition.FWD, 0.65f, 0.22f, "ST")
        )
    ),
    F352(
        code = "3-5-2",
        label = "3-5-2 Dominasi",
        slots = listOf(
            PitchSlot(0, PlayerPosition.GK, 0.50f, 0.88f, "GK"),
            PitchSlot(1, PlayerPosition.DEF, 0.26f, 0.74f, "CB"),
            PitchSlot(2, PlayerPosition.DEF, 0.50f, 0.75f, "CB"),
            PitchSlot(3, PlayerPosition.DEF, 0.74f, 0.74f, "CB"),
            PitchSlot(4, PlayerPosition.MID, 0.13f, 0.50f, "LWB"),
            PitchSlot(5, PlayerPosition.MID, 0.33f, 0.53f, "CM"),
            PitchSlot(6, PlayerPosition.MID, 0.50f, 0.45f, "CAM"),
            PitchSlot(7, PlayerPosition.MID, 0.67f, 0.53f, "CM"),
            PitchSlot(8, PlayerPosition.MID, 0.87f, 0.50f, "RWB"),
            PitchSlot(9, PlayerPosition.FWD, 0.36f, 0.21f, "ST"),
            PitchSlot(10, PlayerPosition.FWD, 0.64f, 0.21f, "ST")
        )
    ),
    F4231(
        code = "4-2-3-1",
        label = "4-2-3-1 Taktis",
        slots = listOf(
            PitchSlot(0, PlayerPosition.GK, 0.50f, 0.88f, "GK"),
            PitchSlot(1, PlayerPosition.DEF, 0.16f, 0.73f, "LB"),
            PitchSlot(2, PlayerPosition.DEF, 0.38f, 0.75f, "CB"),
            PitchSlot(3, PlayerPosition.DEF, 0.62f, 0.75f, "CB"),
            PitchSlot(4, PlayerPosition.DEF, 0.84f, 0.73f, "RB"),
            PitchSlot(5, PlayerPosition.MID, 0.36f, 0.57f, "CDM"),
            PitchSlot(6, PlayerPosition.MID, 0.64f, 0.57f, "CDM"),
            PitchSlot(7, PlayerPosition.MID, 0.20f, 0.38f, "LAM"),
            PitchSlot(8, PlayerPosition.MID, 0.50f, 0.39f, "CAM"),
            PitchSlot(9, PlayerPosition.MID, 0.80f, 0.38f, "RAM"),
            PitchSlot(10, PlayerPosition.FWD, 0.50f, 0.18f, "ST")
        )
    );

    companion object {
        fun fromCode(raw: String): Formation =
            entries.firstOrNull { it.code == raw } ?: F433
    }
}

data class PitchSlot(
    val index: Int,
    val preferredPosition: PlayerPosition,
    val xFraction: Float,
    val yFraction: Float,
    val roleLabel: String
)

enum class Mentality(val code: String, val label: String, val attackMod: Double, val defenseMod: Double) {
    ATTACKING("ATTACKING", "Menyerang", 1.18, 0.88),
    BALANCED("BALANCED", "Seimbang", 1.00, 1.00),
    DEFENSIVE("DEFENSIVE", "Bertahan", 0.84, 1.18),
    COUNTER("COUNTER", "Serangan Balik", 1.06, 1.08);

    companion object {
        fun fromCode(raw: String): Mentality =
            entries.firstOrNull { it.code == raw } ?: BALANCED
    }
}

enum class Pressing(val code: String, val label: String, val momentumMod: Double, val staminaDrain: Int) {
    HIGH("HIGH", "Tinggi", 1.08, 16),
    MEDIUM("MEDIUM", "Sedang", 1.00, 11),
    LOW("LOW", "Rendah", 0.94, 7);

    companion object {
        fun fromCode(raw: String): Pressing =
            entries.firstOrNull { it.code == raw } ?: MEDIUM
    }
}

enum class TrainingFocus(val label: String, val subtitle: String, val costJuta: Int) {
    ATTACK("Latihan Serangan", "+1 Serang untuk 5 pemain depan & gelandang", 800),
    DEFENSE("Latihan Bertahan", "+1 Bertahan untuk kiper & pemain belakang", 800),
    RECOVERY("Pemulihan & Medis", "+20 Stamina, +10 Moral & -1 laga cedera", 750),
    TACTICS("Sesi Taktik Tim", "+1 OVR & +8 Stamina untuk 4 pemain inti", 1200)
}

enum class SponsorTier(
    val code: String,
    val label: String,
    val category: String,
    val weeklyIncomeJuta: Int,
    val winBonusJuta: Int,
    val minStadiumLevel: Int,
    val tagline: String
) {
    NONE("NONE", "Tanpa Sponsor", "-", 0, 0, 1, "Pilih sponsor untuk pemasukan rutin"),
    NUSANTARA_AIR("NUSANTARA_AIR", "Nusantara Air", "Maskapai", 350, 300, 1, "Mitra penerbangan resmi liga"),
    GARUDA_PAY("GARUDA_PAY", "GarudaPay", "Fintech", 650, 500, 2, "Bonus digital untuk stadion Lv.2+"),
    KILAT_ENERGY("KILAT_ENERGY", "Kilat Energy", "Minuman Energi", 1000, 800, 3, "Kontrak premium stadion Lv.3+"),
    MEGA_BANK("MEGA_BANK", "MegaBank Nusantara", "Perbankan", 1500, 1200, 4, "Sponsor utama stadion Lv.4+");

    companion object {
        fun fromCode(raw: String): SponsorTier =
            entries.firstOrNull { it.code == raw } ?: NONE
    }
}

data class FacilityLevelInfo(
    val level: Int,
    val title: String,
    val statLabel: String,
    val bonusLabel: String,
    val upgradeCostJuta: Int
)

fun stadiumInfo(level: Int): FacilityLevelInfo = when (level.coerceIn(1, 5)) {
    1 -> FacilityLevelInfo(1, "Stadion Kota", "12.000 kursi", "Tiket +Rp 900 Jt · Kandang +0", 6000)
    2 -> FacilityLevelInfo(2, "Stadion Nusantara", "22.000 kursi", "Tiket +Rp 1,4 M · Kandang +1", 12000)
    3 -> FacilityLevelInfo(3, "Arena Garuda", "35.000 kursi", "Tiket +Rp 2,0 M · Kandang +2", 20000)
    4 -> FacilityLevelInfo(4, "Megastadion Utama", "52.000 kursi", "Tiket +Rp 2,8 M · Kandang +3", 32000)
    else -> FacilityLevelInfo(5, "Katedral Sepakbola", "75.000 kursi", "Tiket +Rp 3,8 M · Kandang +4", 0)
}

fun stadiumGateRevenue(level: Int): Int = when (level.coerceIn(1, 5)) {
    1 -> 900
    2 -> 1400
    3 -> 2000
    4 -> 2800
    else -> 3800
}

fun academyInfo(level: Int): FacilityLevelInfo = when (level.coerceIn(1, 5)) {
    1 -> FacilityLevelInfo(1, "Akademi Dasar", "Potensi 74–82", "Talenta OVR 58–66", 5000)
    2 -> FacilityLevelInfo(2, "Pusat Diklat", "Potensi 77–86", "Talenta OVR 62–70", 10000)
    3 -> FacilityLevelInfo(3, "Akademi Regional", "Potensi 80–89", "Talenta OVR 66–74", 16000)
    4 -> FacilityLevelInfo(4, "Akademi Nasional", "Potensi 83–92", "Talenta OVR 70–77", 24000)
    else -> FacilityLevelInfo(5, "La Masia Nusantara", "Potensi 86–95", "Talenta OVR 73–80", 0)
}

@Keep
@IgnoreExtraProperties
data class CareerState(
    @DocumentId val id: String = "main",
    val userId: String = "",
    val clubName: String = "Garuda United",
    val clubShort: String = "GRD",
    val clubColorHex: String = "#22E58B",
    val managerName: String = "Manajer",
    val season: Int = 1,
    val matchday: Int = 1,
    val budgetJuta: Int = 25000,
    val trophies: Int = 0,
    val formation: String = "4-3-3",
    val mentality: String = "BALANCED",
    val pressing: String = "MEDIUM",
    val trainingDoneMatchday: Int = 0,
    val lastForm: List<String> = emptyList(),
    val lastRoundScores: List<String> = emptyList(),
    val stadiumLevel: Int = 1,
    val academyLevel: Int = 1,
    val sponsorId: String = SponsorTier.NONE.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Player(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val position: String = "MID",
    val rating: Int = 70,
    val attack: Int = 65,
    val defense: Int = 65,
    val stamina: Int = 95,
    val age: Int = 24,
    val valueJuta: Int = 3000,
    val goals: Int = 0,
    val assists: Int = 0,
    val starter: Boolean = false,
    val slotIndex: Int = -1,
    val wageJuta: Int = 120,
    val contractSeasons: Int = 2,
    val injuryMatches: Int = 0,
    val yellowAccumulation: Int = 0,
    val suspendedMatches: Int = 0,
    val morale: Int = 78,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val available: Boolean get() = injuryMatches <= 0 && suspendedMatches <= 0
}

@Keep
@IgnoreExtraProperties
data class MarketPlayer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val position: String = "MID",
    val rating: Int = 72,
    val attack: Int = 68,
    val defense: Int = 68,
    val age: Int = 23,
    val priceJuta: Int = 4500,
    val originClub: String = "Liga Asia",
    val wageJuta: Int = 150,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class YouthProspect(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val position: String = "MID",
    val rating: Int = 62,
    val potential: Int = 78,
    val attack: Int = 60,
    val defense: Int = 58,
    val age: Int = 17,
    val promoteCostJuta: Int = 400,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SeasonRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val season: Int = 1,
    val finalRank: Int = 1,
    val champion: Boolean = false,
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val gf: Int = 0,
    val ga: Int = 0,
    val points: Int = 0,
    val topScorerName: String = "-",
    val topScorerGoals: Int = 0,
    val topAssistName: String = "-",
    val topAssistCount: Int = 0,
    val mvpName: String = "-",
    val mvpRating: Int = 70,
    val bestYoungName: String = "-",
    val bestYoungAge: Int = 20,
    val cupChampion: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CupMatch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val season: Int = 1,
    val competition: String = "CUP",
    val round: Int = 1,
    val slot: Int = 0,
    val homeName: String = "",
    val homeShort: String = "",
    val homeColorHex: String = "#22E58B",
    val homeStrength: Int = 72,
    val homeIsUser: Boolean = false,
    val awayName: String = "",
    val awayShort: String = "",
    val awayColorHex: String = "#38BDF8",
    val awayStrength: Int = 72,
    val awayIsUser: Boolean = false,
    val played: Boolean = false,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val homePens: Int = 0,
    val awayPens: Int = 0,
    val winnerName: String = "",
    val prizeJuta: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val involvesUser: Boolean get() = homeIsUser || awayIsUser
    val isReady: Boolean get() = homeName.isNotBlank() && homeName != "TBD" && awayName.isNotBlank() && awayName != "TBD"
    val roundLabel: String get() = when {
        competition == "SUPERCUP" -> "Tantangan Asia"
        round == 1 -> "Perempat Final"
        round == 2 -> "Semifinal"
        else -> "Final"
    }

    fun toMatchFixture(): Fixture {
        val userIsHome = homeIsUser
        return Fixture(
            id = id,
            userId = userId,
            matchday = round,
            opponentId = if (userIsHome) awayShort else homeShort,
            opponentName = if (userIsHome) awayName else homeName,
            opponentShort = if (userIsHome) awayShort else homeShort,
            opponentColorHex = if (userIsHome) awayColorHex else homeColorHex,
            opponentStrength = if (userIsHome) awayStrength else homeStrength,
            homeMatch = userIsHome,
            played = played,
            userGoals = if (userIsHome) homeGoals else awayGoals,
            opponentGoals = if (userIsHome) awayGoals else homeGoals
        )
    }
}

data class SeasonAwardsSummary(
    val topScorer: Player?,
    val topAssist: Player?,
    val mvp: Player?,
    val bestYoung: Player?
)

fun computeSeasonAwards(squad: List<Player>): SeasonAwardsSummary {
    val topScorer = squad.maxWithOrNull(compareBy<Player> { it.goals }.thenBy { it.assists }.thenBy { it.rating })
    val topAssist = squad.maxWithOrNull(compareBy<Player> { it.assists }.thenBy { it.goals }.thenBy { it.rating })
    val mvp = squad.maxByOrNull { it.goals * 4 + it.assists * 3 + it.rating }
    val youngPool = squad.filter { it.age <= 22 }.ifEmpty { squad }
    val bestYoung = youngPool.maxByOrNull { it.goals * 3 + it.assists * 2 + it.rating }
    return SeasonAwardsSummary(topScorer, topAssist, mvp, bestYoung)
}

@Keep
@IgnoreExtraProperties
data class LeagueTeam(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val shortName: String = "",
    val colorHex: String = "#38BDF8",
    val strength: Int = 72,
    val playerClub: Boolean = false,
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val gf: Int = 0,
    val ga: Int = 0,
    val points: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val goalDiff: Int get() = gf - ga
}

@Keep
@IgnoreExtraProperties
data class Fixture(
    @DocumentId val id: String = "",
    val userId: String = "",
    val matchday: Int = 1,
    val opponentId: String = "",
    val opponentName: String = "",
    val opponentShort: String = "",
    val opponentColorHex: String = "#38BDF8",
    val opponentStrength: Int = 72,
    val homeMatch: Boolean = true,
    val played: Boolean = false,
    val userGoals: Int = 0,
    val opponentGoals: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MatchEvent(
    val minute: Int,
    val text: String,
    val type: MatchEventType,
    val isUserTeam: Boolean = true
)

enum class MatchEventType {
    KICKOFF, CHANCE, GOAL, SAVE, YELLOW_CARD, INJURY, SUB, TACTIC, HALFTIME, FULLTIME
}

data class MatchSummaryResult(
    val fixtureId: String,
    val userGoals: Int,
    val opponentGoals: Int,
    val goalScorers: Map<String, Int>,
    val assistProviders: Map<String, Int>,
    val yellowCardPlayerIds: Map<String, Int>,
    val newInjuries: Map<String, Int>,
    val staminaCost: Int,
    val prizeJuta: Int,
    val wageBillJuta: Int,
    val playerRatingsBoost: Set<String>
)

data class CareerBundle(
    val career: CareerState?,
    val squad: List<Player>,
    val market: List<MarketPlayer>,
    val youth: List<YouthProspect> = emptyList(),
    val seasons: List<SeasonRecord> = emptyList(),
    val cupMatches: List<CupMatch> = emptyList(),
    val adsConfig: AdsConfig = AdsConfig(),
    val teams: List<LeagueTeam>,
    val fixtures: List<Fixture>
)

const val ADMIN_EMAIL = "cosm45rudy@gmail.com"

fun isVerifiedAdmin(email: String?, isEmailVerified: Boolean): Boolean =
    isEmailVerified && email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true

@Keep
@IgnoreExtraProperties
data class AdsConfig(
    val adsEnabled: Boolean = true,
    val testMode: Boolean = true,
    val rewardedEnabled: Boolean = true,
    val nativeEnabled: Boolean = true,
    val interstitialEnabled: Boolean = false,
    val bannerEnabled: Boolean = true,
    val interstitialEveryNMatches: Int = 3,
    val rewardMultiplier: Int = 2,
    val rewardRecoveryStamina: Int = 15,
    val rewardedAdUnitId: String = "ca-app-pub-3940256099942544/5224354917",
    val nativeAdUnitId: String = "ca-app-pub-3940256099942544/2247696110",
    val interstitialAdUnitId: String = "ca-app-pub-3940256099942544/1033173712",
    val bannerAdUnitId: String = "ca-app-pub-3940256099942544/6300978111",
    val houseAdEnabled: Boolean = true,
    val houseAdTitle: String = "Piala Nusantara Musim Ini!",
    val houseAdSubtitle: String = "Ikuti sistem gugur 8 tim dan raih bonus Rp 10,0 M plus trofi.",
    val houseAdCta: String = "Sponsor Resmi",
    val announcementText: String = "",
    val updatedBy: String = ADMIN_EMAIL,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

val ClubColorOptions = listOf(
    "#22E58B" to "Zamrud",
    "#F6C445" to "Emas",
    "#EF4444" to "Merah",
    "#38BDF8" to "Biru Langit",
    "#8B5CF6" to "Ungu",
    "#F97316" to "Oranye"
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF22E58B)): Color =
    try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        if (clean.length == 6) Color(0xFF000000 or value) else Color(value)
    } catch (_: Exception) {
        fallback
    }

fun formatBudget(budgetJuta: Int): String {
    val abs = kotlin.math.abs(budgetJuta)
    val sign = if (budgetJuta < 0) "-" else ""
    return if (abs >= 1000) {
        val miliar = abs / 1000.0
        val rounded = String.format(java.util.Locale.US, "%.1f", miliar).replace('.', ',')
        "${sign}Rp $rounded M"
    } else {
        "${sign}Rp $abs Jt"
    }
}

fun calculateTeamOverall(squad: List<Player>): Int {
    val starters = squad.filter { it.starter && it.available }
        .ifEmpty { squad.filter { it.starter } }
    val group = if (starters.isNotEmpty()) starters else squad
    if (group.isEmpty()) return 68
    return group.map { it.rating }.average().toInt().coerceIn(40, 99)
}

fun calculateLineRating(squad: List<Player>, pos: PlayerPosition): Int {
    val starters = squad.filter { it.starter && PlayerPosition.fromCode(it.position) == pos }
    if (starters.isEmpty()) return calculateTeamOverall(squad) - 4
    return starters.map {
        val staminaFactor = 0.80 + (it.stamina.coerceIn(20, 100) / 100.0) * 0.20
        val moraleFactor = 0.93 + (it.morale.coerceIn(10, 100) / 100.0) * 0.12
        (it.rating * staminaFactor * moraleFactor).toInt()
    }.average().toInt().coerceIn(40, 99)
}
