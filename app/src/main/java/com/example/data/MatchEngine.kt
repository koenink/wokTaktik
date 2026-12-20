package com.example.data

import kotlin.random.Random

data class MinuteSimulationStep(
    val minute: Int,
    val userScored: Boolean,
    val opponentScored: Boolean,
    val scorer: Player?,
    val assister: Player?,
    val yellowPlayer: Player?,
    val injuredPlayer: Player?,
    val injuryDuration: Int,
    val ballX: Float,
    val ballY: Float,
    val userHasPossession: Boolean,
    val userShotAttempt: Boolean,
    val opponentShotAttempt: Boolean,
    val userShotOnTarget: Boolean,
    val opponentShotOnTarget: Boolean,
    val userCorner: Boolean,
    val opponentCorner: Boolean,
    val userFoul: Boolean,
    val opponentFoul: Boolean,
    val userYellow: Boolean,
    val opponentYellow: Boolean,
    val event: MatchEvent?
)

data class FormationModifier(
    val attackMod: Double,
    val defenseMod: Double,
    val midfieldMod: Double,
    val summary: String
)

fun Formation.tacticalModifier(): FormationModifier = when (this) {
    Formation.F433 -> FormationModifier(1.10, 0.96, 1.00, "+10% Serang · Sayap Lebar")
    Formation.F442 -> FormationModifier(1.04, 1.02, 1.00, "Seimbang · 2 Striker")
    Formation.F352 -> FormationModifier(1.06, 0.98, 1.12, "+12% Penguasaan · Dominasi Tengah")
    Formation.F4231 -> FormationModifier(1.05, 1.06, 1.05, "+6% Bertahan · Double Pivot")
}

object MatchEngine {

    private val userGoalLines = listOf(
        "GOLLL! Sepakan melengkung {SCORER} menghujam pojok atas gawang!",
        "GOLLL! Umpan matang {ASSIST} dituntaskan dengan tenang oleh {SCORER}!",
        "GOLLL! Tandukan tajam {SCORER} tak mampu dijangkau kiper lawan!",
        "GOLLL! Serangan balik kilat berbuah gol spektakuler dari {SCORER}!",
        "GOLLL! {SCORER} memanfaatkan bola muntah di kotak penalti!",
        "GOLLL! Skema {FORM} berhasil! {SCORER} melepaskan tembakan keras!"
    )

    private val opponentGoalLines = listOf(
        "Gol untuk {OPP}! Tembakan keras dari luar kotak penalti menembus gawang.",
        "Gol untuk {OPP}! Mereka memanfaatkan celah di sisi pertahanan.",
        "Gol untuk {OPP}! Bola hasil sepak pojok gagal disapu bersih.",
        "Gol untuk {OPP}! Serangan cepat lawan berhasil diselesaikan."
    )

    private val userChanceLines = listOf(
        "Peluang emas! Tendangan {SCORER} melebar tipis di sisi tiang.",
        "Tembakan jarak jauh {ASSIST} memaksa kiper {OPP} jatuh bangun.",
        "Kombinasi apik lini tengah membuka ruang bagi {SCORER}!",
        "Umpan silang tajam ke kotak penalti, hampir saja menjadi gol!",
        "Sepakan keras {SCORER} membentur mistar gawang!"
    )

    private val saveLines = listOf(
        "Penyelamatan gemilang dari kiper {GK}! Gawang masih aman.",
        "Refleks luar biasa {GK} menepis tendangan keras {OPP}!",
        "{GK} tampil sigap memotong umpan terobosan berbahaya."
    )

    private val cornerUserLines = listOf(
        "Sepak pojok untuk tim kita! Bek-bek naik membantu serangan.",
        "Bola ditepis keluar oleh kiper {OPP}. Sepak pojok!"
    )

    private val cornerOppLines = listOf(
        "Sepak pojok untuk {OPP}. Pertahanan harus tetap fokus!",
        "Sundulan bek kita mengamankan bola keluar, sepak pojok bagi {OPP}."
    )

    private val yellowUserLines = listOf(
        "Kartu kuning untuk {SCORER} setelah pelanggaran taktis di tengah.",
        "{SCORER} diganjar kartu kuning akibat tekel terlambat."
    )

    private val yellowOppLines = listOf(
        "Wasit mengacungkan kartu kuning kepada pemain {OPP} akibat tekel keras.",
        "Pelanggaran keras terhadap {SCORER}, kartu kuning untuk {OPP}!"
    )

    private val injuryLines = listOf(
        "Cedera! {PLAYER} memegangi hamstringnya dan harus ditarik keluar ({GAMES} laga).",
        "Waduh! {PLAYER} mengalami benturan keras dan diperkirakan absen {GAMES} laga."
    )

    fun simulateMinute(
        minute: Int,
        starters: List<Player>,
        fixture: Fixture,
        formation: Formation,
        mentality: Mentality,
        pressing: Pressing,
        alreadyInjuredCount: Int = 0,
        stadiumLevel: Int = 1
    ): MinuteSimulationStep {
        val formMod = formation.tacticalModifier()
        val atkRating = calculateLineRating(starters, PlayerPosition.FWD) * 0.55 +
            calculateLineRating(starters, PlayerPosition.MID) * 0.45
        val defRating = calculateLineRating(starters, PlayerPosition.DEF) * 0.60 +
            calculateLineRating(starters, PlayerPosition.GK) * 0.40

        val stadiumBoost = (stadiumLevel.coerceIn(1, 5) - 1) * 1.0
        val homeBonus = if (fixture.homeMatch) 3.0 + stadiumBoost else -1.5
        val effectiveAtk = (atkRating + homeBonus) * formMod.attackMod * mentality.attackMod * pressing.momentumMod
        val effectiveDef = (defRating + homeBonus * 0.6) * formMod.defenseMod * mentality.defenseMod * pressing.momentumMod

        val oppStrength = fixture.opponentStrength.toDouble()
        val rawPossession = ((effectiveAtk + effectiveDef) * formMod.midfieldMod) /
            (((effectiveAtk + effectiveDef) * formMod.midfieldMod) + oppStrength * 2.0)
        val userHasPossession = Random.nextDouble() < (0.28 + rawPossession * 0.44).coerceIn(0.25, 0.78)

        val ballX = Random.nextFloat() * 0.68f + 0.16f
        val ballY = if (userHasPossession) {
            Random.nextFloat() * 0.42f + 0.12f
        } else {
            Random.nextFloat() * 0.42f + 0.46f
        }

        val userGoalProb = (0.017 + ((effectiveAtk - oppStrength) * 0.0012)).coerceIn(0.006, 0.052)
        val oppGoalProb = (0.014 + ((oppStrength - effectiveDef) * 0.0010)).coerceIn(0.005, 0.044)

        val attackingPool = starters.filter {
            val pos = PlayerPosition.fromCode(it.position)
            pos == PlayerPosition.FWD || pos == PlayerPosition.MID
        }.ifEmpty { starters }
        val outfieldPool = starters.filter { PlayerPosition.fromCode(it.position) != PlayerPosition.GK }
            .ifEmpty { starters }
        val gk = starters.firstOrNull { PlayerPosition.fromCode(it.position) == PlayerPosition.GK }
            ?: starters.firstOrNull()

        val scorer = attackingPool.randomOrNull()
        val assister = starters.filter {
            it.id != scorer?.id && PlayerPosition.fromCode(it.position) != PlayerPosition.GK
        }.randomOrNull() ?: scorer

        if (minute == 1) {
            return blankStep(
                minute = 1,
                ballX = 0.50f,
                ballY = 0.50f,
                userHasPossession = true,
                event = MatchEvent(
                    1,
                    "Kick-off! Pertandingan melawan ${fixture.opponentName} dimulai dengan formasi ${formation.code} (${mentality.label}).",
                    MatchEventType.KICKOFF,
                    true
                )
            )
        }

        if (minute == 45) {
            return blankStep(
                minute = 45,
                ballX = 0.50f,
                ballY = 0.50f,
                userHasPossession = userHasPossession,
                event = MatchEvent(45, "Turun minum! Evaluasi taktik dan stamina pemain sebelum babak kedua.", MatchEventType.HALFTIME, true)
            )
        }

        if (minute == 90) {
            return blankStep(
                minute = 90,
                ballX = 0.50f,
                ballY = 0.50f,
                userHasPossession = userHasPossession,
                event = MatchEvent(90, "Peluit panjang berbunyi! Pertandingan berakhir.", MatchEventType.FULLTIME, true)
            )
        }

        val tiredPlayer = outfieldPool.minByOrNull { it.stamina }
        val injuryChance = if (alreadyInjuredCount >= 1) 0.0 else {
            val base = when (pressing) {
                Pressing.HIGH -> 0.0065
                Pressing.MEDIUM -> 0.0040
                Pressing.LOW -> 0.0025
            }
            if ((tiredPlayer?.stamina ?: 100) < 55) base * 2.0 else base
        }

        val roll = Random.nextDouble()
        return when {
            minute in 12..85 && roll < injuryChance && tiredPlayer != null -> {
                val duration = Random.nextInt(1, 4) // 1..3 matches
                val text = injuryLines.random()
                    .replace("{PLAYER}", tiredPlayer.name)
                    .replace("{GAMES}", duration.toString())
                blankStep(
                    minute = minute,
                    ballX = ballX,
                    ballY = ballY,
                    userHasPossession = userHasPossession,
                    injuredPlayer = tiredPlayer,
                    injuryDuration = duration,
                    event = MatchEvent(minute, text, MatchEventType.INJURY, true)
                )
            }
            userHasPossession && roll < userGoalProb -> {
                val template = if (assister != null && assister.id != scorer?.id) {
                    userGoalLines.random()
                } else {
                    userGoalLines.first()
                }
                val text = template
                    .replace("{SCORER}", scorer?.name ?: "Penyerang")
                    .replace("{ASSIST}", assister?.name ?: "Gelandang")
                    .replace("{FORM}", formation.code)
                MinuteSimulationStep(
                    minute = minute,
                    userScored = true,
                    opponentScored = false,
                    scorer = scorer,
                    assister = if (assister?.id != scorer?.id) assister else null,
                    yellowPlayer = null,
                    injuredPlayer = null,
                    injuryDuration = 0,
                    ballX = 0.50f,
                    ballY = 0.08f,
                    userHasPossession = true,
                    userShotAttempt = true,
                    opponentShotAttempt = false,
                    userShotOnTarget = true,
                    opponentShotOnTarget = false,
                    userCorner = false,
                    opponentCorner = false,
                    userFoul = false,
                    opponentFoul = false,
                    userYellow = false,
                    opponentYellow = false,
                    event = MatchEvent(minute, text, MatchEventType.GOAL, true)
                )
            }
            !userHasPossession && roll < oppGoalProb -> {
                val text = opponentGoalLines.random().replace("{OPP}", fixture.opponentShort)
                MinuteSimulationStep(
                    minute = minute,
                    userScored = false,
                    opponentScored = true,
                    scorer = null,
                    assister = null,
                    yellowPlayer = null,
                    injuredPlayer = null,
                    injuryDuration = 0,
                    ballX = 0.50f,
                    ballY = 0.92f,
                    userHasPossession = false,
                    userShotAttempt = false,
                    opponentShotAttempt = true,
                    userShotOnTarget = false,
                    opponentShotOnTarget = true,
                    userCorner = false,
                    opponentCorner = false,
                    userFoul = false,
                    opponentFoul = false,
                    userYellow = false,
                    opponentYellow = false,
                    event = MatchEvent(minute, text, MatchEventType.GOAL, false)
                )
            }
            userHasPossession && roll < userGoalProb + 0.070 -> {
                val onTarget = Random.nextDouble() < 0.55
                val text = userChanceLines.random()
                    .replace("{SCORER}", scorer?.name ?: "Penyerang")
                    .replace("{ASSIST}", assister?.name ?: "Gelandang")
                    .replace("{OPP}", fixture.opponentShort)
                MinuteSimulationStep(
                    minute = minute,
                    userScored = false,
                    opponentScored = false,
                    scorer = null,
                    assister = null,
                    yellowPlayer = null,
                    injuredPlayer = null,
                    injuryDuration = 0,
                    ballX = ballX,
                    ballY = 0.16f,
                    userHasPossession = true,
                    userShotAttempt = true,
                    opponentShotAttempt = false,
                    userShotOnTarget = onTarget,
                    opponentShotOnTarget = false,
                    userCorner = false,
                    opponentCorner = false,
                    userFoul = false,
                    opponentFoul = false,
                    userYellow = false,
                    opponentYellow = false,
                    event = MatchEvent(minute, text, MatchEventType.CHANCE, true)
                )
            }
            !userHasPossession && roll < oppGoalProb + 0.058 -> {
                val text = saveLines.random()
                    .replace("{GK}", gk?.name ?: "Kiper")
                    .replace("{OPP}", fixture.opponentShort)
                MinuteSimulationStep(
                    minute = minute,
                    userScored = false,
                    opponentScored = false,
                    scorer = null,
                    assister = null,
                    yellowPlayer = null,
                    injuredPlayer = null,
                    injuryDuration = 0,
                    ballX = 0.50f,
                    ballY = 0.85f,
                    userHasPossession = false,
                    userShotAttempt = false,
                    opponentShotAttempt = true,
                    userShotOnTarget = false,
                    opponentShotOnTarget = true,
                    userCorner = false,
                    opponentCorner = false,
                    userFoul = false,
                    opponentFoul = false,
                    userYellow = false,
                    opponentYellow = false,
                    event = MatchEvent(minute, text, MatchEventType.SAVE, true)
                )
            }
            userHasPossession && roll > 0.945 && roll <= 0.972 -> {
                blankStep(
                    minute = minute,
                    ballX = if (Random.nextBoolean()) 0.10f else 0.90f,
                    ballY = 0.08f,
                    userHasPossession = true,
                    userCorner = true,
                    event = MatchEvent(minute, cornerUserLines.random().replace("{OPP}", fixture.opponentShort), MatchEventType.CHANCE, true)
                )
            }
            !userHasPossession && roll > 0.945 && roll <= 0.972 -> {
                blankStep(
                    minute = minute,
                    ballX = if (Random.nextBoolean()) 0.10f else 0.90f,
                    ballY = 0.92f,
                    userHasPossession = false,
                    opponentCorner = true,
                    event = MatchEvent(minute, cornerOppLines.random().replace("{OPP}", fixture.opponentShort), MatchEventType.CHANCE, false)
                )
            }
            roll > 0.976 -> {
                val isUserCard = Random.nextBoolean()
                val booked = if (isUserCard) outfieldPool.randomOrNull() else null
                val text = if (isUserCard) {
                    yellowUserLines.random().replace("{SCORER}", booked?.name ?: "Pemain")
                } else {
                    yellowOppLines.random()
                        .replace("{SCORER}", scorer?.name ?: "Pemain")
                        .replace("{OPP}", fixture.opponentShort)
                }
                blankStep(
                    minute = minute,
                    ballX = ballX,
                    ballY = ballY,
                    userHasPossession = userHasPossession,
                    yellowPlayer = booked,
                    userFoul = isUserCard,
                    opponentFoul = !isUserCard,
                    userYellow = isUserCard,
                    opponentYellow = !isUserCard,
                    event = MatchEvent(minute, text, MatchEventType.YELLOW_CARD, isUserCard)
                )
            }
            else -> blankStep(
                minute = minute,
                ballX = ballX,
                ballY = ballY,
                userHasPossession = userHasPossession,
                userFoul = !userHasPossession && roll > 0.89 && roll <= 0.91,
                opponentFoul = userHasPossession && roll > 0.89 && roll <= 0.91,
                event = null
            )
        }
    }

    private fun blankStep(
        minute: Int,
        ballX: Float,
        ballY: Float,
        userHasPossession: Boolean,
        yellowPlayer: Player? = null,
        injuredPlayer: Player? = null,
        injuryDuration: Int = 0,
        userCorner: Boolean = false,
        opponentCorner: Boolean = false,
        userFoul: Boolean = false,
        opponentFoul: Boolean = false,
        userYellow: Boolean = false,
        opponentYellow: Boolean = false,
        event: MatchEvent? = null
    ) = MinuteSimulationStep(
        minute = minute,
        userScored = false,
        opponentScored = false,
        scorer = null,
        assister = null,
        yellowPlayer = yellowPlayer,
        injuredPlayer = injuredPlayer,
        injuryDuration = injuryDuration,
        ballX = ballX,
        ballY = ballY,
        userHasPossession = userHasPossession,
        userShotAttempt = false,
        opponentShotAttempt = false,
        userShotOnTarget = false,
        opponentShotOnTarget = false,
        userCorner = userCorner,
        opponentCorner = opponentCorner,
        userFoul = userFoul,
        opponentFoul = opponentFoul,
        userYellow = userYellow,
        opponentYellow = opponentYellow,
        event = event
    )

    fun simulatePenaltyShootout(userAdvantage: Double = 0.0): Pair<Int, Int> {
        var home = 0
        var away = 0
        val homeProb = (0.76 + userAdvantage).coerceIn(0.60, 0.88)
        val awayProb = 0.74
        for (i in 0 until 5) {
            if (Random.nextDouble() < homeProb) home++
            if (Random.nextDouble() < awayProb) away++
        }
        var suddenDeath = 0
        while (home == away && suddenDeath < 8) {
            val h = Random.nextDouble() < homeProb
            val a = Random.nextDouble() < awayProb
            if (h) home++
            if (a) away++
            suddenDeath++
        }
        if (home == away) {
            if (Random.nextBoolean()) home++ else away++
        }
        return home to away
    }
}
