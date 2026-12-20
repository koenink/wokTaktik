package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdsConfig
import com.example.data.CareerBundle
import com.example.data.CareerState
import com.example.data.CupMatch
import com.example.data.Fixture
import com.example.data.Formation
import com.example.data.GameRepository
import com.example.data.MarketPlayer
import com.example.data.MatchEngine
import com.example.data.MatchEvent
import com.example.data.MatchEventType
import com.example.data.MatchSummaryResult
import com.example.data.Mentality
import com.example.data.Player
import com.example.data.Pressing
import com.example.data.SponsorTier
import com.example.data.TrainingFocus
import com.example.data.UiState
import com.example.data.YouthProspect
import com.example.data.academyInfo
import com.example.data.stadiumGateRevenue
import com.example.data.stadiumInfo
import com.example.data.tacticalModifier
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GoalBanner(
    val minute: Int,
    val scorerName: String,
    val isUserGoal: Boolean
)

data class LiveMatchState(
    val fixture: Fixture,
    val clubName: String,
    val clubShort: String,
    val clubColorHex: String,
    val minute: Int = 0,
    val userGoals: Int = 0,
    val opponentGoals: Int = 0,
    val userShotsTotal: Int = 0,
    val opponentShotsTotal: Int = 0,
    val userShots: Int = 0,
    val opponentShots: Int = 0,
    val userCorners: Int = 0,
    val opponentCorners: Int = 0,
    val userFouls: Int = 0,
    val opponentFouls: Int = 0,
    val userYellowCards: Int = 0,
    val opponentYellowCards: Int = 0,
    val userPossessionTicks: Int = 1,
    val totalTicks: Int = 2,
    val ballX: Float = 0.50f,
    val ballY: Float = 0.50f,
    val userHasPossession: Boolean = true,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val speedMultiplier: Int = 2,
    val formation: Formation = Formation.F433,
    val mentality: Mentality = Mentality.BALANCED,
    val pressing: Pressing = Pressing.MEDIUM,
    val events: List<MatchEvent> = emptyList(),
    val activeStarters: List<Player> = emptyList(),
    val activeBench: List<Player> = emptyList(),
    val subsUsed: Int = 0,
    val substitutedInIds: Set<String> = emptySet(),
    val goalScorers: Map<String, Int> = emptyMap(),
    val goalScorerNames: List<String> = emptyList(),
    val assistProviders: Map<String, Int> = emptyMap(),
    val yellowCardPlayerIds: Map<String, Int> = emptyMap(),
    val newInjuries: Map<String, Int> = emptyMap(),
    val injuryWarning: String? = null,
    val lastGoalBanner: GoalBanner? = null,
    val prizeJuta: Int = 0,
    val wageBillJuta: Int = 0,
    val stadiumLevel: Int = 1,
    val sponsorId: String = SponsorTier.NONE.code,
    val wonTitle: Boolean = false,
    val cupMatch: CupMatch? = null,
    val userPens: Int = 0,
    val opponentPens: Int = 0,
    val claimedDoublePrize: Boolean = false,
    val savingResult: Boolean = false,
    val savedToCloud: Boolean = false
) {
    val userPossessionPct: Int
        get() = ((userPossessionTicks.toFloat() / totalTicks.coerceAtLeast(1)) * 100f).toInt().coerceIn(20, 80)
    val matchLabel: String
        get() = cupMatch?.roundLabel ?: "Pekan ${fixture.matchday}"
    val isKnockout: Boolean
        get() = cupMatch != null
}

class GameViewModel(
    private val repository: GameRepository,
    private val currentUserId: String
) : ViewModel() {

    val bundleState: StateFlow<UiState<CareerBundle>> = repository.observeCareerBundle(currentUserId)
        .map<CareerBundle, UiState<CareerBundle>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing career bundle", rootError)
            emit(UiState.Error(rootError.message ?: "Gagal memuat data klub."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _busy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _liveMatch = MutableStateFlow<LiveMatchState?>(null)
    val liveMatch: StateFlow<LiveMatchState?> = _liveMatch.asStateFlow()

    private var matchJob: Job? = null
    private var bannerJob: Job? = null

    fun createCareer(
        clubName: String,
        clubShort: String,
        clubColorHex: String,
        managerName: String,
        formation: Formation
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.createCareer(clubName, clubShort, clubColorHex, managerName, formation)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Selamat datang! $clubName resmi berdiri di Liga Nusantara.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal mendirikan klub.")
            }
        }
    }

    fun updateTactics(formation: Formation, mentality: Mentality, pressing: Pressing) {
        viewModelScope.launch {
            val result = repository.updateTactics(formation, mentality, pressing)
            result.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan taktik.")
            }
        }
    }

    fun updateClubIdentity(
        clubName: String,
        clubShort: String,
        clubColorHex: String,
        managerName: String,
        onSuccess: () -> Unit
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.updateClubIdentity(clubName, clubShort, clubColorHex, managerName)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Identitas klub berhasil diperbarui.")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal memperbarui klub.")
            }
        }
    }

    fun swapPlayers(first: Player, second: Player) {
        viewModelScope.launch {
            val result = repository.swapPlayers(first, second)
            result.onSuccess {
                _messages.tryEmit("Posisi ${first.name} & ${second.name} ditukar.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menukar pemain.")
            }
        }
    }

    fun buyPlayer(
        career: CareerState,
        squad: List<Player>,
        marketPlayer: MarketPlayer,
        agreedPriceJuta: Int = marketPlayer.priceJuta,
        agreedWageJuta: Int = marketPlayer.wageJuta
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.buyMarketPlayer(
                career = career,
                squad = squad,
                marketPlayer = marketPlayer,
                agreedPriceJuta = agreedPriceJuta,
                agreedWageJuta = agreedWageJuta
            )
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("${marketPlayer.name} resmi bergabung ke ${career.clubName}!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Transfer gagal.")
            }
        }
    }

    fun renewContract(
        career: CareerState,
        player: Player,
        addSeasons: Int,
        newWageJuta: Int,
        bonusJuta: Int
    ) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.renewPlayerContract(career, player, addSeasons, newWageJuta, bonusJuta)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Kontrak ${player.name} diperpanjang +$addSeasons musim! Moral meningkat.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal memperpanjang kontrak.")
            }
        }
    }

    fun sellPlayer(career: CareerState, squad: List<Player>, player: Player) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.sellPlayer(career, squad, player)
            _busy.value = false
            result.onSuccess { price ->
                _messages.tryEmit("${player.name} terjual seharga Rp ${String.format(java.util.Locale.US, "%.1f", price / 1000.0).replace('.', ',')} M!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menjual pemain.")
            }
        }
    }

    fun refreshMarket(career: CareerState, currentMarket: List<MarketPlayer>) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.refreshMarket(career, currentMarket, scoutCostJuta = 500)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Daftar pemandu bakat baru telah tiba!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyegarkan bursa transfer.")
            }
        }
    }

    fun scoutYouthAcademy(career: CareerState, currentYouth: List<YouthProspect>) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.scoutYouthAcademy(career, currentYouth, costJuta = 600)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Talenta muda baru ditemukan di akademi!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal mencari talenta muda.")
            }
        }
    }

    fun promoteYouthProspect(career: CareerState, squad: List<Player>, prospect: YouthProspect) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.promoteYouthProspect(career, squad, prospect)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("${prospect.name} resmi promosi ke skuad utama!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal mempromosikan pemain.")
            }
        }
    }

    fun releaseYouthProspect(prospect: YouthProspect) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.releaseYouthProspect(prospect)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("${prospect.name} dilepas dari akademi.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal melepas pemain muda.")
            }
        }
    }

    fun upgradeStadium(career: CareerState) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.upgradeStadium(career)
            _busy.value = false
            result.onSuccess { newLevel ->
                _messages.tryEmit("Stadion ditingkatkan ke ${stadiumInfo(newLevel).title} (Lv.$newLevel)!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal meningkatkan stadion.")
            }
        }
    }

    fun upgradeAcademy(career: CareerState) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.upgradeAcademy(career)
            _busy.value = false
            result.onSuccess { newLevel ->
                _messages.tryEmit("Akademi ditingkatkan ke ${academyInfo(newLevel).title} (Lv.$newLevel)!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal meningkatkan akademi.")
            }
        }
    }

    fun signSponsor(career: CareerState, sponsor: SponsorTier) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.signSponsor(career, sponsor)
            _busy.value = false
            result.onSuccess {
                val msg = if (sponsor == SponsorTier.NONE) "Kontrak sponsor dihentikan."
                else "Resmi bermitra dengan ${sponsor.label}!"
                _messages.tryEmit(msg)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menandatangani sponsor.")
            }
        }
    }

    fun runTraining(career: CareerState, squad: List<Player>, focus: TrainingFocus) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.runTraining(career, squad, focus)
            _busy.value = false
            result.onSuccess { msg ->
                _messages.tryEmit(msg)
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menjalankan latihan.")
            }
        }
    }

    fun saveAdsConfig(config: AdsConfig, onSuccess: () -> Unit = {}) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.saveAdsConfig(config)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Pengaturan iklan & pengumuman berhasil disimpan ke cloud!")
                onSuccess()
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan konfigurasi iklan.")
            }
        }
    }

    fun claimRewardedMatchBonus(bundle: CareerBundle) {
        val career = bundle.career ?: return
        val match = _liveMatch.value ?: return
        if (!match.isFinished || match.claimedDoublePrize || _busy.value) return
        val mult = bundle.adsConfig.rewardMultiplier.coerceIn(2, 5)
        val extraBonus = match.prizeJuta * (mult - 1)
        viewModelScope.launch {
            _busy.value = true
            val result = repository.grantRewardedMatchBonus(career, extraBonus)
            _busy.value = false
            result.onSuccess {
                _liveMatch.update { it?.copy(claimedDoublePrize = true) }
                _messages.tryEmit("Bonus iklan berhasil! +${com.example.data.formatBudget(extraBonus)} masuk ke kas klub.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal mengklaim bonus hadiah.")
            }
        }
    }

    fun claimRewardedRecovery(bundle: CareerBundle) {
        if (_busy.value) return
        val boost = bundle.adsConfig.rewardRecoveryStamina.coerceIn(5, 40)
        viewModelScope.launch {
            _busy.value = true
            val result = repository.grantRewardedRecovery(bundle.squad, boost)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Tim medis sponsor aktif! Stamina +$boost%, moral +5 & cedera -1 laga.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal memproses pemulihan tim.")
            }
        }
    }

    fun claimFreeMarketScout(career: CareerState, currentMarket: List<MarketPlayer>) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.refreshMarket(career, currentMarket, scoutCostJuta = 0)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Scouting gratis selesai! Daftar pemain baru telah tiba.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal menyegarkan bursa transfer.")
            }
        }
    }

    fun claimFreeYouthScout(career: CareerState, currentYouth: List<YouthProspect>) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.scoutYouthAcademy(career, currentYouth, costJuta = 0)
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Scout akademi gratis selesai! Talenta muda baru tersedia.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal mencari talenta muda.")
            }
        }
    }

    fun drawCupBracket(bundle: CareerBundle) {
        val career = bundle.career ?: return
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.ensureCupBracket(
                career = career,
                squad = bundle.squad,
                teams = bundle.teams,
                existingCup = bundle.cupMatches
            )
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Undian Piala Nusantara & Tantangan Asia Musim ${career.season} siap!")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal mengundi bracket piala.")
            }
        }
    }

    fun startNextSeason(bundle: CareerBundle) {
        val career = bundle.career ?: return
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.startNextSeason(
                career = career,
                squad = bundle.squad,
                teams = bundle.teams,
                oldFixtures = bundle.fixtures,
                currentMarket = bundle.market,
                oldCupMatches = bundle.cupMatches
            )
            _busy.value = false
            result.onSuccess {
                _messages.tryEmit("Musim ${career.season + 1} dimulai! Target juara liga & piala menanti.")
            }.onFailure { err ->
                _messages.tryEmit(err.localizedMessage ?: "Gagal memulai musim baru.")
            }
        }
    }

    fun startMatch(bundle: CareerBundle, fixture: Fixture) {
        val career = bundle.career ?: return
        val availableSquad = bundle.squad.filter { it.available }
        val pool = if (availableSquad.size >= 11) availableSquad else bundle.squad

        val healthyStarters = bundle.squad.filter { it.starter && it.available }.take(11)
        val unavailableStarterNames = bundle.squad.filter { it.starter && !it.available }.map { it.name }
        val chosenIds = healthyStarters.map { it.id }.toMutableSet()
        val fillers = pool.filter { it.id !in chosenIds }
            .sortedByDescending { it.rating }
            .take((11 - healthyStarters.size).coerceAtLeast(0))
        val starters = (healthyStarters + fillers).take(11)
        val starterIds = starters.map { it.id }.toSet()
        val bench = pool.filter { it.id !in starterIds }
        val wageBill = bundle.squad.sumOf { it.wageJuta }

        if (unavailableStarterNames.isNotEmpty()) {
            val preview = unavailableStarterNames.take(2).joinToString(", ")
            val suffix = if (unavailableStarterNames.size > 2) " dkk." else ""
            _messages.tryEmit("$preview$suffix absen (cedera/skorsing) & digantikan otomatis.")
        }

        matchJob?.cancel()
        bannerJob?.cancel()
        _liveMatch.value = LiveMatchState(
            fixture = fixture,
            clubName = career.clubName,
            clubShort = career.clubShort,
            clubColorHex = career.clubColorHex,
            formation = Formation.fromCode(career.formation),
            mentality = Mentality.fromCode(career.mentality),
            pressing = Pressing.fromCode(career.pressing),
            activeStarters = starters,
            activeBench = bench,
            wageBillJuta = wageBill,
            stadiumLevel = career.stadiumLevel,
            sponsorId = career.sponsorId
        )
        runMatchLoop(bundle)
    }

    fun startCupMatch(bundle: CareerBundle, cupMatch: CupMatch) {
        val career = bundle.career ?: return
        if (cupMatch.played || !cupMatch.isReady || !cupMatch.involvesUser) return
        val availableSquad = bundle.squad.filter { it.available }
        val pool = if (availableSquad.size >= 11) availableSquad else bundle.squad

        val healthyStarters = bundle.squad.filter { it.starter && it.available }.take(11)
        val chosenIds = healthyStarters.map { it.id }.toMutableSet()
        val fillers = pool.filter { it.id !in chosenIds }
            .sortedByDescending { it.rating }
            .take((11 - healthyStarters.size).coerceAtLeast(0))
        val starters = (healthyStarters + fillers).take(11)
        val starterIds = starters.map { it.id }.toSet()
        val bench = pool.filter { it.id !in starterIds }
        val wageBill = bundle.squad.sumOf { it.wageJuta } / 2

        matchJob?.cancel()
        bannerJob?.cancel()
        _liveMatch.value = LiveMatchState(
            fixture = cupMatch.toMatchFixture(),
            clubName = career.clubName,
            clubShort = career.clubShort,
            clubColorHex = career.clubColorHex,
            formation = Formation.fromCode(career.formation),
            mentality = Mentality.fromCode(career.mentality),
            pressing = Pressing.fromCode(career.pressing),
            activeStarters = starters,
            activeBench = bench,
            wageBillJuta = wageBill,
            stadiumLevel = career.stadiumLevel,
            sponsorId = career.sponsorId,
            cupMatch = cupMatch
        )
        runMatchLoop(bundle)
    }

    private fun runMatchLoop(bundle: CareerBundle) {
        matchJob?.cancel()
        matchJob = viewModelScope.launch {
            while (true) {
                val state = _liveMatch.value ?: break
                if (state.isFinished) break
                if (state.isPaused) {
                    delay(120L)
                    continue
                }
                val delayMs = when (state.speedMultiplier) {
                    1 -> 650L
                    2 -> 300L
                    else -> 100L
                }
                delay(delayMs)
                advanceOneMinute()
            }
            val finalState = _liveMatch.value
            if (finalState != null && finalState.isFinished && !finalState.savedToCloud && !finalState.savingResult) {
                if (finalState.cupMatch != null) {
                    saveCupMatchToCloud(bundle, finalState)
                } else {
                    saveMatchToCloud(bundle, finalState)
                }
            }
        }
    }

    private fun advanceOneMinute() {
        var goalToShow: GoalBanner? = null
        _liveMatch.update { current ->
            if (current == null || current.isFinished) return@update current
            val nextMin = (current.minute + 1).coerceAtMost(90)
            val step = MatchEngine.simulateMinute(
                minute = nextMin,
                starters = current.activeStarters,
                fixture = current.fixture,
                formation = current.formation,
                mentality = current.mentality,
                pressing = current.pressing,
                alreadyInjuredCount = current.newInjuries.size,
                stadiumLevel = current.stadiumLevel
            )
            val newScorers = current.goalScorers.toMutableMap()
            val newScorerNames = current.goalScorerNames.toMutableList()
            val newAssists = current.assistProviders.toMutableMap()
            val newYellows = current.yellowCardPlayerIds.toMutableMap()
            val newInjuries = current.newInjuries.toMutableMap()

            if (step.userScored && step.scorer != null) {
                newScorers[step.scorer.id] = (newScorers[step.scorer.id] ?: 0) + 1
                newScorerNames.add("${step.scorer.name.substringAfterLast(" ")} $nextMin'")
                goalToShow = GoalBanner(nextMin, step.scorer.name, isUserGoal = true)
            } else if (step.opponentScored) {
                goalToShow = GoalBanner(nextMin, current.fixture.opponentName, isUserGoal = false)
            }
            if (step.userScored && step.assister != null) {
                newAssists[step.assister.id] = (newAssists[step.assister.id] ?: 0) + 1
            }
            if (step.userYellow && step.yellowPlayer != null) {
                newYellows[step.yellowPlayer.id] = (newYellows[step.yellowPlayer.id] ?: 0) + 1
            }

            var updatedStarters = current.activeStarters
            var updatedBench = current.activeBench
            var updatedSubsUsed = current.subsUsed
            var updatedSubInIds = current.substitutedInIds
            var injuryWarning = current.injuryWarning
            val eventBuffer = mutableListOf<MatchEvent>()
            if (step.event != null) eventBuffer.add(step.event)

            if (step.injuredPlayer != null && step.injuryDuration > 0) {
                val injured = step.injuredPlayer
                newInjuries[injured.id] = step.injuryDuration
                injuryWarning = "${injured.name} cedera (${step.injuryDuration} laga)"
                val replacement = updatedBench.firstOrNull { it.available && it.position == injured.position }
                    ?: updatedBench.firstOrNull { it.available }
                if (replacement != null && updatedSubsUsed < 3) {
                    updatedStarters = updatedStarters.map {
                        if (it.id == injured.id) replacement.copy(starter = true, slotIndex = injured.slotIndex) else it
                    }
                    updatedBench = updatedBench.filter { it.id != replacement.id }
                    updatedSubsUsed += 1
                    updatedSubInIds = updatedSubInIds + replacement.id
                    eventBuffer.add(
                        0,
                        MatchEvent(
                            minute = nextMin,
                            text = "Pergantian darurat: ${replacement.name} masuk menggantikan ${injured.name} yang cedera.",
                            type = MatchEventType.SUB,
                            isUserTeam = true
                        )
                    )
                }
            }

            var newEvents = eventBuffer + current.events
            val uGoals = current.userGoals + if (step.userScored) 1 else 0
            val oGoals = current.opponentGoals + if (step.opponentScored) 1 else 0
            val finished = nextMin >= 90
            var uPens = current.userPens
            var oPens = current.opponentPens
            if (finished && current.cupMatch != null && uGoals == oGoals) {
                val (hp, ap) = MatchEngine.simulatePenaltyShootout(userAdvantage = (current.stadiumLevel - 1) * 0.015)
                uPens = hp
                oPens = ap
                val penWinner = if (hp > ap) current.clubName else current.fixture.opponentName
                newEvents = listOf(
                    MatchEvent(
                        minute = 90,
                        text = "ADU PENALTI! Skor imbang $uGoals-$oGoals. $penWinner menang adu penalti ($hp-$ap)!",
                        type = if (hp > ap) MatchEventType.GOAL else MatchEventType.FULLTIME,
                        isUserTeam = hp > ap
                    )
                ) + newEvents
            }
            val prize = if (finished) {
                if (current.cupMatch != null) {
                    val userWonCup = if (uGoals != oGoals) uGoals > oGoals else uPens > oPens
                    val base = if (userWonCup) current.cupMatch.prizeJuta else (current.cupMatch.prizeJuta / 4).coerceAtLeast(350)
                    val gate = if (current.fixture.homeMatch) stadiumGateRevenue(current.stadiumLevel) else 500
                    base + gate
                } else {
                    computeMatchPrize(uGoals, oGoals, current.fixture.homeMatch, current.stadiumLevel, current.sponsorId)
                }
            } else {
                current.prizeJuta
            }

            current.copy(
                minute = nextMin,
                userGoals = uGoals,
                opponentGoals = oGoals,
                userShotsTotal = current.userShotsTotal + if (step.userShotAttempt) 1 else 0,
                opponentShotsTotal = current.opponentShotsTotal + if (step.opponentShotAttempt) 1 else 0,
                userShots = current.userShots + if (step.userShotOnTarget) 1 else 0,
                opponentShots = current.opponentShots + if (step.opponentShotOnTarget) 1 else 0,
                userCorners = current.userCorners + if (step.userCorner) 1 else 0,
                opponentCorners = current.opponentCorners + if (step.opponentCorner) 1 else 0,
                userFouls = current.userFouls + if (step.userFoul) 1 else 0,
                opponentFouls = current.opponentFouls + if (step.opponentFoul) 1 else 0,
                userYellowCards = current.userYellowCards + if (step.userYellow) 1 else 0,
                opponentYellowCards = current.opponentYellowCards + if (step.opponentYellow) 1 else 0,
                userPossessionTicks = current.userPossessionTicks + if (step.userHasPossession) 1 else 0,
                totalTicks = current.totalTicks + 1,
                ballX = step.ballX,
                ballY = step.ballY,
                userHasPossession = step.userHasPossession,
                events = newEvents,
                activeStarters = updatedStarters,
                activeBench = updatedBench,
                subsUsed = updatedSubsUsed,
                substitutedInIds = updatedSubInIds,
                goalScorers = newScorers,
                goalScorerNames = newScorerNames,
                assistProviders = newAssists,
                yellowCardPlayerIds = newYellows,
                newInjuries = newInjuries,
                injuryWarning = injuryWarning,
                lastGoalBanner = goalToShow ?: current.lastGoalBanner,
                isFinished = finished,
                userPens = uPens,
                opponentPens = oPens,
                prizeJuta = prize
            )
        }
        if (goalToShow != null) {
            triggerGoalBannerAutoDismiss()
        }
    }

    private fun triggerGoalBannerAutoDismiss() {
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(2200L)
            _liveMatch.update { it?.copy(lastGoalBanner = null) }
        }
    }

    fun dismissGoalBanner() {
        bannerJob?.cancel()
        _liveMatch.update { it?.copy(lastGoalBanner = null) }
    }

    fun toggleMatchPause() {
        _liveMatch.update { it?.copy(isPaused = !it.isPaused) }
    }

    fun cycleMatchSpeed() {
        _liveMatch.update { current ->
            if (current == null) return@update null
            val next = when (current.speedMultiplier) {
                1 -> 2
                2 -> 4
                else -> 1
            }
            current.copy(speedMultiplier = next)
        }
    }

    fun changeLiveFormation(formation: Formation) {
        _liveMatch.update { current ->
            if (current == null || current.isFinished || current.formation == formation) return@update current
            val mod = formation.tacticalModifier()
            val event = MatchEvent(
                minute = current.minute,
                text = "Ubah formasi ke ${formation.code} (${mod.summary}).",
                type = MatchEventType.TACTIC,
                isUserTeam = true
            )
            current.copy(formation = formation, events = listOf(event) + current.events)
        }
    }

    fun changeLiveMentality(mentality: Mentality) {
        _liveMatch.update { current ->
            if (current == null || current.isFinished || current.mentality == mentality) return@update current
            val event = MatchEvent(
                minute = current.minute,
                text = "Instruksi taktik: beralih ke gaya bermain ${mentality.label}.",
                type = MatchEventType.TACTIC,
                isUserTeam = true
            )
            current.copy(mentality = mentality, events = listOf(event) + current.events)
        }
    }

    fun changeLivePressing(pressing: Pressing) {
        _liveMatch.update { current ->
            if (current == null || current.isFinished || current.pressing == pressing) return@update current
            val event = MatchEvent(
                minute = current.minute,
                text = "Instruksi pressing: ubah intensitas ke ${pressing.label}.",
                type = MatchEventType.TACTIC,
                isUserTeam = true
            )
            current.copy(pressing = pressing, events = listOf(event) + current.events)
        }
    }

    fun makeSubstitution(outPlayer: Player, inPlayer: Player) {
        _liveMatch.update { current ->
            if (current == null || current.isFinished || current.subsUsed >= 3) return@update current
            val newStarters = current.activeStarters.map {
                if (it.id == outPlayer.id) inPlayer.copy(starter = true, slotIndex = outPlayer.slotIndex) else it
            }
            val newBench = current.activeBench.filter { it.id != inPlayer.id }
            val event = MatchEvent(
                minute = current.minute,
                text = "Pergantian pemain: ${inPlayer.name} masuk menggantikan ${outPlayer.name}.",
                type = MatchEventType.SUB,
                isUserTeam = true
            )
            current.copy(
                activeStarters = newStarters,
                activeBench = newBench,
                subsUsed = current.subsUsed + 1,
                substitutedInIds = current.substitutedInIds + inPlayer.id,
                events = listOf(event) + current.events
            )
        }
    }

    fun skipToFullTime(bundle: CareerBundle) {
        matchJob?.cancel()
        bannerJob?.cancel()
        val current = _liveMatch.value ?: return
        if (current.isFinished) return
        var working = current.copy(lastGoalBanner = null)
        while (working.minute < 90) {
            val nextMin = working.minute + 1
            val step = MatchEngine.simulateMinute(
                minute = nextMin,
                starters = working.activeStarters,
                fixture = working.fixture,
                formation = working.formation,
                mentality = working.mentality,
                pressing = working.pressing,
                alreadyInjuredCount = working.newInjuries.size,
                stadiumLevel = working.stadiumLevel
            )
            val newScorers = working.goalScorers.toMutableMap()
            val newScorerNames = working.goalScorerNames.toMutableList()
            val newAssists = working.assistProviders.toMutableMap()
            val newYellows = working.yellowCardPlayerIds.toMutableMap()
            val newInjuries = working.newInjuries.toMutableMap()
            if (step.userScored && step.scorer != null) {
                newScorers[step.scorer.id] = (newScorers[step.scorer.id] ?: 0) + 1
                newScorerNames.add("${step.scorer.name.substringAfterLast(" ")} $nextMin'")
            }
            if (step.userScored && step.assister != null) {
                newAssists[step.assister.id] = (newAssists[step.assister.id] ?: 0) + 1
            }
            if (step.userYellow && step.yellowPlayer != null) {
                newYellows[step.yellowPlayer.id] = (newYellows[step.yellowPlayer.id] ?: 0) + 1
            }
            var updatedStarters = working.activeStarters
            var updatedBench = working.activeBench
            var updatedSubsUsed = working.subsUsed
            var updatedSubInIds = working.substitutedInIds
            var injuryWarning = working.injuryWarning
            val eventBuffer = mutableListOf<MatchEvent>()
            if (step.event != null) eventBuffer.add(step.event)
            if (step.injuredPlayer != null && step.injuryDuration > 0) {
                val injured = step.injuredPlayer
                newInjuries[injured.id] = step.injuryDuration
                injuryWarning = "${injured.name} cedera (${step.injuryDuration} laga)"
                val replacement = updatedBench.firstOrNull { it.available && it.position == injured.position }
                    ?: updatedBench.firstOrNull { it.available }
                if (replacement != null && updatedSubsUsed < 3) {
                    updatedStarters = updatedStarters.map {
                        if (it.id == injured.id) replacement.copy(starter = true, slotIndex = injured.slotIndex) else it
                    }
                    updatedBench = updatedBench.filter { it.id != replacement.id }
                    updatedSubsUsed += 1
                    updatedSubInIds = updatedSubInIds + replacement.id
                    eventBuffer.add(
                        0,
                        MatchEvent(
                            minute = nextMin,
                            text = "Pergantian darurat: ${replacement.name} masuk menggantikan ${injured.name} yang cedera.",
                            type = MatchEventType.SUB,
                            isUserTeam = true
                        )
                    )
                }
            }
            val newEvents = eventBuffer + working.events
            val uGoals = working.userGoals + if (step.userScored) 1 else 0
            val oGoals = working.opponentGoals + if (step.opponentScored) 1 else 0
            working = working.copy(
                minute = nextMin,
                userGoals = uGoals,
                opponentGoals = oGoals,
                userShotsTotal = working.userShotsTotal + if (step.userShotAttempt) 1 else 0,
                opponentShotsTotal = working.opponentShotsTotal + if (step.opponentShotAttempt) 1 else 0,
                userShots = working.userShots + if (step.userShotOnTarget) 1 else 0,
                opponentShots = working.opponentShots + if (step.opponentShotOnTarget) 1 else 0,
                userCorners = working.userCorners + if (step.userCorner) 1 else 0,
                opponentCorners = working.opponentCorners + if (step.opponentCorner) 1 else 0,
                userFouls = working.userFouls + if (step.userFoul) 1 else 0,
                opponentFouls = working.opponentFouls + if (step.opponentFoul) 1 else 0,
                userYellowCards = working.userYellowCards + if (step.userYellow) 1 else 0,
                opponentYellowCards = working.opponentYellowCards + if (step.opponentYellow) 1 else 0,
                userPossessionTicks = working.userPossessionTicks + if (step.userHasPossession) 1 else 0,
                totalTicks = working.totalTicks + 1,
                ballX = step.ballX,
                ballY = step.ballY,
                userHasPossession = step.userHasPossession,
                events = newEvents,
                activeStarters = updatedStarters,
                activeBench = updatedBench,
                subsUsed = updatedSubsUsed,
                substitutedInIds = updatedSubInIds,
                goalScorers = newScorers,
                goalScorerNames = newScorerNames,
                assistProviders = newAssists,
                yellowCardPlayerIds = newYellows,
                newInjuries = newInjuries,
                injuryWarning = injuryWarning,
                isFinished = nextMin >= 90
            )
        }
        var finalEvents = working.events
        var uPens = working.userPens
        var oPens = working.opponentPens
        if (working.cupMatch != null && working.userGoals == working.opponentGoals) {
            val (hp, ap) = MatchEngine.simulatePenaltyShootout(userAdvantage = (working.stadiumLevel - 1) * 0.015)
            uPens = hp
            oPens = ap
            val penWinner = if (hp > ap) working.clubName else working.fixture.opponentName
            finalEvents = listOf(
                MatchEvent(
                    minute = 90,
                    text = "ADU PENALTI! Skor imbang ${working.userGoals}-${working.opponentGoals}. $penWinner menang adu penalti ($hp-$ap)!",
                    type = if (hp > ap) MatchEventType.GOAL else MatchEventType.FULLTIME,
                    isUserTeam = hp > ap
                )
            ) + finalEvents
        }
        val finalPrize = if (working.cupMatch != null) {
            val userWonCup = if (working.userGoals != working.opponentGoals) working.userGoals > working.opponentGoals else uPens > oPens
            val base = if (userWonCup) working.cupMatch.prizeJuta else (working.cupMatch.prizeJuta / 4).coerceAtLeast(350)
            val gate = if (working.fixture.homeMatch) stadiumGateRevenue(working.stadiumLevel) else 500
            base + gate
        } else {
            computeMatchPrize(
                working.userGoals,
                working.opponentGoals,
                working.fixture.homeMatch,
                working.stadiumLevel,
                working.sponsorId
            )
        }
        working = working.copy(
            isPaused = false,
            isFinished = true,
            events = finalEvents,
            userPens = uPens,
            opponentPens = oPens,
            prizeJuta = finalPrize
        )
        _liveMatch.value = working
        viewModelScope.launch {
            if (working.cupMatch != null) {
                saveCupMatchToCloud(bundle, working)
            } else {
                saveMatchToCloud(bundle, working)
            }
        }
    }

    private suspend fun saveCupMatchToCloud(bundle: CareerBundle, state: LiveMatchState) {
        val career = bundle.career ?: return
        val cup = state.cupMatch ?: return
        _liveMatch.update { it?.copy(savingResult = true) }
        val gatePrize = if (state.fixture.homeMatch) stadiumGateRevenue(state.stadiumLevel) else 500
        val result = repository.commitCupMatchResult(
            career = career,
            squad = bundle.squad,
            allCupMatches = bundle.cupMatches,
            playedMatch = cup,
            userGoals = state.userGoals,
            opponentGoals = state.opponentGoals,
            userPens = state.userPens,
            opponentPens = state.opponentPens,
            goalScorers = state.goalScorers,
            assistProviders = state.assistProviders,
            yellowCardPlayerIds = state.yellowCardPlayerIds,
            newInjuries = state.newInjuries,
            staminaCost = state.pressing.staminaDrain,
            prizeJuta = gatePrize,
            wageBillJuta = bundle.squad.sumOf { it.wageJuta },
            activeFormation = state.formation,
            activeMentality = state.mentality,
            activePressing = state.pressing,
            substitutedInIds = state.substitutedInIds
        )
        result.onSuccess { outcome ->
            _liveMatch.update {
                it?.copy(savingResult = false, savedToCloud = true, wonTitle = outcome.wonCupTrophy)
            }
            when {
                outcome.wonCupTrophy && cup.competition == "SUPERCUP" ->
                    _messages.tryEmit("SEJARAH! ${career.clubName} menjuarai Tantangan Asia!")
                outcome.wonCupTrophy ->
                    _messages.tryEmit("LUAR BIASA! ${career.clubName} menjuarai Piala Nusantara!")
                outcome.userWon ->
                    _messages.tryEmit("Lolos ke babak berikutnya di ${cup.roundLabel}!")
                else ->
                    _messages.tryEmit("${career.clubName} terhenti oleh ${outcome.winnerName}.")
            }
        }.onFailure { err ->
            _liveMatch.update { it?.copy(savingResult = false) }
            _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan hasil piala.")
        }
    }

    private suspend fun saveMatchToCloud(bundle: CareerBundle, state: LiveMatchState) {
        val career = bundle.career ?: return
        _liveMatch.update { it?.copy(savingResult = true) }
        val boosted = if (state.userGoals > state.opponentGoals && state.goalScorers.isNotEmpty()) {
            setOf(state.goalScorers.keys.first())
        } else {
            emptySet()
        }
        val wageBill = bundle.squad.sumOf { it.wageJuta }
        val summary = MatchSummaryResult(
            fixtureId = state.fixture.id,
            userGoals = state.userGoals,
            opponentGoals = state.opponentGoals,
            goalScorers = state.goalScorers,
            assistProviders = state.assistProviders,
            yellowCardPlayerIds = state.yellowCardPlayerIds,
            newInjuries = state.newInjuries,
            staminaCost = state.pressing.staminaDrain,
            prizeJuta = state.prizeJuta,
            wageBillJuta = wageBill,
            playerRatingsBoost = boosted
        )
        val result = repository.commitMatchResult(
            career = career,
            squad = bundle.squad,
            teams = bundle.teams,
            fixture = state.fixture,
            summary = summary,
            currentMarket = bundle.market,
            activeFormation = state.formation,
            activeMentality = state.mentality,
            activePressing = state.pressing,
            substitutedInIds = state.substitutedInIds
        )
        result.onSuccess { outcome ->
            _liveMatch.update {
                it?.copy(savingResult = false, savedToCloud = true, wonTitle = outcome.wonTitle)
            }
            when {
                outcome.wonTitle -> _messages.tryEmit("LUAR BIASA! ${career.clubName} menjuarai Liga Nusantara!")
                outcome.newInjuries.isNotEmpty() -> _messages.tryEmit("Laporan medis: ${outcome.newInjuries.joinToString(", ")} cedera.")
                outcome.newSuspensions.isNotEmpty() -> _messages.tryEmit("Akumulasi kartu: ${outcome.newSuspensions.joinToString(", ")} absen 1 laga.")
            }
        }.onFailure { err ->
            _liveMatch.update { it?.copy(savingResult = false) }
            _messages.tryEmit(err.localizedMessage ?: "Gagal menyimpan hasil pertandingan.")
        }
    }

    fun closeLiveMatch() {
        matchJob?.cancel()
        bannerJob?.cancel()
        _liveMatch.value = null
    }

    private fun computeMatchPrize(
        userGoals: Int,
        opponentGoals: Int,
        homeMatch: Boolean,
        stadiumLevel: Int,
        sponsorId: String
    ): Int {
        val gate = if (homeMatch) stadiumGateRevenue(stadiumLevel) else 350
        val bonus = when {
            userGoals > opponentGoals -> 1800
            userGoals == opponentGoals -> 900
            else -> 300
        }
        val sponsor = SponsorTier.fromCode(sponsorId)
        val sponsorPay = sponsor.weeklyIncomeJuta + if (userGoals > opponentGoals) sponsor.winBonusJuta else 0
        return gate + bonus + sponsorPay
    }

    override fun onCleared() {
        super.onCleared()
        matchJob?.cancel()
        bannerJob?.cancel()
    }

    private companion object {
        const val TAG = "GameViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
