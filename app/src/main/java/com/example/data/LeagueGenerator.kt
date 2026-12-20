package com.example.data

import kotlin.random.Random

object LeagueGenerator {

    private data class RivalSeed(
        val id: String,
        val name: String,
        val shortName: String,
        val colorHex: String,
        val strength: Int
    )

    private val rivalSeeds = listOf(
        RivalSeed("team_persibaya", "Persibaya Putra", "PBY", "#38BDF8", 76),
        RivalSeed("team_singa", "Singa Timur FC", "SGT", "#F59E0B", 74),
        RivalSeed("team_macan", "Macan Ibu Kota", "MIK", "#EF4444", 77),
        RivalSeed("team_bali", "Dewata United", "DWT", "#A855F7", 73),
        RivalSeed("team_makassar", "Pasukan Phinisi", "PHN", "#DC2626", 72),
        RivalSeed("team_bandung", "Maung Priangan", "MGP", "#3B82F6", 75),
        RivalSeed("team_borneo", "Borneo Mahakam", "BMH", "#F97316", 71),
        RivalSeed("team_mataram", "Ksatria Mataram", "KSM", "#14B8A6", 69),
        RivalSeed("team_sriwijaya", "Elang Sriwijaya", "ESR", "#EAB308", 70)
    )

    private val firstNames = listOf(
        "Rizky", "Dimas", "Fajar", "Arif", "Bagas", "Ilham", "Reza", "Surya",
        "Evan", "Nando", "Taufik", "Bima", "Daffa", "Galih", "Andika", "Hendra",
        "Rafael", "Lucas", "Mateo", "Bruno", "Kaito", "Kenji", "Marco", "Luka",
        "Tomas", "Andre", "Dario", "Yusuf", "Iqbal", "Rama", "Aldo", "Vito"
    )

    private val lastNames = listOf(
        "Pratama", "Saputra", "Wijaya", "Hidayat", "Nugroho", "Santoso", "Kusuma", "Maulana",
        "Setiawan", "Ramadhan", "Firmansyah", "Purnomo", "Permana", "Siregar", "Hakim", "Gunawan",
        "Silva", "Santos", "Costa", "Moreira", "Tanaka", "Sato", "Reyes", "Kovacic",
        "Mendes", "Almeida", "Vargas", "Fauzi", "Rahman", "Putra", "Utama", "Sakti"
    )

    private val originClubs = listOf(
        "FC Osaka", "Kuala Lumpur City", "Buriram Star", "Porto B",
        "Cebu United", "Suwon Blue", "Melbourne Youth", "Al-Ahli SC",
        "Bangkok United", "Lisbon Academy", "Busan Park", "Manila FC"
    )

    fun buildLeagueTeams(
        userId: String,
        clubName: String,
        clubShort: String,
        clubColorHex: String,
        playerStrength: Int
    ): List<Pair<String, LeagueTeam>> {
        val userTeam = "team_user" to LeagueTeam(
            id = "team_user",
            userId = userId,
            name = clubName,
            shortName = clubShort,
            colorHex = clubColorHex,
            strength = playerStrength,
            playerClub = true
        )
        val rivals = rivalSeeds.map { seed ->
            seed.id to LeagueTeam(
                id = seed.id,
                userId = userId,
                name = seed.name,
                shortName = seed.shortName,
                colorHex = seed.colorHex,
                strength = seed.strength,
                playerClub = false
            )
        }
        return listOf(userTeam) + rivals
    }

    fun buildSeasonFixtures(userId: String): List<Pair<String, Fixture>> {
        val shuffledFirstHalf = rivalSeeds.shuffled()
        val fixtures = mutableListOf<Pair<String, Fixture>>()
        shuffledFirstHalf.forEachIndexed { idx, rival ->
            val md = idx + 1
            val isHome = md % 2 == 1
            fixtures.add(
                "fix_${md.toString().padStart(2, '0')}" to Fixture(
                    id = "fix_${md.toString().padStart(2, '0')}",
                    userId = userId,
                    matchday = md,
                    opponentId = rival.id,
                    opponentName = rival.name,
                    opponentShort = rival.shortName,
                    opponentColorHex = rival.colorHex,
                    opponentStrength = rival.strength,
                    homeMatch = isHome,
                    played = false,
                    userGoals = 0,
                    opponentGoals = 0
                )
            )
        }
        shuffledFirstHalf.forEachIndexed { idx, rival ->
            val md = idx + 10
            val isHome = md % 2 == 0
            fixtures.add(
                "fix_${md.toString().padStart(2, '0')}" to Fixture(
                    id = "fix_${md.toString().padStart(2, '0')}",
                    userId = userId,
                    matchday = md,
                    opponentId = rival.id,
                    opponentName = rival.name,
                    opponentShort = rival.colorHex.let { rival.shortName },
                    opponentColorHex = rival.colorHex,
                    opponentStrength = rival.strength,
                    homeMatch = isHome,
                    played = false,
                    userGoals = 0,
                    opponentGoals = 0
                )
            )
        }
        return fixtures
    }

    fun buildStarterSquad(userId: String, formation: Formation): List<Pair<String, Player>> {
        val starters = listOf(
            PlayerSeed("p_01", "Nando Argawinata", PlayerPosition.GK, 73, 30, 76, 25, true, 0),
            PlayerSeed("p_02", "Arif Setiawan", PlayerPosition.DEF, 72, 54, 75, 24, true, 1),
            PlayerSeed("p_03", "Rizky Wijaya", PlayerPosition.DEF, 75, 45, 79, 25, true, 2),
            PlayerSeed("p_04", "Lucas Silva", PlayerPosition.DEF, 74, 48, 77, 27, true, 3),
            PlayerSeed("p_05", "Bagas Kusuma", PlayerPosition.DEF, 71, 58, 72, 22, true, 4),
            PlayerSeed("p_06", "Evan Hidayat", PlayerPosition.MID, 76, 73, 70, 26, true, 5),
            PlayerSeed("p_07", "Ilham Pratama", PlayerPosition.MID, 73, 66, 74, 24, true, 6),
            PlayerSeed("p_08", "Mateo Costa", PlayerPosition.MID, 75, 77, 62, 23, true, 7),
            PlayerSeed("p_09", "Fajar Saputra", PlayerPosition.FWD, 74, 78, 46, 21, true, 8),
            PlayerSeed("p_10", "Dimas Ramadhan", PlayerPosition.FWD, 77, 81, 44, 25, true, 9),
            PlayerSeed("p_11", "Surya Maulana", PlayerPosition.FWD, 72, 75, 49, 22, true, 10),
            // Bench
            PlayerSeed("p_12", "Reza Purnomo", PlayerPosition.GK, 68, 28, 70, 21, false, -1),
            PlayerSeed("p_13", "Taufik Nugroho", PlayerPosition.DEF, 69, 44, 72, 23, false, -1),
            PlayerSeed("p_14", "Daffa Siregar", PlayerPosition.MID, 70, 68, 66, 20, false, -1),
            PlayerSeed("p_15", "Kaito Tanaka", PlayerPosition.MID, 71, 72, 65, 22, false, -1),
            PlayerSeed("p_16", "Bima Santoso", PlayerPosition.FWD, 69, 73, 42, 19, false, -1)
        )

        val assigned = assignSlotsForFormation(starters, formation)
        return assigned.map { (seed, slotIdx) ->
            val value = calculatePlayerValue(seed.rating, seed.age)
            seed.id to Player(
                id = seed.id,
                userId = userId,
                name = seed.name,
                position = seed.position.code,
                rating = seed.rating,
                attack = seed.attack,
                defense = seed.defense,
                stamina = Random.nextInt(88, 100),
                age = seed.age,
                valueJuta = value,
                goals = 0,
                assists = 0,
                starter = slotIdx >= 0,
                slotIndex = slotIdx,
                wageJuta = calculatePlayerWage(seed.rating),
                contractSeasons = Random.nextInt(2, 4),
                injuryMatches = 0,
                yellowAccumulation = 0,
                suspendedMatches = 0,
                morale = Random.nextInt(76, 88)
            )
        }
    }

    private fun assignSlotsForFormation(
        seeds: List<PlayerSeed>,
        formation: Formation
    ): List<Pair<PlayerSeed, Int>> {
        val remaining = seeds.toMutableList()
        val result = mutableListOf<Pair<PlayerSeed, Int>>()
        formation.slots.forEach { slot ->
            val match = remaining
                .filter { it.position == slot.preferredPosition }
                .maxByOrNull { it.rating }
                ?: remaining.maxByOrNull { it.rating }
            if (match != null) {
                remaining.remove(match)
                result.add(match to slot.index)
            }
        }
        remaining.forEach { result.add(it to -1) }
        return result
    }

    fun generateTransferMarket(userId: String, season: Int, count: Int = 8): List<Pair<String, MarketPlayer>> {
        val positions = listOf(
            PlayerPosition.GK,
            PlayerPosition.DEF, PlayerPosition.DEF,
            PlayerPosition.MID, PlayerPosition.MID, PlayerPosition.MID,
            PlayerPosition.FWD, PlayerPosition.FWD
        )
        val usedNames = mutableSetOf<String>()
        return (0 until count).map { idx ->
            val pos = positions[idx % positions.size]
            var name = "${firstNames.random()} ${lastNames.random()}"
            while (!usedNames.add(name)) {
                name = "${firstNames.random()} ${lastNames.random()}"
            }
            val ratingBoost = (season - 1).coerceAtMost(5)
            val rating = Random.nextInt(70 + ratingBoost, (84 + ratingBoost).coerceAtMost(92))
            val age = Random.nextInt(19, 31)
            val (attack, defense) = when (pos) {
                PlayerPosition.GK -> Random.nextInt(25, 38) to (rating + Random.nextInt(0, 5)).coerceIn(40, 99)
                PlayerPosition.DEF -> Random.nextInt(42, 60) to (rating + Random.nextInt(0, 5)).coerceIn(40, 99)
                PlayerPosition.MID -> (rating + Random.nextInt(-3, 5)).coerceIn(40, 99) to (rating + Random.nextInt(-6, 3)).coerceIn(40, 99)
                PlayerPosition.FWD -> (rating + Random.nextInt(1, 6)).coerceIn(40, 99) to Random.nextInt(38, 56)
            }
            val id = "mkt_${System.currentTimeMillis()}_${idx}_${Random.nextInt(100, 999)}"
            val price = (calculatePlayerValue(rating, age) * Random.nextDouble(0.95, 1.18)).toInt()
            id to MarketPlayer(
                id = id,
                userId = userId,
                name = name,
                position = pos.code,
                rating = rating,
                attack = attack,
                defense = defense,
                age = age,
                priceJuta = price.coerceIn(1500, 45000),
                originClub = originClubs.random(),
                wageJuta = calculatePlayerWage(rating)
            )
        }
    }

    fun generateYouthProspects(
        userId: String,
        academyLevel: Int,
        count: Int = 4
    ): List<Pair<String, YouthProspect>> {
        val lvl = academyLevel.coerceIn(1, 5)
        val (minOvr, maxOvr, minPot, maxPot) = when (lvl) {
            1 -> listOf(58, 66, 74, 82)
            2 -> listOf(62, 70, 77, 86)
            3 -> listOf(66, 74, 80, 89)
            4 -> listOf(70, 77, 83, 92)
            else -> listOf(73, 80, 86, 95)
        }
        val positions = listOf(PlayerPosition.GK, PlayerPosition.DEF, PlayerPosition.MID, PlayerPosition.FWD)
        val usedNames = mutableSetOf<String>()
        return (0 until count).map { idx ->
            val pos = positions[idx % positions.size]
            var name = "${firstNames.random()} ${lastNames.random()}"
            while (!usedNames.add(name)) {
                name = "${firstNames.random()} ${lastNames.random()}"
            }
            val rating = Random.nextInt(minOvr, maxOvr + 1)
            val potential = Random.nextInt(maxOf(minPot, rating + 8), maxPot + 1).coerceIn(60, 99)
            val age = Random.nextInt(16, 20)
            val (attack, defense) = when (pos) {
                PlayerPosition.GK -> Random.nextInt(24, 34) to (rating + Random.nextInt(0, 4)).coerceIn(40, 99)
                PlayerPosition.DEF -> Random.nextInt(38, 54) to (rating + Random.nextInt(1, 5)).coerceIn(40, 99)
                PlayerPosition.MID -> (rating + Random.nextInt(-2, 5)).coerceIn(40, 99) to (rating + Random.nextInt(-5, 3)).coerceIn(40, 99)
                PlayerPosition.FWD -> (rating + Random.nextInt(1, 6)).coerceIn(40, 99) to Random.nextInt(34, 50)
            }
            val cost = (250 + (rating - 56).coerceAtLeast(0) * 65 + (potential - 75).coerceAtLeast(0) * 35)
                .coerceIn(250, 3500)
            val id = "yth_${System.currentTimeMillis()}_${idx}_${Random.nextInt(100, 999)}"
            id to YouthProspect(
                id = id,
                userId = userId,
                name = name,
                position = pos.code,
                rating = rating,
                potential = potential,
                attack = attack,
                defense = defense,
                age = age,
                promoteCostJuta = cost
            )
        }
    }

    fun calculatePlayerWage(rating: Int): Int {
        return when {
            rating >= 85 -> 240 + (rating - 85) * 20
            rating >= 80 -> 150 + (rating - 80) * 16
            rating >= 75 -> 95 + (rating - 75) * 10
            rating >= 70 -> 60 + (rating - 70) * 7
            else -> 40
        }.coerceIn(30, 500)
    }

    fun calculatePlayerValue(rating: Int, age: Int): Int {
        val base = when {
            rating >= 85 -> 16000
            rating >= 80 -> 9500
            rating >= 76 -> 6000
            rating >= 72 -> 3800
            else -> 2200
        }
        val ageBonus = when {
            age <= 22 -> 1.25
            age <= 26 -> 1.10
            age <= 29 -> 0.95
            else -> 0.72
        }
        val extra = (rating - 70).coerceAtLeast(0) * 350
        return ((base + extra) * ageBonus).toInt().coerceIn(800, 45000)
    }

    fun simulateAiRound(
        teams: List<LeagueTeam>,
        userOpponentId: String
    ): Pair<List<LeagueTeam>, List<String>> {
        val aiTeams = teams.filter { !it.playerClub && it.id != userOpponentId }.shuffled()
        val updatedMap = teams.associateBy { it.id }.toMutableMap()
        val scoreLines = mutableListOf<String>()

        var i = 0
        while (i + 1 < aiTeams.size) {
            val home = aiTeams[i]
            val away = aiTeams[i + 1]
            val diff = (home.strength + 2 - away.strength) / 8.0
            val homeGoals = (Random.nextDouble(0.6, 2.8) + diff.coerceIn(-0.8, 1.2)).toInt().coerceIn(0, 5)
            val awayGoals = (Random.nextDouble(0.5, 2.4) - diff.coerceIn(-0.8, 1.2)).toInt().coerceIn(0, 5)
            updatedMap[home.id] = applyResultToTeam(home, homeGoals, awayGoals)
            updatedMap[away.id] = applyResultToTeam(away, awayGoals, homeGoals)
            scoreLines.add("${home.shortName} $homeGoals-$awayGoals ${away.shortName}")
            i += 2
        }
        return teams.map { updatedMap[it.id] ?: it } to scoreLines
    }

    fun applyResultToTeam(team: LeagueTeam, gf: Int, ga: Int): LeagueTeam {
        val won = if (gf > ga) 1 else 0
        val drawn = if (gf == ga) 1 else 0
        val lost = if (gf < ga) 1 else 0
        val pts = if (gf > ga) 3 else if (gf == ga) 1 else 0
        return team.copy(
            played = team.played + 1,
            won = team.won + won,
            drawn = team.drawn + drawn,
            lost = team.lost + lost,
            gf = team.gf + gf,
            ga = team.ga + ga,
            points = team.points + pts
        )
    }

    fun sortedStandings(teams: List<LeagueTeam>): List<LeagueTeam> =
        teams.sortedWith(
            compareByDescending<LeagueTeam> { it.points }
                .thenByDescending { it.goalDiff }
                .thenByDescending { it.gf }
                .thenBy { it.name }
        )

    private val superCupRivals = listOf(
        RivalSeed("sc_osaka", "FC Osaka", "OSK", "#EC4899", 80),
        RivalSeed("sc_buriram", "Buriram Star", "BRS", "#0EA5E9", 79),
        RivalSeed("sc_suwon", "Suwon Blue", "SWB", "#2563EB", 82),
        RivalSeed("sc_melbourne", "Melbourne Victory", "MLV", "#10B981", 81),
        RivalSeed("sc_alahli", "Al-Ahli SC", "AAH", "#F59E0B", 84)
    )

    fun buildCupBracket(
        userId: String,
        season: Int,
        clubName: String,
        clubShort: String,
        clubColorHex: String,
        userStrength: Int,
        teams: List<LeagueTeam>
    ): List<Pair<String, CupMatch>> {
        val rivals = teams.filter { !it.playerClub }.ifEmpty {
            rivalSeeds.map { seed ->
                LeagueTeam(
                    id = seed.id,
                    userId = userId,
                    name = seed.name,
                    shortName = seed.shortName,
                    colorHex = seed.colorHex,
                    strength = seed.strength,
                    playerClub = false
                )
            }
        }.shuffled().take(7)

        val entries = mutableListOf<RivalSeed>()
        entries.add(RivalSeed("user", clubName, clubShort, clubColorHex, userStrength.coerceIn(40, 99)))
        rivals.forEach { t ->
            entries.add(RivalSeed(t.id, t.name, t.shortName, t.colorHex, t.strength.coerceIn(40, 99)))
        }
        val fallbackIdx = mutableListOf(0)
        while (entries.size < 8) {
            val s = rivalSeeds[fallbackIdx[0] % rivalSeeds.size]
            fallbackIdx[0]++
            entries.add(s)
        }
        val shuffled = entries.shuffled()
        val list = mutableListOf<Pair<String, CupMatch>>()

        // 4 Quarter-Finals (round 1)
        for (slot in 0 until 4) {
            val h = shuffled[slot * 2]
            val a = shuffled[slot * 2 + 1]
            val id = "cup_qf_$slot"
            list.add(
                id to CupMatch(
                    id = id,
                    userId = userId,
                    season = season.coerceIn(1, 999),
                    competition = "CUP",
                    round = 1,
                    slot = slot,
                    homeName = h.name.take(40),
                    homeShort = h.shortName.take(4),
                    homeColorHex = h.colorHex,
                    homeStrength = h.strength.coerceIn(40, 99),
                    homeIsUser = h.id == "user",
                    awayName = a.name.take(40),
                    awayShort = a.shortName.take(4),
                    awayColorHex = a.colorHex,
                    awayStrength = a.strength.coerceIn(40, 99),
                    awayIsUser = a.id == "user",
                    prizeJuta = 2500
                )
            )
        }

        // 2 Semifinals (round 2)
        for (slot in 0 until 2) {
            val id = "cup_sf_$slot"
            list.add(
                id to CupMatch(
                    id = id,
                    userId = userId,
                    season = season.coerceIn(1, 999),
                    competition = "CUP",
                    round = 2,
                    slot = slot,
                    homeName = "TBD",
                    homeShort = "TBD",
                    homeColorHex = "#64748B",
                    homeStrength = 70,
                    homeIsUser = false,
                    awayName = "TBD",
                    awayShort = "TBD",
                    awayColorHex = "#64748B",
                    awayStrength = 70,
                    awayIsUser = false,
                    prizeJuta = 4500
                )
            )
        }

        // 1 Final (round 3)
        list.add(
            "cup_final" to CupMatch(
                id = "cup_final",
                userId = userId,
                season = season.coerceIn(1, 999),
                competition = "CUP",
                round = 3,
                slot = 0,
                homeName = "TBD",
                homeShort = "TBD",
                homeColorHex = "#64748B",
                homeStrength = 72,
                homeIsUser = false,
                awayName = "TBD",
                awayShort = "TBD",
                awayColorHex = "#64748B",
                awayStrength = 72,
                awayIsUser = false,
                prizeJuta = 10000
            )
        )

        // 1 Super Cup / Tantangan Asia showcase match
        val asianBoss = superCupRivals[(season - 1).coerceAtLeast(0) % superCupRivals.size]
        val bossStrength = (asianBoss.strength + ((season - 1).coerceAtLeast(0) / 2)).coerceIn(76, 92)
        list.add(
            "supercup_1" to CupMatch(
                id = "supercup_1",
                userId = userId,
                season = season.coerceIn(1, 999),
                competition = "SUPERCUP",
                round = 3,
                slot = 0,
                homeName = clubName.take(40),
                homeShort = clubShort.take(4),
                homeColorHex = clubColorHex,
                homeStrength = userStrength.coerceIn(40, 99),
                homeIsUser = true,
                awayName = asianBoss.name.take(40),
                awayShort = asianBoss.shortName.take(4),
                awayColorHex = asianBoss.colorHex,
                awayStrength = bossStrength,
                awayIsUser = false,
                prizeJuta = 6000
            )
        )

        return list
    }

    fun simulateAiCupMatch(match: CupMatch): CupMatch {
        val diff = (match.homeStrength + 1 - match.awayStrength) / 8.0
        val hg = (Random.nextDouble(0.5, 2.7) + diff.coerceIn(-0.9, 1.2)).toInt().coerceIn(0, 5)
        val ag = (Random.nextDouble(0.5, 2.5) - diff.coerceIn(-0.9, 1.2)).toInt().coerceIn(0, 5)
        val (hp, ap) = if (hg == ag) MatchEngine.simulatePenaltyShootout() else (0 to 0)
        val homeWins = if (hg != ag) hg > ag else hp > ap
        return match.copy(
            played = true,
            homeGoals = hg,
            awayGoals = ag,
            homePens = hp,
            awayPens = ap,
            winnerName = if (homeWins) match.homeName else match.awayName
        )
    }

    private data class PlayerSeed(
        val id: String,
        val name: String,
        val position: PlayerPosition,
        val rating: Int,
        val attack: Int,
        val defense: Int,
        val age: Int,
        val starter: Boolean,
        val slotIndex: Int
    )
}
