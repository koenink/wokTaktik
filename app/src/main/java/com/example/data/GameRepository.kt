package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

data class MatchCommitOutcome(
    val wonTitle: Boolean,
    val newSuspensions: List<String>,
    val newInjuries: List<String>
)

data class CupCommitOutcome(
    val userWon: Boolean,
    val wonCupTrophy: Boolean,
    val winnerName: String,
    val newInjuries: List<String>
)

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    fun observeCareerBundle(userId: String): Flow<CareerBundle> = flow {
        require(userId.isNotBlank()) { "User ID kosong" }
        val root = userRoot(userId)

        val careerFlow = root.collection("career").document("main")
            .snapshots()
            .map { doc ->
                if (doc.exists()) {
                    doc.toObject(CareerState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.GET, "users/$userId/career/main")
                throw error
            }

        val squadFlow = root.collection("squad")
            .snapshots()
            .map { snap ->
                snap.toObjects(Player::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<Player> { it.starter }
                            .thenBy { posOrder(it.position) }
                            .thenByDescending { it.rating }
                    )
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.LIST, "users/$userId/squad")
                throw error
            }

        val marketFlow = root.collection("market")
            .snapshots()
            .map { snap ->
                snap.toObjects(MarketPlayer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.rating }
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.LIST, "users/$userId/market")
                throw error
            }

        val teamsFlow = root.collection("teams")
            .snapshots()
            .map { snap ->
                LeagueGenerator.sortedStandings(
                    snap.toObjects(LeagueTeam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                )
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.LIST, "users/$userId/teams")
                throw error
            }

        val fixturesFlow = root.collection("fixtures")
            .snapshots()
            .map { snap ->
                snap.toObjects(Fixture::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.matchday }
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.LIST, "users/$userId/fixtures")
                throw error
            }

        val youthFlow = root.collection("youth")
            .snapshots()
            .map { snap ->
                snap.toObjects(YouthProspect::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.potential }
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.LIST, "users/$userId/youth")
                throw error
            }

        val seasonsFlow = root.collection("seasons")
            .snapshots()
            .map { snap ->
                snap.toObjects(SeasonRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.season }
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.LIST, "users/$userId/seasons")
                throw error
            }

        val cupFlow = root.collection("cup")
            .snapshots()
            .map { snap ->
                snap.toObjects(CupMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<CupMatch> { it.competition }.thenBy { it.round }.thenBy { it.slot })
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.LIST, "users/$userId/cup")
                throw error
            }

        val adsConfigFlow = db.collection("appConfig").document("ads")
            .snapshots()
            .map { doc ->
                if (doc.exists()) {
                    doc.toObject(AdsConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AdsConfig()
                } else {
                    AdsConfig()
                }
            }
            .catch { error ->
                logIfStillSignedIn(error, userId, OperationType.GET, "appConfig/ads")
                emit(AdsConfig())
            }

        val baseCombine = combine(careerFlow, squadFlow, marketFlow, teamsFlow, fixturesFlow) {
            career, squad, market, teams, fixtures ->
            CareerBundle(
                career = career,
                squad = squad,
                market = market,
                teams = teams,
                fixtures = fixtures
            )
        }
        val extrasCombine = combine(youthFlow, seasonsFlow, cupFlow, adsConfigFlow) { youth, seasons, cupMatches, adsConfig ->
            QuadExtras(youth, seasons, cupMatches, adsConfig)
        }
        emitAll(
            combine(baseCombine, extrasCombine) { bundle, extras ->
                bundle.copy(
                    youth = extras.youth,
                    seasons = extras.seasons,
                    cupMatches = extras.cupMatches,
                    adsConfig = extras.adsConfig
                )
            }
        )
    }

    private data class QuadExtras(
        val youth: List<YouthProspect>,
        val seasons: List<SeasonRecord>,
        val cupMatches: List<CupMatch>,
        val adsConfig: AdsConfig
    )

    private fun logIfStillSignedIn(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun createCareer(
        clubName: String,
        clubShort: String,
        clubColorHex: String,
        managerName: String,
        formation: Formation
    ): Result<Unit> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            val cleanName = clubName.trim().take(32).ifBlank { "Garuda United" }
            val cleanShort = clubShort.trim().uppercase().take(4).ifBlank { "GRD" }
            val cleanManager = managerName.trim().take(48).ifBlank { "Manajer" }
            val validColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(clubColorHex)) clubColorHex else "#22E58B"

            val root = userRoot(uid)
            path = "users/$uid/career/main"
            val batch = db.batch()

            val squadSeeds = LeagueGenerator.buildStarterSquad(uid, formation)
            val teamStrength = calculateTeamOverall(squadSeeds.map { it.second })

            batch.set(
                root.collection("career").document("main"),
                mapOf(
                    "userId" to uid,
                    "clubName" to cleanName,
                    "clubShort" to cleanShort,
                    "clubColorHex" to validColor,
                    "managerName" to cleanManager,
                    "season" to 1,
                    "matchday" to 1,
                    "budgetJuta" to 25000,
                    "trophies" to 0,
                    "formation" to formation.code,
                    "mentality" to Mentality.BALANCED.code,
                    "pressing" to Pressing.MEDIUM.code,
                    "trainingDoneMatchday" to 0,
                    "lastForm" to emptyList<String>(),
                    "lastRoundScores" to emptyList<String>(),
                    "stadiumLevel" to 1,
                    "academyLevel" to 1,
                    "sponsorId" to SponsorTier.NONE.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            squadSeeds.forEach { (playerId, player) ->
                batch.set(root.collection("squad").document(playerId), playerCreateMap(uid, player))
            }

            val marketSeeds = LeagueGenerator.generateTransferMarket(uid, season = 1, count = 8)
            marketSeeds.forEach { (marketId, mp) ->
                batch.set(root.collection("market").document(marketId), marketCreateMap(uid, mp))
            }

            val youthSeeds = LeagueGenerator.generateYouthProspects(uid, academyLevel = 1, count = 4)
            youthSeeds.forEach { (yId, yp) ->
                batch.set(root.collection("youth").document(yId), youthCreateMap(uid, yp))
            }

            val teamSeeds = LeagueGenerator.buildLeagueTeams(uid, cleanName, cleanShort, validColor, teamStrength)
            teamSeeds.forEach { (teamId, team) ->
                batch.set(root.collection("teams").document(teamId), teamCreateMap(uid, team))
            }

            val fixtureSeeds = LeagueGenerator.buildSeasonFixtures(uid)
            fixtureSeeds.forEach { (fixId, fix) ->
                batch.set(root.collection("fixtures").document(fixId), fixtureCreateMap(uid, fix))
            }

            val cupSeeds = LeagueGenerator.buildCupBracket(
                userId = uid,
                season = 1,
                clubName = cleanName,
                clubShort = cleanShort,
                clubColorHex = validColor,
                userStrength = teamStrength,
                teams = teamSeeds.map { it.second }
            )
            cupSeeds.forEach { (cupId, cup) ->
                batch.set(root.collection("cup").document(cupId), cupCreateMap(uid, cup))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTactics(
        formation: Formation,
        mentality: Mentality,
        pressing: Pressing
    ): Result<Unit> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            path = "users/$uid/career/main"
            userRoot(uid).collection("career").document("main").update(
                mapOf(
                    "formation" to formation.code,
                    "mentality" to mentality.code,
                    "pressing" to pressing.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateClubIdentity(
        clubName: String,
        clubShort: String,
        clubColorHex: String,
        managerName: String
    ): Result<Unit> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            val cleanName = clubName.trim().take(32).ifBlank { return Result.failure(IllegalArgumentException("Nama klub tidak boleh kosong")) }
            val cleanShort = clubShort.trim().uppercase().take(4).ifBlank { "FC" }
            val cleanManager = managerName.trim().take(48).ifBlank { "Manajer" }
            val validColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(clubColorHex)) clubColorHex else "#22E58B"

            val root = userRoot(uid)
            path = "users/$uid/career/main"
            val batch = db.batch()
            batch.update(
                root.collection("career").document("main"),
                mapOf(
                    "clubName" to cleanName,
                    "clubShort" to cleanShort,
                    "clubColorHex" to validColor,
                    "managerName" to cleanManager,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                root.collection("teams").document("team_user"),
                mapOf(
                    "name" to cleanName,
                    "shortName" to cleanShort,
                    "colorHex" to validColor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun swapPlayers(first: Player, second: Player): Result<Unit> {
        var path = "users/squad"
        return try {
            val uid = requireUserId()
            require(first.id.isNotBlank() && second.id.isNotBlank() && first.id != second.id)
            val root = userRoot(uid)
            path = "users/$uid/squad"
            val batch = db.batch()
            batch.update(
                root.collection("squad").document(first.id),
                mapOf(
                    "starter" to second.starter,
                    "slotIndex" to second.slotIndex,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                root.collection("squad").document(second.id),
                mapOf(
                    "starter" to first.starter,
                    "slotIndex" to first.slotIndex,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyMarketPlayer(
        career: CareerState,
        squad: List<Player>,
        marketPlayer: MarketPlayer,
        agreedPriceJuta: Int = marketPlayer.priceJuta,
        agreedWageJuta: Int = marketPlayer.wageJuta,
        contractSeasons: Int = 3
    ): Result<Unit> {
        var path = "users/market"
        return try {
            val uid = requireUserId()
            val finalPrice = agreedPriceJuta.coerceAtLeast(100)
            val finalWage = agreedWageJuta.coerceIn(10, 50000)
            val finalContract = contractSeasons.coerceIn(1, 5)
            if (career.budgetJuta < finalPrice) {
                return Result.failure(IllegalStateException("Anggaran klub tidak mencukupi."))
            }
            if (squad.size >= 26) {
                return Result.failure(IllegalStateException("Skuad penuh (maks. 26 pemain)."))
            }
            val root = userRoot(uid)
            path = "users/$uid/market/${marketPlayer.id}"
            val newPlayerId = "p_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}"
            val newPlayer = Player(
                id = newPlayerId,
                userId = uid,
                name = marketPlayer.name,
                position = marketPlayer.position,
                rating = marketPlayer.rating,
                attack = marketPlayer.attack,
                defense = marketPlayer.defense,
                stamina = 96,
                age = marketPlayer.age,
                valueJuta = LeagueGenerator.calculatePlayerValue(marketPlayer.rating, marketPlayer.age),
                goals = 0,
                assists = 0,
                starter = false,
                slotIndex = -1,
                wageJuta = finalWage,
                contractSeasons = finalContract,
                injuryMatches = 0,
                yellowAccumulation = 0,
                suspendedMatches = 0,
                morale = 84
            )
            val batch = db.batch()
            batch.update(
                root.collection("career").document("main"),
                mapOf(
                    "budgetJuta" to (career.budgetJuta - finalPrice).coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(root.collection("squad").document(newPlayerId), playerCreateMap(uid, newPlayer))
            batch.delete(root.collection("market").document(marketPlayer.id))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun renewPlayerContract(
        career: CareerState,
        player: Player,
        addSeasons: Int,
        newWageJuta: Int,
        bonusJuta: Int
    ): Result<Unit> {
        var path = "users/squad/${player.id}"
        return try {
            val uid = requireUserId()
            val cleanBonus = bonusJuta.coerceAtLeast(0)
            if (career.budgetJuta < cleanBonus) {
                return Result.failure(IllegalStateException("Anggaran tidak cukup untuk bonus tanda tangan (${formatBudget(cleanBonus)})."))
            }
            val newContract = (player.contractSeasons + addSeasons).coerceIn(1, 5)
            val cleanWage = newWageJuta.coerceIn(10, 50000)
            val newMorale = (player.morale + 12).coerceIn(10, 100)
            val root = userRoot(uid)
            path = "users/$uid/squad/${player.id}"
            val batch = db.batch()
            batch.update(
                root.collection("squad").document(player.id),
                mapOf(
                    "contractSeasons" to newContract,
                    "wageJuta" to cleanWage,
                    "morale" to newMorale,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (cleanBonus > 0) {
                batch.update(
                    root.collection("career").document("main"),
                    mapOf(
                        "budgetJuta" to (career.budgetJuta - cleanBonus).coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sellPlayer(
        career: CareerState,
        squad: List<Player>,
        player: Player
    ): Result<Int> {
        var path = "users/squad/${player.id}"
        return try {
            val uid = requireUserId()
            if (squad.size <= 11) {
                return Result.failure(IllegalStateException("Minimal harus ada 11 pemain dalam skuad."))
            }
            if (player.starter) {
                return Result.failure(IllegalStateException("Pindahkan pemain ke cadangan sebelum menjualnya."))
            }
            val salePrice = (player.valueJuta * 0.90).toInt().coerceAtLeast(500)
            val root = userRoot(uid)
            path = "users/$uid/squad/${player.id}"
            val batch = db.batch()
            batch.update(
                root.collection("career").document("main"),
                mapOf(
                    "budgetJuta" to (career.budgetJuta + salePrice).coerceAtMost(9999999),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(root.collection("squad").document(player.id))
            batch.commit().await()
            Result.success(salePrice)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun refreshMarket(
        career: CareerState,
        currentMarket: List<MarketPlayer>,
        scoutCostJuta: Int = 500
    ): Result<Unit> {
        var path = "users/market"
        return try {
            val uid = requireUserId()
            if (career.budgetJuta < scoutCostJuta) {
                return Result.failure(IllegalStateException("Anggaran tidak cukup untuk pemandu bakat (${formatBudget(scoutCostJuta)})."))
            }
            val root = userRoot(uid)
            path = "users/$uid/market"
            val batch = db.batch()
            currentMarket.forEach { mp ->
                batch.delete(root.collection("market").document(mp.id))
            }
            val fresh = LeagueGenerator.generateTransferMarket(uid, career.season, count = 8)
            fresh.forEach { (id, mp) ->
                batch.set(root.collection("market").document(id), marketCreateMap(uid, mp))
            }
            if (scoutCostJuta > 0) {
                batch.update(
                    root.collection("career").document("main"),
                    mapOf(
                        "budgetJuta" to (career.budgetJuta - scoutCostJuta).coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun scoutYouthAcademy(
        career: CareerState,
        currentYouth: List<YouthProspect>,
        costJuta: Int = 600
    ): Result<Unit> {
        var path = "users/youth"
        return try {
            val uid = requireUserId()
            if (career.budgetJuta < costJuta) {
                return Result.failure(IllegalStateException("Anggaran tidak cukup untuk scouting akademi (${formatBudget(costJuta)})."))
            }
            val root = userRoot(uid)
            path = "users/$uid/youth"
            val batch = db.batch()
            currentYouth.forEach { yp ->
                batch.delete(root.collection("youth").document(yp.id))
            }
            val fresh = LeagueGenerator.generateYouthProspects(uid, career.academyLevel, count = 4)
            fresh.forEach { (id, yp) ->
                batch.set(root.collection("youth").document(id), youthCreateMap(uid, yp))
            }
            if (costJuta > 0) {
                batch.update(
                    root.collection("career").document("main"),
                    mapOf(
                        "budgetJuta" to (career.budgetJuta - costJuta).coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun promoteYouthProspect(
        career: CareerState,
        squad: List<Player>,
        prospect: YouthProspect
    ): Result<Unit> {
        var path = "users/youth/${prospect.id}"
        return try {
            val uid = requireUserId()
            if (career.budgetJuta < prospect.promoteCostJuta) {
                return Result.failure(IllegalStateException("Anggaran tidak cukup untuk promosi (${formatBudget(prospect.promoteCostJuta)})."))
            }
            if (squad.size >= 26) {
                return Result.failure(IllegalStateException("Skuad penuh (maks. 26 pemain)."))
            }
            val root = userRoot(uid)
            path = "users/$uid/youth/${prospect.id}"
            val newPlayerId = "p_yth_${System.currentTimeMillis()}_${Random.nextInt(100, 999)}"
            val newPlayer = Player(
                id = newPlayerId,
                userId = uid,
                name = prospect.name,
                position = prospect.position,
                rating = prospect.rating.coerceIn(40, 99),
                attack = prospect.attack.coerceIn(20, 99),
                defense = prospect.defense.coerceIn(20, 99),
                stamina = 98,
                age = prospect.age.coerceIn(16, 20),
                valueJuta = LeagueGenerator.calculatePlayerValue(prospect.rating, prospect.age),
                goals = 0,
                assists = 0,
                starter = false,
                slotIndex = -1,
                wageJuta = LeagueGenerator.calculatePlayerWage(prospect.rating).coerceAtLeast(30),
                contractSeasons = 4,
                injuryMatches = 0,
                yellowAccumulation = 0,
                suspendedMatches = 0,
                morale = 88
            )
            val batch = db.batch()
            batch.set(root.collection("squad").document(newPlayerId), playerCreateMap(uid, newPlayer))
            batch.delete(root.collection("youth").document(prospect.id))
            batch.update(
                root.collection("career").document("main"),
                mapOf(
                    "budgetJuta" to (career.budgetJuta - prospect.promoteCostJuta).coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun releaseYouthProspect(prospect: YouthProspect): Result<Unit> {
        var path = "users/youth/${prospect.id}"
        return try {
            val uid = requireUserId()
            path = "users/$uid/youth/${prospect.id}"
            userRoot(uid).collection("youth").document(prospect.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upgradeStadium(career: CareerState): Result<Int> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            if (career.stadiumLevel >= 5) {
                return Result.failure(IllegalStateException("Stadion sudah mencapai level maksimal."))
            }
            val cost = stadiumInfo(career.stadiumLevel).upgradeCostJuta
            if (career.budgetJuta < cost) {
                return Result.failure(IllegalStateException("Anggaran tidak cukup (${formatBudget(cost)})."))
            }
            val nextLevel = (career.stadiumLevel + 1).coerceIn(1, 5)
            path = "users/$uid/career/main"
            userRoot(uid).collection("career").document("main").update(
                mapOf(
                    "stadiumLevel" to nextLevel,
                    "budgetJuta" to (career.budgetJuta - cost).coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nextLevel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upgradeAcademy(career: CareerState): Result<Int> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            if (career.academyLevel >= 5) {
                return Result.failure(IllegalStateException("Akademi sudah mencapai level maksimal."))
            }
            val cost = academyInfo(career.academyLevel).upgradeCostJuta
            if (career.budgetJuta < cost) {
                return Result.failure(IllegalStateException("Anggaran tidak cukup (${formatBudget(cost)})."))
            }
            val nextLevel = (career.academyLevel + 1).coerceIn(1, 5)
            path = "users/$uid/career/main"
            userRoot(uid).collection("career").document("main").update(
                mapOf(
                    "academyLevel" to nextLevel,
                    "budgetJuta" to (career.budgetJuta - cost).coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nextLevel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun signSponsor(career: CareerState, sponsor: SponsorTier): Result<Unit> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            if (career.stadiumLevel < sponsor.minStadiumLevel) {
                return Result.failure(IllegalStateException("Butuh Stadion Lv.${sponsor.minStadiumLevel} untuk sponsor ${sponsor.label}."))
            }
            path = "users/$uid/career/main"
            userRoot(uid).collection("career").document("main").update(
                mapOf(
                    "sponsorId" to sponsor.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun runTraining(
        career: CareerState,
        squad: List<Player>,
        focus: TrainingFocus
    ): Result<String> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            if (career.trainingDoneMatchday >= career.matchday) {
                return Result.failure(IllegalStateException("Sesi latihan untuk pekan ini sudah selesai."))
            }
            if (career.budgetJuta < focus.costJuta) {
                return Result.failure(IllegalStateException("Anggaran tidak cukup (${formatBudget(focus.costJuta)})."))
            }
            val root = userRoot(uid)
            path = "users/$uid/career/main"
            val batch = db.batch()

            val updatedSquad = mutableListOf<Player>()
            val targets: List<Player> = when (focus) {
                TrainingFocus.ATTACK -> squad.filter {
                    val p = PlayerPosition.fromCode(it.position)
                    p == PlayerPosition.FWD || p == PlayerPosition.MID
                }.shuffled().take(5)
                TrainingFocus.DEFENSE -> squad.filter {
                    val p = PlayerPosition.fromCode(it.position)
                    p == PlayerPosition.GK || p == PlayerPosition.DEF
                }.shuffled().take(5)
                TrainingFocus.RECOVERY -> squad
                TrainingFocus.TACTICS -> squad.filter { it.starter }.shuffled().take(4)
            }
            val targetIds = targets.map { it.id }.toSet()

            squad.forEach { player ->
                val isTarget = player.id in targetIds
                if (isTarget) {
                    val newAtk = if (focus == TrainingFocus.ATTACK || focus == TrainingFocus.TACTICS) (player.attack + 1).coerceAtMost(99) else player.attack
                    val newDef = if (focus == TrainingFocus.DEFENSE || focus == TrainingFocus.TACTICS) (player.defense + 1).coerceAtMost(99) else player.defense
                    val newOvr = when (focus) {
                        TrainingFocus.TACTICS -> (player.rating + 1).coerceAtMost(99)
                        TrainingFocus.ATTACK, TrainingFocus.DEFENSE -> if (Random.nextDouble() < 0.45) (player.rating + 1).coerceAtMost(99) else player.rating
                        TrainingFocus.RECOVERY -> player.rating
                    }
                    val newStamina = when (focus) {
                        TrainingFocus.RECOVERY -> (player.stamina + 20).coerceAtMost(100)
                        TrainingFocus.TACTICS -> (player.stamina + 8).coerceAtMost(100)
                        else -> (player.stamina + 4).coerceAtMost(100)
                    }
                    val newValue = LeagueGenerator.calculatePlayerValue(newOvr, player.age)
                    val newInjury = if (focus == TrainingFocus.RECOVERY) {
                        (player.injuryMatches - 1).coerceAtLeast(0)
                    } else {
                        player.injuryMatches
                    }
                    val newMorale = if (focus == TrainingFocus.RECOVERY) {
                        (player.morale + 10).coerceAtMost(100)
                    } else {
                        (player.morale + 2).coerceAtMost(100)
                    }
                    val updated = player.copy(
                        rating = newOvr,
                        attack = newAtk,
                        defense = newDef,
                        stamina = newStamina,
                        valueJuta = newValue,
                        injuryMatches = newInjury,
                        morale = newMorale
                    )
                    updatedSquad.add(updated)
                    batch.update(
                        root.collection("squad").document(player.id),
                        mapOf(
                            "rating" to newOvr,
                            "attack" to newAtk,
                            "defense" to newDef,
                            "stamina" to newStamina,
                            "valueJuta" to newValue,
                            "injuryMatches" to newInjury,
                            "morale" to newMorale,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    updatedSquad.add(player)
                }
            }

            val newOverall = calculateTeamOverall(updatedSquad)
            batch.update(
                root.collection("teams").document("team_user"),
                mapOf(
                    "strength" to newOverall,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                root.collection("career").document("main"),
                mapOf(
                    "budgetJuta" to (career.budgetJuta - focus.costJuta).coerceAtLeast(0),
                    "trainingDoneMatchday" to career.matchday,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            val msg = when (focus) {
                TrainingFocus.ATTACK -> "Latihan serangan selesai! ${targets.size} pemain meningkat."
                TrainingFocus.DEFENSE -> "Latihan bertahan selesai! ${targets.size} pemain meningkat."
                TrainingFocus.RECOVERY -> "Pemulihan & medis selesai! Stamina +20, moral +10, cedera -1 laga."
                TrainingFocus.TACTICS -> "Sesi taktik sukses! ${targets.size} pemain inti naik OVR."
            }
            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun commitMatchResult(
        career: CareerState,
        squad: List<Player>,
        teams: List<LeagueTeam>,
        fixture: Fixture,
        summary: MatchSummaryResult,
        currentMarket: List<MarketPlayer>,
        activeFormation: Formation,
        activeMentality: Mentality,
        activePressing: Pressing,
        substitutedInIds: Set<String>
    ): Result<MatchCommitOutcome> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            val root = userRoot(uid)
            path = "users/$uid/career/main"
            val batch = db.batch()

            // 1. Update fixture
            batch.update(
                root.collection("fixtures").document(fixture.id),
                mapOf(
                    "played" to true,
                    "userGoals" to summary.userGoals.coerceIn(0, 30),
                    "opponentGoals" to summary.opponentGoals.coerceIn(0, 30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 2. Update squad stamina, goals, assists, injuries, yellow cards, suspensions, morale
            val newSuspensions = mutableListOf<String>()
            val newInjuryNames = mutableListOf<String>()
            val isWin = summary.userGoals > summary.opponentGoals
            val isDraw = summary.userGoals == summary.opponentGoals

            val updatedSquad = squad.map { player ->
                val played = (player.starter && player.available) || player.id in substitutedInIds
                val newStamina = if (played) {
                    (player.stamina - summary.staminaCost).coerceIn(22, 100)
                } else {
                    (player.stamina + 14).coerceAtMost(100)
                }
                val goalsScored = summary.goalScorers[player.id] ?: 0
                val newGoals = (player.goals + goalsScored).coerceAtMost(9999)
                val newAssists = (player.assists + (summary.assistProviders[player.id] ?: 0)).coerceAtMost(9999)
                val bonusOvr = if (player.id in summary.playerRatingsBoost && player.rating < 99) 1 else 0
                val newOvr = (player.rating + bonusOvr).coerceAtMost(99)
                val newValue = LeagueGenerator.calculatePlayerValue(newOvr, player.age)

                // Recover existing injury/suspension by 1 matchday
                val recoveredInjury = (player.injuryMatches - 1).coerceAtLeast(0)
                val recoveredSuspension = (player.suspendedMatches - 1).coerceAtLeast(0)

                // Apply any new injury from this match
                val addedInjury = summary.newInjuries[player.id] ?: 0
                val finalInjury = if (addedInjury > 0) {
                    newInjuryNames.add("${player.name} ($addedInjury laga)")
                    maxOf(recoveredInjury, addedInjury).coerceIn(0, 20)
                } else {
                    recoveredInjury
                }

                // Apply yellow card accumulation (3 yellows -> 1 match suspension)
                val matchYellows = summary.yellowCardPlayerIds[player.id] ?: 0
                val totalYellows = player.yellowAccumulation + matchYellows
                val finalYellows: Int
                val finalSuspension: Int
                if (totalYellows >= 3) {
                    finalYellows = 0
                    finalSuspension = maxOf(recoveredSuspension, 1).coerceIn(0, 10)
                    newSuspensions.add(player.name)
                } else {
                    finalYellows = totalYellows.coerceIn(0, 5)
                    finalSuspension = recoveredSuspension
                }

                // Morale delta
                val resultMoraleDelta = when {
                    isWin && played -> 6
                    isWin -> 3
                    isDraw && played -> 1
                    isDraw -> 0
                    played -> -5
                    else -> -2
                }
                val finalMorale = (player.morale + resultMoraleDelta + goalsScored * 4).coerceIn(15, 100)

                batch.update(
                    root.collection("squad").document(player.id),
                    mapOf(
                        "rating" to newOvr,
                        "stamina" to newStamina,
                        "goals" to newGoals,
                        "assists" to newAssists,
                        "valueJuta" to newValue,
                        "injuryMatches" to finalInjury,
                        "yellowAccumulation" to finalYellows,
                        "suspendedMatches" to finalSuspension,
                        "morale" to finalMorale,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                player.copy(
                    rating = newOvr,
                    stamina = newStamina,
                    goals = newGoals,
                    assists = newAssists,
                    valueJuta = newValue,
                    injuryMatches = finalInjury,
                    yellowAccumulation = finalYellows,
                    suspendedMatches = finalSuspension,
                    morale = finalMorale
                )
            }

            // 3. Update league teams (user + opponent + AI round)
            val userOverall = calculateTeamOverall(updatedSquad)
            val userTeam = teams.firstOrNull { it.playerClub }
            val oppTeam = teams.firstOrNull { it.id == fixture.opponentId }
            val afterAi = LeagueGenerator.simulateAiRound(teams, fixture.opponentId)
            val updatedTeams = afterAi.first.map { t ->
                when {
                    t.playerClub -> LeagueGenerator.applyResultToTeam(t.copy(strength = userOverall), summary.userGoals, summary.opponentGoals)
                    t.id == fixture.opponentId -> LeagueGenerator.applyResultToTeam(t, summary.opponentGoals, summary.userGoals)
                    else -> t
                }
            }
            updatedTeams.forEach { t ->
                batch.update(
                    root.collection("teams").document(t.id),
                    mapOf(
                        "strength" to t.strength.coerceIn(40, 99),
                        "played" to t.played.coerceIn(0, 38),
                        "won" to t.won.coerceIn(0, 38),
                        "drawn" to t.drawn.coerceIn(0, 38),
                        "lost" to t.lost.coerceIn(0, 38),
                        "gf" to t.gf.coerceIn(0, 500),
                        "ga" to t.ga.coerceIn(0, 500),
                        "points" to t.points.coerceIn(0, 120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 4. Form & career progress
            val outcomeCode = when {
                summary.userGoals > summary.opponentGoals -> "W"
                summary.userGoals == summary.opponentGoals -> "D"
                else -> "L"
            }
            val newForm = (career.lastForm + outcomeCode).takeLast(5)
            val userLine = if (userTeam != null && oppTeam != null) {
                "${userTeam.shortName} ${summary.userGoals}-${summary.opponentGoals} ${oppTeam.shortName}"
            } else {
                "${career.clubShort} ${summary.userGoals}-${summary.opponentGoals} ${fixture.opponentShort}"
            }
            val roundScores = (listOf(userLine) + afterAi.second).take(5)

            val nextMatchday = (career.matchday + 1).coerceAtMost(19)
            val isSeasonFinished = nextMatchday >= 19
            val standingsAfter = LeagueGenerator.sortedStandings(updatedTeams)
            val wonTitle = isSeasonFinished && standingsAfter.firstOrNull()?.playerClub == true
            val titleBonus = if (wonTitle) 15000 else 0
            val nextBudget = (career.budgetJuta + summary.prizeJuta + titleBonus - summary.wageBillJuta).coerceIn(0, 9999999)

            batch.update(
                root.collection("career").document("main"),
                mapOf(
                    "matchday" to nextMatchday,
                    "budgetJuta" to nextBudget,
                    "trophies" to (career.trophies + if (wonTitle) 1 else 0).coerceAtMost(999),
                    "formation" to activeFormation.code,
                    "mentality" to activeMentality.code,
                    "pressing" to activePressing.code,
                    "lastForm" to newForm,
                    "lastRoundScores" to roundScores,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 5. Refresh transfer market every 3 matchdays automatically
            if (!isSeasonFinished && career.matchday % 3 == 0) {
                currentMarket.forEach { mp ->
                    batch.delete(root.collection("market").document(mp.id))
                }
                val fresh = LeagueGenerator.generateTransferMarket(uid, career.season, count = 8)
                fresh.forEach { (id, mp) ->
                    batch.set(root.collection("market").document(id), marketCreateMap(uid, mp))
                }
            }

            batch.commit().await()
            Result.success(MatchCommitOutcome(wonTitle, newSuspensions, newInjuryNames))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureCupBracket(
        career: CareerState,
        squad: List<Player>,
        teams: List<LeagueTeam>,
        existingCup: List<CupMatch>
    ): Result<Unit> {
        var path = "users/cup"
        return try {
            val uid = requireUserId()
            val root = userRoot(uid)
            path = "users/$uid/cup"
            val batch = db.batch()
            existingCup.forEach { cm ->
                batch.delete(root.collection("cup").document(cm.id))
            }
            val seeds = LeagueGenerator.buildCupBracket(
                userId = uid,
                season = career.season,
                clubName = career.clubName,
                clubShort = career.clubShort,
                clubColorHex = career.clubColorHex,
                userStrength = calculateTeamOverall(squad),
                teams = teams
            )
            seeds.forEach { (id, cm) ->
                batch.set(root.collection("cup").document(id), cupCreateMap(uid, cm))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun commitCupMatchResult(
        career: CareerState,
        squad: List<Player>,
        allCupMatches: List<CupMatch>,
        playedMatch: CupMatch,
        userGoals: Int,
        opponentGoals: Int,
        userPens: Int,
        opponentPens: Int,
        goalScorers: Map<String, Int>,
        assistProviders: Map<String, Int>,
        yellowCardPlayerIds: Map<String, Int>,
        newInjuries: Map<String, Int>,
        staminaCost: Int,
        prizeJuta: Int,
        wageBillJuta: Int,
        activeFormation: Formation,
        activeMentality: Mentality,
        activePressing: Pressing,
        substitutedInIds: Set<String>
    ): Result<CupCommitOutcome> {
        var path = "users/cup/${playedMatch.id}"
        return try {
            val uid = requireUserId()
            val root = userRoot(uid)
            path = "users/$uid/cup/${playedMatch.id}"
            val batch = db.batch()

            val userIsHome = playedMatch.homeIsUser
            val homeGoals = (if (userIsHome) userGoals else opponentGoals).coerceIn(0, 30)
            val awayGoals = (if (userIsHome) opponentGoals else userGoals).coerceIn(0, 30)
            val homePens = (if (userIsHome) userPens else opponentPens).coerceIn(0, 30)
            val awayPens = (if (userIsHome) opponentPens else userPens).coerceIn(0, 30)
            val userWon = if (userGoals != opponentGoals) userGoals > opponentGoals else userPens > opponentPens
            val winnerName = if (userWon) career.clubName else {
                if (userIsHome) playedMatch.awayName else playedMatch.homeName
            }
            val winnerShort = if (userWon) career.clubShort else {
                if (userIsHome) playedMatch.awayShort else playedMatch.homeShort
            }
            val winnerColor = if (userWon) career.clubColorHex else {
                if (userIsHome) playedMatch.awayColorHex else playedMatch.homeColorHex
            }
            val winnerStrength = if (userWon) calculateTeamOverall(squad) else {
                if (userIsHome) playedMatch.awayStrength else playedMatch.homeStrength
            }

            // Mutable bracket working map so we can advance rounds cleanly
            val working = allCupMatches.associateBy { it.id }.toMutableMap()
            val updatedPlayed = playedMatch.copy(
                played = true,
                homeGoals = homeGoals,
                awayGoals = awayGoals,
                homePens = homePens,
                awayPens = awayPens,
                winnerName = winnerName
            )
            working[updatedPlayed.id] = updatedPlayed
            batch.update(
                root.collection("cup").document(updatedPlayed.id),
                cupUpdateMap(updatedPlayed)
            )

            // If this is main CUP competition, simulate sibling AI ties and advance bracket
            if (playedMatch.competition == "CUP") {
                fun placeWinner(source: CupMatch) {
                    val wHome = if (source.homeGoals != source.awayGoals) source.homeGoals > source.awayGoals else source.homePens > source.awayPens
                    val wName = if (wHome) source.homeName else source.awayName
                    val wShort = if (wHome) source.homeShort else source.awayShort
                    val wColor = if (wHome) source.homeColorHex else source.awayColorHex
                    val wStr = if (wHome) source.homeStrength else source.awayStrength
                    val wIsUser = if (wHome) source.homeIsUser else source.awayIsUser
                    val targetId = when (source.round) {
                        1 -> "cup_sf_${source.slot / 2}"
                        2 -> "cup_final"
                        else -> null
                    } ?: return
                    val target = working[targetId] ?: return
                    val asHome = source.slot % 2 == 0
                    val nextTarget = if (asHome) {
                        target.copy(homeName = wName, homeShort = wShort, homeColorHex = wColor, homeStrength = wStr, homeIsUser = wIsUser)
                    } else {
                        target.copy(awayName = wName, awayShort = wShort, awayColorHex = wColor, awayStrength = wStr, awayIsUser = wIsUser)
                    }
                    working[targetId] = nextTarget
                    batch.update(root.collection("cup").document(targetId), cupUpdateMap(nextTarget))
                }

                // Simulate remaining unplayed AI matches in current round
                working.values
                    .filter { it.competition == "CUP" && it.round == playedMatch.round && !it.played && it.isReady && it.id != playedMatch.id }
                    .forEach { aiMatch ->
                        val sim = LeagueGenerator.simulateAiCupMatch(aiMatch)
                        working[sim.id] = sim
                        batch.update(root.collection("cup").document(sim.id), cupUpdateMap(sim))
                        placeWinner(sim)
                    }

                // Advance played match winner
                placeWinner(updatedPlayed)

                // If user was eliminated, auto-simulate remaining rounds to crown a Cup Champion
                if (!userWon) {
                    for (r in (playedMatch.round + 1)..3) {
                        working.values
                            .filter { it.competition == "CUP" && it.round == r && !it.played && it.isReady }
                            .toList()
                            .forEach { aiMatch ->
                                val sim = LeagueGenerator.simulateAiCupMatch(aiMatch)
                                working[sim.id] = sim
                                batch.update(root.collection("cup").document(sim.id), cupUpdateMap(sim))
                                placeWinner(sim)
                            }
                    }
                }
            }

            // Update squad goals, assists, lighter stamina drain, cards, injuries, morale
            val newInjuryNames = mutableListOf<String>()
            val lightDrain = (staminaCost * 0.7).toInt().coerceIn(5, 14)
            squad.forEach { player ->
                val played = (player.starter && player.available) || player.id in substitutedInIds
                val newStamina = if (played) (player.stamina - lightDrain).coerceIn(25, 100) else player.stamina
                val goalsScored = goalScorers[player.id] ?: 0
                val newGoals = (player.goals + goalsScored).coerceAtMost(9999)
                val newAssists = (player.assists + (assistProviders[player.id] ?: 0)).coerceAtMost(9999)
                val addedInjury = newInjuries[player.id] ?: 0
                val finalInjury = if (addedInjury > 0) {
                    newInjuryNames.add("${player.name} ($addedInjury laga)")
                    maxOf(player.injuryMatches, addedInjury).coerceIn(0, 20)
                } else player.injuryMatches
                val matchYellows = yellowCardPlayerIds[player.id] ?: 0
                val finalYellows = (player.yellowAccumulation + matchYellows).coerceIn(0, 5)
                val moraleDelta = (if (userWon) 5 else -2) + goalsScored * 3
                val finalMorale = (player.morale + moraleDelta).coerceIn(15, 100)

                batch.update(
                    root.collection("squad").document(player.id),
                    mapOf(
                        "stamina" to newStamina,
                        "goals" to newGoals,
                        "assists" to newAssists,
                        "injuryMatches" to finalInjury,
                        "yellowAccumulation" to finalYellows,
                        "morale" to finalMorale,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val wonCupTrophy = userWon && (playedMatch.round == 3 || playedMatch.competition == "SUPERCUP")
            val winBonus = if (userWon) playedMatch.prizeJuta else (playedMatch.prizeJuta / 4).coerceAtLeast(350)
            val totalIncome = winBonus + prizeJuta
            val nextBudget = (career.budgetJuta + totalIncome - (wageBillJuta / 2)).coerceIn(0, 9999999)

            batch.update(
                root.collection("career").document("main"),
                mapOf(
                    "budgetJuta" to nextBudget,
                    "trophies" to (career.trophies + if (wonCupTrophy) 1 else 0).coerceAtMost(999),
                    "formation" to activeFormation.code,
                    "mentality" to activeMentality.code,
                    "pressing" to activePressing.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(CupCommitOutcome(userWon, wonCupTrophy, winnerName, newInjuryNames))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun startNextSeason(
        career: CareerState,
        squad: List<Player>,
        teams: List<LeagueTeam>,
        oldFixtures: List<Fixture>,
        currentMarket: List<MarketPlayer>,
        oldCupMatches: List<CupMatch> = emptyList()
    ): Result<Unit> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            val root = userRoot(uid)
            path = "users/$uid/career/main"
            val batch = db.batch()
            val nextSeason = (career.season + 1).coerceAtMost(999)

            // Archive completed season standings & awards into /seasons/season_{n}
            val standings = LeagueGenerator.sortedStandings(teams)
            val userRank = (standings.indexOfFirst { it.playerClub } + 1).coerceIn(1, 20)
            val userTeam = standings.firstOrNull { it.playerClub }
            val awards = computeSeasonAwards(squad)
            val cupFinalWinner = oldCupMatches.firstOrNull { it.competition == "CUP" && it.round == 3 && it.played }?.winnerName
            val wonCup = cupFinalWinner == career.clubName
            val seasonRecord = SeasonRecord(
                id = "season_${career.season}",
                userId = uid,
                season = career.season,
                finalRank = userRank,
                champion = userRank == 1,
                played = userTeam?.played ?: 0,
                won = userTeam?.won ?: 0,
                drawn = userTeam?.drawn ?: 0,
                lost = userTeam?.lost ?: 0,
                gf = userTeam?.gf ?: 0,
                ga = userTeam?.ga ?: 0,
                points = userTeam?.points ?: 0,
                topScorerName = awards.topScorer?.name ?: "-",
                topScorerGoals = awards.topScorer?.goals ?: 0,
                topAssistName = awards.topAssist?.name ?: "-",
                topAssistCount = awards.topAssist?.assists ?: 0,
                mvpName = awards.mvp?.name ?: "-",
                mvpRating = awards.mvp?.rating ?: 70,
                bestYoungName = awards.bestYoung?.name ?: "-",
                bestYoungAge = awards.bestYoung?.age ?: 20,
                cupChampion = wonCup
            )
            batch.set(
                root.collection("seasons").document("season_${career.season}"),
                seasonRecordCreateMap(uid, seasonRecord)
            )

            // Reset teams standings & slightly evolve AI strength
            teams.forEach { team ->
                val newStrength = if (team.playerClub) {
                    calculateTeamOverall(squad)
                } else {
                    (team.strength + Random.nextInt(-1, 3)).coerceIn(66, 88)
                }
                batch.update(
                    root.collection("teams").document(team.id),
                    mapOf(
                        "strength" to newStrength,
                        "played" to 0,
                        "won" to 0,
                        "drawn" to 0,
                        "lost" to 0,
                        "gf" to 0,
                        "ga" to 0,
                        "points" to 0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Recover squad stamina, clear injuries/cards, decrement contract seasons & age +1
            squad.forEach { p ->
                val newAge = (p.age + 1).coerceAtMost(42)
                val ovrDelta = when {
                    newAge <= 21 -> 2
                    newAge <= 24 -> 1
                    newAge >= 32 -> -1
                    else -> 0
                }
                val newOvr = (p.rating + ovrDelta).coerceIn(45, 99)
                val newValue = LeagueGenerator.calculatePlayerValue(newOvr, newAge)
                val newContract = (p.contractSeasons - 1).coerceAtLeast(0)
                batch.update(
                    root.collection("squad").document(p.id),
                    mapOf(
                        "rating" to newOvr,
                        "stamina" to 100,
                        "age" to newAge,
                        "valueJuta" to newValue,
                        "goals" to 0,
                        "assists" to 0,
                        "contractSeasons" to newContract,
                        "injuryMatches" to 0,
                        "yellowAccumulation" to 0,
                        "suspendedMatches" to 0,
                        "morale" to 80,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // Replace fixtures with fresh schedule
            oldFixtures.forEach { fix ->
                batch.delete(root.collection("fixtures").document(fix.id))
            }
            val newFixtures = LeagueGenerator.buildSeasonFixtures(uid)
            newFixtures.forEach { (id, fix) ->
                batch.set(root.collection("fixtures").document(id), fixtureCreateMap(uid, fix))
            }

            // Refresh transfer market
            currentMarket.forEach { mp ->
                batch.delete(root.collection("market").document(mp.id))
            }
            LeagueGenerator.generateTransferMarket(uid, nextSeason, count = 8).forEach { (id, mp) ->
                batch.set(root.collection("market").document(id), marketCreateMap(uid, mp))
            }

            // Regenerate fresh Piala Nusantara bracket & Super Cup challenge for the new season
            oldCupMatches.forEach { cm ->
                batch.delete(root.collection("cup").document(cm.id))
            }
            LeagueGenerator.buildCupBracket(
                userId = uid,
                season = nextSeason,
                clubName = career.clubName,
                clubShort = career.clubShort,
                clubColorHex = career.clubColorHex,
                userStrength = calculateTeamOverall(squad),
                teams = teams
            ).forEach { (id, cm) ->
                batch.set(root.collection("cup").document(id), cupCreateMap(uid, cm))
            }

            batch.update(
                root.collection("career").document("main"),
                mapOf(
                    "season" to nextSeason,
                    "matchday" to 1,
                    "trainingDoneMatchday" to 0,
                    "budgetJuta" to (career.budgetJuta + 5000).coerceAtMost(9999999),
                    "lastForm" to emptyList<String>(),
                    "lastRoundScores" to emptyList<String>(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun posOrder(pos: String): Int = when (pos) {
        "GK" -> 0
        "DEF" -> 1
        "MID" -> 2
        "FWD" -> 3
        else -> 4
    }

    private fun playerCreateMap(uid: String, p: Player): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to p.name.take(40),
        "position" to p.position,
        "rating" to p.rating.coerceIn(40, 99),
        "attack" to p.attack.coerceIn(20, 99),
        "defense" to p.defense.coerceIn(20, 99),
        "stamina" to p.stamina.coerceIn(10, 100),
        "age" to p.age.coerceIn(16, 45),
        "valueJuta" to p.valueJuta.coerceIn(100, 999999),
        "goals" to p.goals.coerceIn(0, 9999),
        "assists" to p.assists.coerceIn(0, 9999),
        "starter" to p.starter,
        "slotIndex" to p.slotIndex.coerceIn(-1, 10),
        "wageJuta" to p.wageJuta.coerceIn(10, 50000),
        "contractSeasons" to p.contractSeasons.coerceIn(0, 10),
        "injuryMatches" to p.injuryMatches.coerceIn(0, 20),
        "yellowAccumulation" to p.yellowAccumulation.coerceIn(0, 5),
        "suspendedMatches" to p.suspendedMatches.coerceIn(0, 10),
        "morale" to p.morale.coerceIn(10, 100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun marketCreateMap(uid: String, mp: MarketPlayer): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to mp.name.take(40),
        "position" to mp.position,
        "rating" to mp.rating.coerceIn(40, 99),
        "attack" to mp.attack.coerceIn(20, 99),
        "defense" to mp.defense.coerceIn(20, 99),
        "age" to mp.age.coerceIn(16, 45),
        "priceJuta" to mp.priceJuta.coerceIn(100, 999999),
        "originClub" to mp.originClub.take(40),
        "wageJuta" to mp.wageJuta.coerceIn(10, 50000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun youthCreateMap(uid: String, yp: YouthProspect): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to yp.name.take(40),
        "position" to yp.position,
        "rating" to yp.rating.coerceIn(45, 90),
        "potential" to yp.potential.coerceIn(60, 99),
        "attack" to yp.attack.coerceIn(20, 99),
        "defense" to yp.defense.coerceIn(20, 99),
        "age" to yp.age.coerceIn(15, 20),
        "promoteCostJuta" to yp.promoteCostJuta.coerceIn(100, 10000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun seasonRecordCreateMap(uid: String, sr: SeasonRecord): Map<String, Any> = mapOf(
        "userId" to uid,
        "season" to sr.season.coerceIn(1, 999),
        "finalRank" to sr.finalRank.coerceIn(1, 20),
        "champion" to sr.champion,
        "played" to sr.played.coerceIn(0, 38),
        "won" to sr.won.coerceIn(0, 38),
        "drawn" to sr.drawn.coerceIn(0, 38),
        "lost" to sr.lost.coerceIn(0, 38),
        "gf" to sr.gf.coerceIn(0, 500),
        "ga" to sr.ga.coerceIn(0, 500),
        "points" to sr.points.coerceIn(0, 120),
        "topScorerName" to sr.topScorerName.take(40).ifBlank { "-" },
        "topScorerGoals" to sr.topScorerGoals.coerceIn(0, 999),
        "topAssistName" to sr.topAssistName.take(40).ifBlank { "-" },
        "topAssistCount" to sr.topAssistCount.coerceIn(0, 999),
        "mvpName" to sr.mvpName.take(40).ifBlank { "-" },
        "mvpRating" to sr.mvpRating.coerceIn(40, 99),
        "bestYoungName" to sr.bestYoungName.take(40).ifBlank { "-" },
        "bestYoungAge" to sr.bestYoungAge.coerceIn(15, 45),
        "cupChampion" to sr.cupChampion,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    suspend fun saveAdsConfig(config: AdsConfig): Result<Unit> {
        val path = "appConfig/ads"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Harus login terlebih dahulu."))
            if (!isVerifiedAdmin(user.email, user.isEmailVerified)) {
                return Result.failure(IllegalStateException("Akses ditolak: hanya Admin ($ADMIN_EMAIL) yang dapat mengubah pengaturan iklan."))
            }
            val payload = mapOf(
                "adsEnabled" to config.adsEnabled,
                "testMode" to config.testMode,
                "rewardedEnabled" to config.rewardedEnabled,
                "nativeEnabled" to config.nativeEnabled,
                "interstitialEnabled" to config.interstitialEnabled,
                "bannerEnabled" to config.bannerEnabled,
                "interstitialEveryNMatches" to config.interstitialEveryNMatches.coerceIn(1, 10),
                "rewardMultiplier" to config.rewardMultiplier.coerceIn(2, 5),
                "rewardRecoveryStamina" to config.rewardRecoveryStamina.coerceIn(5, 40),
                "rewardedAdUnitId" to config.rewardedAdUnitId.trim().take(120),
                "nativeAdUnitId" to config.nativeAdUnitId.trim().take(120),
                "interstitialAdUnitId" to config.interstitialAdUnitId.trim().take(120),
                "bannerAdUnitId" to config.bannerAdUnitId.trim().take(120),
                "houseAdEnabled" to config.houseAdEnabled,
                "houseAdTitle" to config.houseAdTitle.trim().take(60),
                "houseAdSubtitle" to config.houseAdSubtitle.trim().take(120),
                "houseAdCta" to config.houseAdCta.trim().take(28),
                "announcementText" to config.announcementText.trim().take(160),
                "updatedBy" to (user.email ?: ADMIN_EMAIL).take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("appConfig").document("ads").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun grantRewardedMatchBonus(career: CareerState, bonusJuta: Int): Result<Unit> {
        var path = "users/career/main"
        return try {
            val uid = requireUserId()
            path = "users/$uid/career/main"
            val safeBonus = bonusJuta.coerceIn(100, 50000)
            userRoot(uid).collection("career").document("main").update(
                mapOf(
                    "budgetJuta" to (career.budgetJuta + safeBonus).coerceAtMost(9999999),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun grantRewardedRecovery(squad: List<Player>, staminaBoost: Int): Result<Unit> {
        var path = "users/squad"
        return try {
            val uid = requireUserId()
            val root = userRoot(uid)
            path = "users/$uid/squad"
            val boost = staminaBoost.coerceIn(5, 40)
            val batch = db.batch()
            squad.forEach { p ->
                val newStamina = (p.stamina + boost).coerceIn(10, 100)
                val newInjury = (p.injuryMatches - 1).coerceAtLeast(0)
                val newMorale = (p.morale + 5).coerceIn(10, 100)
                batch.update(
                    root.collection("squad").document(p.id),
                    mapOf(
                        "stamina" to newStamina,
                        "injuryMatches" to newInjury,
                        "morale" to newMorale,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun cupCreateMap(uid: String, c: CupMatch): Map<String, Any> = mapOf(
        "userId" to uid,
        "season" to c.season.coerceIn(1, 999),
        "competition" to if (c.competition == "SUPERCUP") "SUPERCUP" else "CUP",
        "round" to c.round.coerceIn(1, 3),
        "slot" to c.slot.coerceIn(0, 3),
        "homeName" to c.homeName.take(40).ifBlank { "TBD" },
        "homeShort" to c.homeShort.take(4).ifBlank { "TBD" },
        "homeColorHex" to c.homeColorHex,
        "homeStrength" to c.homeStrength.coerceIn(40, 99),
        "homeIsUser" to c.homeIsUser,
        "awayName" to c.awayName.take(40).ifBlank { "TBD" },
        "awayShort" to c.awayShort.take(4).ifBlank { "TBD" },
        "awayColorHex" to c.awayColorHex,
        "awayStrength" to c.awayStrength.coerceIn(40, 99),
        "awayIsUser" to c.awayIsUser,
        "played" to c.played,
        "homeGoals" to c.homeGoals.coerceIn(0, 30),
        "awayGoals" to c.awayGoals.coerceIn(0, 30),
        "homePens" to c.homePens.coerceIn(0, 30),
        "awayPens" to c.awayPens.coerceIn(0, 30),
        "winnerName" to c.winnerName.take(40),
        "prizeJuta" to c.prizeJuta.coerceIn(0, 100000),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun cupUpdateMap(c: CupMatch): Map<String, Any> = mapOf(
        "homeName" to c.homeName.take(40).ifBlank { "TBD" },
        "homeShort" to c.homeShort.take(4).ifBlank { "TBD" },
        "homeColorHex" to c.homeColorHex,
        "homeStrength" to c.homeStrength.coerceIn(40, 99),
        "homeIsUser" to c.homeIsUser,
        "awayName" to c.awayName.take(40).ifBlank { "TBD" },
        "awayShort" to c.awayShort.take(4).ifBlank { "TBD" },
        "awayColorHex" to c.awayColorHex,
        "awayStrength" to c.awayStrength.coerceIn(40, 99),
        "awayIsUser" to c.awayIsUser,
        "played" to c.played,
        "homeGoals" to c.homeGoals.coerceIn(0, 30),
        "awayGoals" to c.awayGoals.coerceIn(0, 30),
        "homePens" to c.homePens.coerceIn(0, 30),
        "awayPens" to c.awayPens.coerceIn(0, 30),
        "winnerName" to c.winnerName.take(40),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun teamCreateMap(uid: String, t: LeagueTeam): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to t.name.take(32),
        "shortName" to t.shortName.take(4),
        "colorHex" to t.colorHex,
        "strength" to t.strength.coerceIn(40, 99),
        "playerClub" to t.playerClub,
        "played" to t.played.coerceIn(0, 38),
        "won" to t.won.coerceIn(0, 38),
        "drawn" to t.drawn.coerceIn(0, 38),
        "lost" to t.lost.coerceIn(0, 38),
        "gf" to t.gf.coerceIn(0, 500),
        "ga" to t.ga.coerceIn(0, 500),
        "points" to t.points.coerceIn(0, 120),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun fixtureCreateMap(uid: String, f: Fixture): Map<String, Any> = mapOf(
        "userId" to uid,
        "matchday" to f.matchday.coerceIn(1, 18),
        "opponentId" to f.opponentId.take(64),
        "opponentName" to f.opponentName.take(32),
        "opponentShort" to f.opponentShort.take(4),
        "opponentColorHex" to f.opponentColorHex,
        "opponentStrength" to f.opponentStrength.coerceIn(40, 99),
        "homeMatch" to f.homeMatch,
        "played" to f.played,
        "userGoals" to f.userGoals.coerceIn(0, 30),
        "opponentGoals" to f.opponentGoals.coerceIn(0, 30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
