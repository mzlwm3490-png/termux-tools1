package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.GameRecord
import com.example.data.GameRepository
import com.example.logic.TirbGameLogic
import com.example.model.Card
import com.example.model.GamePhase
import com.example.model.GameUIState
import com.example.model.Player
import com.example.model.Rank
import com.example.model.Suit
import com.example.model.TrickPlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TirbViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: GameRepository
    val historyList: StateFlow<List<GameRecord>>

    private val _uiState = MutableStateFlow(GameUIState())
    val uiState: StateFlow<GameUIState> = _uiState.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        repository = GameRepository(db.gameHistoryDao())
        historyList = repository.allRecords.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
        startNewTournament()
    }

    /**
     * بدء بطولة / مباراة جديدة كلياً وتصفير الكروت الحمر والسود
     */
    fun startNewTournament() {
        startRound(dealerId = 0, preserveCards = false)
    }

    /**
     * الانتقال إلى الجولة التالية مع الحفاظ على الكروت الحمر والسود وتدوير الموزع
     */
    fun startNextRound() {
        val currentDealer = _uiState.value.dealerPlayerId
        val nextDealer = (currentDealer + 1) % 5
        startRound(dealerId = nextDealer, preserveCards = true)
    }

    /**
     * دالة بدء جولة جديدة (تُستخدم من زر اللعب مجدداً)
     */
    fun startNewGame() {
        if (_uiState.value.isMatchOver) {
            startNewTournament()
        } else {
            startNextRound()
        }
    }

    /**
     * بدء جولة وتوزيع الأوراق (35 للاعبين + 5 في الميدان + 14 احتياط)
     */
    private fun startRound(dealerId: Int, preserveCards: Boolean) {
        viewModelScope.launch {
            val fullDeck = TirbGameLogic.createDeck().shuffled()
            val basePlayers = if (preserveCards && _uiState.value.players.isNotEmpty()) {
                _uiState.value.players
            } else {
                TirbGameLogic.createInitialPlayers()
            }

            val players = basePlayers.toMutableList()

            // توزيع 7 أوراق لكل لاعب (35 ورقة)
            var cardIndex = 0
            for (p in players.indices) {
                val hand = fullDeck.subList(cardIndex, cardIndex + 7)
                val isExempt = players[p].isExemptFromAuction
                players[p] = players[p].copy(
                    hand = TirbGameLogic.sortHand(hand),
                    pointsWon = 0,
                    tricksWon = 0,
                    hasPassedAuction = isExempt, // اللاعب الفائز بكرتين حمر يخرج من طور الشراء
                    currentBid = 0
                )
                cardIndex += 7
            }

            // 5 أوراق مكشوفة في الميدان
            val field = fullDeck.subList(cardIndex, cardIndex + 5)
            cardIndex += 5

            // من يبدأ اللعبة والمزاد هو أول شخص بعد الموزع
            var starterId = (dealerId + 1) % 5
            // إذا كان خارج طور الشراء، ننتقل لأول لاعب نشط في المزاد
            val anyActive = players.any { !it.isExemptFromAuction }
            if (anyActive) {
                while (players.find { it.id == starterId }?.isExemptFromAuction == true) {
                    starterId = (starterId + 1) % 5
                }
            }

            val dealerName = players.find { it.id == dealerId }?.name ?: "الموزع"
            val starterName = players.find { it.id == starterId }?.name ?: "البادئ"
            val roundNum = if (preserveCards) _uiState.value.matchRoundNumber + 1 else 1

            val exemptNotice = players.filter { it.isExemptFromAuction }.map { it.name }
            val exemptText = if (exemptNotice.isNotEmpty()) {
                " (خارج طور الشراء لفوزهم بكرتين حمر: ${exemptNotice.joinToString()})"
            } else ""

            _uiState.value = GameUIState(
                phase = GamePhase.INITIAL_DEAL,
                players = players,
                dealerPlayerId = dealerId,
                matchRoundNumber = roundNum,
                isMatchOver = false,
                matchLoserPlayerId = null,
                roundRedCardAwardedPlayerId = null,
                roundBlackCardAwardedPlayerId = null,
                fieldCards = field,
                unassignedFieldCards = field,
                fieldAssignments = emptyMap(),
                currentTurnPlayerId = starterId,
                starterPlayerId = starterId,
                buyerId = null,
                winningBid = 100,
                currentAuctionBid = 100,
                highestBidderId = null,
                trumpSuit = null,
                currentRound = 1,
                currentTrickCards = emptyList(),
                leadingSuit = null,
                gameLog = listOf(
                    "الجولة $roundNum: الموزع هو $dealerName 🎴، وسيبدأ المزاد $starterName.$exemptText",
                    "تم توزيع 7 أوراق لكل لاعب و5 أوراق غير مكشوفة في الميدان. تفقد أوراقك جيداً ثم اضغط لبدء المزاد."
                )
            )
        }
    }

    /**
     * بدء مرحلة المزاد بعد أن يفحص اللاعب أوراقه
     */
    fun startAuction() {
        val state = _uiState.value
        if (state.phase != GamePhase.INITIAL_DEAL) return
        val starterName = state.players.find { it.id == state.currentTurnPlayerId }?.name ?: "اللاعب"
        _uiState.value = state.copy(
            phase = GamePhase.AUCTION,
            gameLog = state.gameLog + "بدأ المزاد! السعر الافتتاحي 100 نقطة. دور $starterName..."
        )
        checkAuctionTurn()
    }

    /**
     * مزايدة اللاعب البشري
     */
    fun humanBid(amount: Int) {
        val state = _uiState.value
        if (state.phase != GamePhase.AUCTION || state.currentTurnPlayerId != 0) return

        val bid = amount.coerceIn(state.currentAuctionBid + 1, 187)
        val updatedPlayers = state.players.map {
            if (it.id == 0) it.copy(currentBid = bid) else it
        }

        val newLog = state.gameLog + "أنت رفعت المزاد إلى $bid نقطة."

        if (bid >= 187) {
            // وصول السقف (187) -> فوز مباشر بالمزاد
            _uiState.update {
                it.copy(
                    players = updatedPlayers,
                    currentAuctionBid = 187,
                    winningBid = 187,
                    highestBidderId = 0,
                    buyerId = 0,
                    gameLog = newLog + "وصل المزاد إلى السقف (187)! أنت فزت بالمزاد وأصبحت المشتري."
                )
            }
            proceedToFieldDistribution()
            return
        }

        _uiState.update {
            it.copy(
                players = updatedPlayers,
                currentAuctionBid = bid,
                highestBidderId = 0,
                gameLog = newLog
            )
        }

        advanceAuctionTurn()
    }

    /**
     * باص اللاعب البشري
     */
    fun humanPass() {
        val state = _uiState.value
        if (state.phase != GamePhase.AUCTION || state.currentTurnPlayerId != 0) return

        val updatedPlayers = state.players.map {
            if (it.id == 0) it.copy(hasPassedAuction = true) else it
        }

        _uiState.update {
            it.copy(
                players = updatedPlayers,
                gameLog = it.gameLog + "أنت أعلنت: باص."
            )
        }

        advanceAuctionTurn()
    }

    private fun advanceAuctionTurn() {
        val state = _uiState.value
        val activePlayers = state.players.filter { !it.hasPassedAuction }

        // إذا بقي لاعب واحد فقط لم يقل باص، ومعه أعلى مزايدة
        if (activePlayers.size == 1 && state.highestBidderId != null) {
            val winner = activePlayers.first()
            _uiState.update {
                it.copy(
                    buyerId = winner.id,
                    winningBid = state.currentAuctionBid,
                    gameLog = it.gameLog + "فاز ${winner.name} بالمزاد بسعر ${state.currentAuctionBid} نقطة وأصبح المشتري!"
                )
            }
            proceedToFieldDistribution()
            return
        }

        // إذا قال الجميع باص في البداية
        if (activePlayers.isEmpty()) {
            val eligible = state.players.filter { !it.isExemptFromAuction }
            val winner = eligible.firstOrNull() ?: state.players.first()
            _uiState.update {
                it.copy(
                    buyerId = winner.id,
                    winningBid = 100,
                    gameLog = it.gameLog + "الجميع باص! رسا المزاد على ${winner.name} بسعر 100 نقطة."
                )
            }
            proceedToFieldDistribution()
            return
        }

        // الانتقال للاعب التالي النشط
        var nextId = (state.currentTurnPlayerId + 1) % 5
        while (state.players.find { it.id == nextId }?.hasPassedAuction == true) {
            nextId = (nextId + 1) % 5
        }

        _uiState.update { it.copy(currentTurnPlayerId = nextId) }
        checkAuctionTurn()
    }

    private fun checkAuctionTurn() {
        val state = _uiState.value
        if (state.phase != GamePhase.AUCTION) return

        val currentP = state.players.find { it.id == state.currentTurnPlayerId } ?: return
        if (!currentP.isHuman && !currentP.hasPassedAuction) {
            // دور الذكاء الاصطناعي للمزايدة
            viewModelScope.launch {
                _uiState.update { it.copy(isAiThinking = true) }
                delay(700)

                val aiBid = TirbGameLogic.calculateAiBid(
                    hand = currentP.hand,
                    fieldCards = state.fieldCards,
                    currentBid = state.currentAuctionBid
                )

                if (aiBid != null && aiBid > state.currentAuctionBid) {
                    val cappedBid = aiBid.coerceAtMost(187)
                    val updatedPlayers = _uiState.value.players.map {
                        if (it.id == currentP.id) it.copy(currentBid = cappedBid) else it
                    }

                    if (cappedBid >= 187) {
                        _uiState.update {
                            it.copy(
                                isAiThinking = false,
                                players = updatedPlayers,
                                currentAuctionBid = 187,
                                winningBid = 187,
                                highestBidderId = currentP.id,
                                buyerId = currentP.id,
                                gameLog = it.gameLog + "${currentP.name} رفع المزاد إلى السقف (187) وفاز بالمزاد!"
                            )
                        }
                        proceedToFieldDistribution()
                    } else {
                        _uiState.update {
                            it.copy(
                                isAiThinking = false,
                                players = updatedPlayers,
                                currentAuctionBid = cappedBid,
                                highestBidderId = currentP.id,
                                gameLog = it.gameLog + "${currentP.name} رفع المزاد إلى $cappedBid نقطة."
                            )
                        }
                        advanceAuctionTurn()
                    }
                } else {
                    // الذكاء قال باص
                    val updatedPlayers = _uiState.value.players.map {
                        if (it.id == currentP.id) it.copy(hasPassedAuction = true) else it
                    }
                    _uiState.update {
                        it.copy(
                            isAiThinking = false,
                            players = updatedPlayers,
                            gameLog = it.gameLog + "${currentP.name}: باص."
                        )
                    }
                    advanceAuctionTurn()
                }
            }
        }
    }

    /**
     * الانتقال لمرحلة أخذ الميدان والتوزيع الفوري
     * يأخذ المشتري الـ 5 ورق من الميدان لتنضم إلى أوراقه الـ 7 (مجموع 12 ورقة).
     * ويختار بحرية توزيع أي 5 أوراق من بين الـ 12 ورقة (ورقة لكل لاعب بما فيهم نفسه)،
     * أو يوزع 4 أوراق للخصوم ويحتفظ بـ 8 أوراق لنفسه.
     */
    private fun proceedToFieldDistribution() {
        val buyerId = _uiState.value.buyerId ?: 0
        val buyer = _uiState.value.players.find { it.id == buyerId }
        val buyerCombined = TirbGameLogic.sortHand((buyer?.hand ?: emptyList()) + _uiState.value.fieldCards)

        _uiState.update {
            it.copy(
                phase = GamePhase.FIELD_DISTRIBUTION,
                unassignedFieldCards = buyerCombined,
                fieldAssignments = emptyMap(),
                selectedCardForDistribution = null,
                gameLog = it.gameLog + "أخذ ${buyer?.name} الـ5 أوراق من الميدان لتنضم ليده (12 ورقة)، وله كامل الحرية في اختيار ما يوزعه للاعبين."
            )
        }

        if (buyer?.isHuman == false) {
            // توزيع الذكاء الاصطناعي التلقائي
            viewModelScope.launch {
                _uiState.update { it.copy(isAiThinking = true) }
                delay(1200)

                val otherIds = _uiState.value.players.map { it.id }.filter { it != buyerId }
                val assignments = TirbGameLogic.aiDistributeFieldCards(
                    aiPlayerId = buyerId,
                    buyerCombinedHand = buyerCombined,
                    otherPlayerIds = otherIds,
                    trumpSuit = null
                )

                applyFieldDistribution(assignments)
            }
        }
    }

    /**
     * اختيار ورقة للتوزيع من قبل اللاعب البشري (من بين أوراقه الـ 12)
     */
    fun selectCardForDistribution(card: Card) {
        _uiState.update {
            if (it.selectedCardForDistribution?.id == card.id) {
                it.copy(selectedCardForDistribution = null)
            } else {
                it.copy(selectedCardForDistribution = card)
            }
        }
    }

    /**
     * تخصيص ورقة للاعب معين في مرحلة التوزيع
     */
    fun assignSelectedCardToPlayer(targetPlayerId: Int) {
        val state = _uiState.value
        val card = state.selectedCardForDistribution ?: return
        val buyerId = state.buyerId ?: 0
        val buyer = state.players.find { it.id == buyerId }
        val buyerAllCards = TirbGameLogic.sortHand((buyer?.hand ?: emptyList()) + state.fieldCards)

        // لا يمكن تخصيص أكثر من ورقة لنفس اللاعب
        val newAssignments = state.fieldAssignments.toMutableMap()

        // إذا كانت الورقة مخصصة مسبقاً للاعب آخر، يتم فك تخصيصها
        val previousOwner = newAssignments.entries.find { it.value.id == card.id }?.key
        if (previousOwner != null) {
            newAssignments.remove(previousOwner)
        }

        // وضع الورقة للاعب المحدد
        newAssignments[targetPlayerId] = card

        val unassigned = buyerAllCards.filter { c -> newAssignments.values.none { it.id == c.id } }

        _uiState.update {
            it.copy(
                fieldAssignments = newAssignments,
                unassignedFieldCards = unassigned,
                selectedCardForDistribution = null
            )
        }
    }

    /**
     * إلغاء تخصيص ورقة لاعب
     */
    fun unassignPlayerCard(targetPlayerId: Int) {
        val state = _uiState.value
        val buyerId = state.buyerId ?: 0
        val buyer = state.players.find { it.id == buyerId }
        val buyerAllCards = TirbGameLogic.sortHand((buyer?.hand ?: emptyList()) + state.fieldCards)

        val newAssignments = state.fieldAssignments.toMutableMap()
        val card = newAssignments.remove(targetPlayerId) ?: return
        val unassigned = buyerAllCards.filter { c -> newAssignments.values.none { it.id == c.id } }

        _uiState.update {
            it.copy(
                fieldAssignments = newAssignments,
                unassignedFieldCards = unassigned
            )
        }
    }

    /**
     * تأكيد التوزيع الفوري من قبل اللاعب البشري
     */
    fun confirmHumanDistribution() {
        val state = _uiState.value
        if (state.fieldAssignments.size != 5) return
        applyFieldDistribution(state.fieldAssignments)
    }

    private fun applyFieldDistribution(assignments: Map<Int, Card>) {
        val state = _uiState.value
        val buyerId = state.buyerId ?: 0
        val buyer = state.players.find { it.id == buyerId }
        val buyerAllCards = (buyer?.hand ?: emptyList()) + state.fieldCards

        val updatedPlayers = state.players.map { player ->
            if (player.id == buyerId) {
                // الأوراق الـ 4 الموزعة للخصوم يتم استبعادها من يد المشتري ليتبقى معه بالضبط 8 أوراق
                val givenToOthers = assignments.filter { it.key != buyerId }.values.map { it.id }
                val remainingBuyerCards = buyerAllCards.filter { it.id !in givenToOthers }
                player.copy(hand = TirbGameLogic.sortHand(remainingBuyerCards, state.trumpSuit))
            } else {
                // كل خصم ينال الورقة المخصصة له من المشتري فيصبح معه 8 أوراق
                val extraCard = assignments[player.id]
                val newHand = if (extraCard != null) {
                    TirbGameLogic.sortHand(player.hand + extraCard, state.trumpSuit)
                } else {
                    player.hand
                }
                player.copy(hand = newHand)
            }
        }

        _uiState.update {
            it.copy(
                isAiThinking = false,
                players = updatedPlayers,
                phase = GamePhase.DECLARE_TRUMP,
                gameLog = it.gameLog + "اكتمل توزيع أوراق الميدان. يملك كل لاعب الآن 8 أوراق!",
                selectedCardForDistribution = null
            )
        }

        // إذا كان المشتري ذكاء اصطناعي، يختار نوع الترب فوراً
        val updatedBuyer = updatedPlayers.find { it.id == state.buyerId }
        if (updatedBuyer?.isHuman == false) {
            viewModelScope.launch {
                _uiState.update { it.copy(isAiThinking = true) }
                delay(1000)
                val chosenSuit = TirbGameLogic.chooseBestTrumpSuit(updatedBuyer.hand)
                declareTrump(chosenSuit)
            }
        }
    }

    /**
     * التصريح بنوع الترب من قبل المشتري
     */
    fun declareTrump(suit: Suit) {
        val state = _uiState.value
        val buyer = state.buyer ?: state.players.first()

        // إعادة ترتيب أيادي اللاعبين لإبراز الترب
        val updatedPlayers = state.players.map {
            it.copy(hand = TirbGameLogic.sortHand(it.hand, suit))
        }

        _uiState.update {
            it.copy(
                isAiThinking = false,
                trumpSuit = suit,
                players = updatedPlayers,
                phase = GamePhase.TRICK_PLAYING,
                currentRound = 1,
                currentTurnPlayerId = buyer.id, // المشتري يبدأ الجولة الأولى دائماً
                starterPlayerId = buyer.id,
                gameLog = it.gameLog + "صرّح المشتري (${buyer.name}): تربي ${suit.arabicName} ${suit.symbol}! بدأت الجولة الأولى (1 من 8)."
            )
        }

        checkTrickTurn()
    }

    /**
     * لعب ورقة من قبل اللاعب البشري
     */
    fun playHumanCard(card: Card) {
        val state = _uiState.value
        if (state.phase != GamePhase.TRICK_PLAYING) return
        if (state.currentTurnPlayerId != 0) return

        val human = state.players.find { it.id == 0 } ?: return

        // فحص الإلزام
        if (!TirbGameLogic.isCardPlayable(card, human.hand, state.leadingSuit)) {
            return
        }

        executeCardPlay(human, card)
    }

    private fun executeCardPlay(player: Player, card: Card) {
        val state = _uiState.value
        val isFirstCard = state.currentTrickCards.isEmpty()
        val newLeadingSuit = if (isFirstCard) card.suit else state.leadingSuit

        val newHand = player.hand.filter { it.id != card.id }
        val updatedPlayers = state.players.map {
            if (it.id == player.id) it.copy(hand = newHand) else it
        }

        val play = TrickPlay(playerId = player.id, playerName = player.name, card = card)
        val newPlays = state.currentTrickCards + play

        _uiState.update {
            it.copy(
                players = updatedPlayers,
                currentTrickCards = newPlays,
                leadingSuit = newLeadingSuit,
                gameLog = it.gameLog + "${player.name} لعب: ${card.displayTitleArabic}"
            )
        }

        if (newPlays.size == 5) {
            // اكتملت الجولة الحالية (5 لاعبين لعبوا)
            resolveCurrentTrick(newPlays)
        } else {
            // انتقال الدور للاعب التالي باتجاه عقارب الساعة
            val nextPlayerId = (state.currentTurnPlayerId + 1) % 5
            _uiState.update { it.copy(currentTurnPlayerId = nextPlayerId) }
            checkTrickTurn()
        }
    }

    private fun checkTrickTurn() {
        val state = _uiState.value
        if (state.phase != GamePhase.TRICK_PLAYING) return

        val currentP = state.players.find { it.id == state.currentTurnPlayerId } ?: return
        if (!currentP.isHuman) {
            viewModelScope.launch {
                _uiState.update { it.copy(isAiThinking = true) }
                delay(800)

                val cardToPlay = TirbGameLogic.chooseAiCardToPlay(
                    hand = currentP.hand,
                    leadingSuit = state.leadingSuit,
                    trumpSuit = state.trumpSuit ?: Suit.CLUBS,
                    isBuyer = currentP.id == state.buyerId,
                    currentPlays = state.currentTrickCards
                )

                _uiState.update { it.copy(isAiThinking = false) }
                executeCardPlay(currentP, cardToPlay)
            }
        }
    }

    /**
     * حسم نتيجة الجولة (الشولة) بعد اكتمال الـ 5 أوراق
     */
    private fun resolveCurrentTrick(plays: List<TrickPlay>) {
        val state = _uiState.value
        val leadingSuit = state.leadingSuit ?: Suit.CLUBS
        val trumpSuit = state.trumpSuit ?: Suit.CLUBS

        val winningPlay = TirbGameLogic.determineTrickWinner(plays, leadingSuit, trumpSuit)
        val trickPoints = plays.sumOf { it.card.points }

        val updatedPlayers = state.players.map {
            if (it.id == winningPlay.playerId) {
                it.copy(
                    pointsWon = it.pointsWon + trickPoints,
                    tricksWon = it.tricksWon + 1
                )
            } else {
                it
            }
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    players = updatedPlayers,
                    lastTrickWinnerId = winningPlay.playerId,
                    lastTrickPoints = trickPoints,
                    showLastTrickSummary = true,
                    gameLog = it.gameLog + "فاز ${winningPlay.playerName} بالجولة (${state.currentRound}/8) وحصل على $trickPoints نقطة."
                )
            }

            delay(2000)

            if (state.currentRound >= 8) {
                // انتهاء الـ 8 جولات -> فحص القاعدة الذهبية
                concludeGame(updatedPlayers)
            } else {
                // الانتقال للجولة التالية
                _uiState.update {
                    it.copy(
                        currentRound = it.currentRound + 1,
                        currentTrickCards = emptyList(),
                        leadingSuit = null,
                        showLastTrickSummary = false,
                        currentTurnPlayerId = winningPlay.playerId, // الفائز يقود الجولة التالية
                        starterPlayerId = winningPlay.playerId,
                        gameLog = it.gameLog + "بدأت الجولة ${state.currentRound + 1} من 8. البادئ: ${winningPlay.playerName}."
                    )
                }
                checkTrickTurn()
            }
        }
    }

    /**
     * احتساب النتيجة النهائية وتطبيق القاعدة الذهبية ومنح الكروت الحمر والسود
     */
    private fun concludeGame(finalPlayers: List<Player>) {
        val state = _uiState.value
        val buyerId = state.buyerId ?: 0
        val buyer = finalPlayers.find { it.id == buyerId } ?: finalPlayers.first()
        val opponentsPoints = finalPlayers.filter { it.id != buyerId }.sumOf { it.pointsWon }
        val winningBid = state.winningBid
        val totalSum = opponentsPoints + winningBid
        val isBuyerWon = totalSum <= 187

        // تحديث الكروت الحمر والسود للمشتري
        val updatedPlayers = finalPlayers.map { player ->
            if (player.id == buyerId) {
                if (isBuyerWon) {
                    player.copy(redCards = player.redCards + 1)
                } else {
                    player.copy(blackCards = player.blackCards + 1)
                }
            } else {
                player
            }
        }

        val updatedBuyer = updatedPlayers.find { it.id == buyerId } ?: buyer
        val hasWonTournament = updatedBuyer.isExemptFromAuction // فاز باللعبة بحصوله على كرتين حمر (redCards >= 2)
        val isEliminated = updatedBuyer.isEliminated           // خسر اللعبة بحصوله على كرتين سود (blackCards >= 2)

        val celebration = when {
            isEliminated -> "انتهت اللعبة بين الـ 5 لاعبين! حصل ${buyer.name} على كرتين سود ⬛⬛ وخسر اللعبة!"
            hasWonTournament -> "مبروك! فاز ${buyer.name} باللعبة بحصوله على كرتين حمر 🟥🟥 وخرج من طور الشراء!"
            isBuyerWon -> "مبروك! نجح الشراء بفارق ${187 - totalSum} نقطة ونال ${buyer.name} كرت أحمر 🟥."
            else -> "خسارة! تجاوز الناتج الحد الأقصى (187) ونال ${buyer.name} كرت أسود ⬛."
        }

        val cardOutcomeLog = if (isBuyerWon) {
            "حصل المشتري (${buyer.name}) على كرت أحمر 🟥 (المجموع: ${updatedBuyer.redCards} كروت حمر)." +
                    if (hasWonTournament) " 🎉 فاز باللعبة وخرج من طور الشراء!" else ""
        } else {
            "حصل المشتري (${buyer.name}) على كرت أسود ⬛ (المجموع: ${updatedBuyer.blackCards} كروت سود)." +
                    if (isEliminated) " ❌ خسر اللعبة لحصوله على كرتين سود! انتهت اللعبة بين الـ 5 لاعبين." else ""
        }

        _uiState.update {
            it.copy(
                phase = GamePhase.GAME_OVER,
                players = updatedPlayers,
                isMatchOver = isEliminated,
                matchLoserPlayerId = if (isEliminated) buyerId else null,
                roundRedCardAwardedPlayerId = if (isBuyerWon) buyerId else null,
                roundBlackCardAwardedPlayerId = if (!isBuyerWon) buyerId else null,
                winnerCelebration = celebration,
                showLastTrickSummary = false,
                gameLog = it.gameLog +
                        "انتهت الجولة! نقاط الخصوم ($opponentsPoints) + المزاد ($winningBid) = $totalSum. " +
                        (if (isBuyerWon) "المشتري فائز!" else "المشتري خاسر!") + " " + cardOutcomeLog
            )
        }

        // حفظ في قاعدة البيانات Room
        viewModelScope.launch {
            repository.insertRecord(
                GameRecord(
                    buyerName = buyer.name,
                    isBuyerHuman = buyer.isHuman,
                    bid = winningBid,
                    trumpSuitName = state.trumpSuit?.arabicName ?: "غير محدد",
                    opponentsPoints = opponentsPoints,
                    buyerPoints = buyer.pointsWon,
                    totalSum = totalSum,
                    isBuyerWon = isBuyerWon
                )
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
