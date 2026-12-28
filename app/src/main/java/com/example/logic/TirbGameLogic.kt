package com.example.logic

import com.example.model.Card
import com.example.model.Player
import com.example.model.Rank
import com.example.model.Suit
import com.example.model.TrickPlay
import kotlin.random.Random

object TirbGameLogic {

    /**
     * الأوراق الـ 10 المشاركة في اللعبة لكل فئة:
     * رقم 2، اليكه (A)، الشايب (K)، البنت (Q)، الغلام (J)، 10، 9، 8، 7، 6
     * (4 فئات × 10 = 40 ورقة فقط تشارك بالكامل في اللعبة)
     */
    val ACTIVE_GAME_RANKS = Rank.ACTIVE_RANKS

    /**
     * إنشاء رزمة الورق المشاركة في اللعبة (40 ورقة: 10 أوراق في كل فئة من فئات الترب الأربع)
     * الأوراق المشاركة فقط: 2، اليكه، الشايب، البنت، الغلام، 10، 9، 8، 7، 6
     * رقم 2 في الكراول هي الجوكر وتساوي 25 نقطة.
     * رقم 2 في باقي الفئات تساوي 10 نقاط.
     * مجموع النقاط = 187 نقطة ثابتة.
     */
    fun createDeck(): List<Card> {
        val deck = mutableListOf<Card>()

        // 4 فئات × 10 أوراق = 40 ورقة
        for (suit in Suit.entries) {
            for (rank in ACTIVE_GAME_RANKS) {
                val points = when (rank) {
                    Rank.ACE -> 11
                    Rank.TEN -> 10
                    Rank.KING, Rank.QUEEN, Rank.JACK -> 4
                    Rank.TWO -> if (suit == Suit.CLUBS) 25 else 10 // في الكراول 25ن (الجوكر)، وفي باقي الفئات 10ن
                    else -> 0
                }

                deck.add(
                    Card(
                        id = "${suit.name}_${rank.name}",
                        suit = suit,
                        rank = rank,
                        points = points,
                        isJoker = (suit == Suit.CLUBS && rank == Rank.TWO)
                    )
                )
            }
        }

        return deck
    }

    /**
     * التحقق من مجموع النقاط الكلي في الرزمة (يجب أن يكون 187)
     */
    fun verifyDeckTotalPoints(deck: List<Card>): Int {
        return deck.sumOf { it.points }
    }

    /**
     * توزيع 5 لاعبين افتراضيين
     */
    fun createInitialPlayers(): List<Player> {
        return listOf(
            Player(id = 0, name = "أنت", isHuman = true),
            Player(id = 1, name = "سارة", isHuman = false),
            Player(id = 2, name = "فهد", isHuman = false),
            Player(id = 3, name = "نورة", isHuman = false),
            Player(id = 4, name = "كريم", isHuman = false)
        )
    }

    /**
     * ترتيب اليد لتسهيل القراءة (حسب الفئة ثم القوة تنازلياً)
     */
    fun sortHand(hand: List<Card>, trumpSuit: Suit? = null): List<Card> {
        return hand.sortedWith(
            compareByDescending<Card> { card ->
                // وضع الترب في البداية إن وُجد
                if (trumpSuit != null && card.suit == trumpSuit) 100 else 0
            }.thenBy { card ->
                // ترتيب الفئات
                card.suit.ordinal
            }.thenByDescending { card ->
                card.rank.power
            }
        )
    }

    /**
     * فحص إمكانية لعب ورقة معينة وفق قاعدة الإلزام
     * إذا كان لدى اللاعب ورقة من نفس فئة البداية (leadingSuit)، وجب عليه لعبها.
     * ملاحظة: الجوكر تابع للكراول.
     */
    fun isCardPlayable(card: Card, hand: List<Card>, leadingSuit: Suit?): Boolean {
        if (leadingSuit == null) return true // أول لاعب في الجولة يمكنه لعب أي ورقة

        val hasLeadingSuit = hand.any { it.suit == leadingSuit }
        return if (hasLeadingSuit) {
            card.suit == leadingSuit
        } else {
            true // يحق له لعب أي ورقة أخرى بما فيها الترب
        }
    }

    /**
     * تحديد الفائز بالجولة
     * 1. إذا لُعبت أوراق ترب (trumpSuit)، فأعلى ورقة ترب تفوز.
     * 2. إن لم يُلعب ترب، فأعلى ورقة من فئة البداية (leadingSuit) تفوز.
     */
    fun determineTrickWinner(
        plays: List<TrickPlay>,
        leadingSuit: Suit,
        trumpSuit: Suit
    ): TrickPlay {
        val trumpPlays = plays.filter { it.card.suit == trumpSuit }
        return if (trumpPlays.isNotEmpty()) {
            trumpPlays.maxByOrNull { it.card.rank.power } ?: trumpPlays.first()
        } else {
            val leadingPlays = plays.filter { it.card.suit == leadingSuit }
            leadingPlays.maxByOrNull { it.card.rank.power } ?: plays.first()
        }
    }

    /**
     * ذكاء اصطناعي للمزاد
     * يقيّم يد الذكاء الاصطناعي + أوراق الميدان لاختيار المزايدة أو التمرير
     */
    fun calculateAiBid(
        hand: List<Card>,
        fieldCards: List<Card>,
        currentBid: Int
    ): Int? {
        // تقييم الأوراق الخاصة باللاعب (7 أوراق) لأن أوراق الميدان غير مكشوفة
        val highCardsCount = hand.count { it.rank.power >= Rank.JACK.power }
        val points = hand.sumOf { it.points }
        val suitCounts = hand.groupBy { it.suit }.mapValues { it.value.size }
        val maxSuitCount = suitCounts.values.maxOrNull() ?: 0

        // تقدير الحد الأقصى للمزايدة بناءً على قوة اليد
        var maxWillingBid = 100
        if (highCardsCount >= 3 || maxSuitCount >= 3) maxWillingBid = 110
        if (highCardsCount >= 4 || maxSuitCount >= 4) maxWillingBid = 120
        if (points >= 35 && maxSuitCount >= 4) maxWillingBid = 135
        if (hand.any { it.rank == Rank.JOKER_BIG || it.rank == Rank.TWO } && points >= 45) maxWillingBid = 150
        if (hand.any { it.rank == Rank.JOKER_BIG || it.rank == Rank.TWO } && highCardsCount >= 5) maxWillingBid = 170

        val nextRaise = currentBid + 5
        return if (nextRaise <= maxWillingBid && nextRaise <= 187) {
            nextRaise
        } else {
            null // باص
        }
    }

    /**
     * اختيار الذكاء الاصطناعي لنوع الترب الأقوى لديه
     */
    fun chooseBestTrumpSuit(hand: List<Card>): Suit {
        val suitScores = Suit.entries.associateWith { suit ->
            val cardsOfSuit = hand.filter { it.suit == suit }
            val count = cardsOfSuit.size
            val power = cardsOfSuit.sumOf { it.rank.power }
            count * 10 + power
        }
        return suitScores.maxByOrNull { it.value }?.key ?: Suit.CLUBS
    }

    /**
     * توزيع الذكاء الاصطناعي لأوراق الميدان ويده (مجموع 12 ورقة):
     * يحتفظ لنفسه بأفضل 8 أوراق، ويوزع 4 أوراق (الأضعف) على الخصوم الـ4 (ورقة لكل خصم).
     */
    fun aiDistributeFieldCards(
        aiPlayerId: Int,
        buyerCombinedHand: List<Card>,
        otherPlayerIds: List<Int>,
        trumpSuit: Suit?
    ): Map<Int, Card> {
        val remainingCards = buyerCombinedHand.toMutableList()
        val assignments = mutableMapOf<Int, Card>()

        // يرتب الأوراق من الأضعف للأقوى (الأقل نقاط وقوة في البداية)
        remainingCards.sortBy { card ->
            (if (card.suit == trumpSuit) 50 else 0) + card.points * 10 + card.rank.power
        }

        // إعطاء أضعف 4 أوراق للخصوم الـ4
        for (i in otherPlayerIds.indices) {
            if (i < remainingCards.size) {
                assignments[otherPlayerIds[i]] = remainingCards[i]
            }
        }

        // الورقة المتبقية المخصصة للمشتري الذكاء (أفضل ورقة من الأوراق الـ5 الموزعة)
        val nonAssignedToOthers = remainingCards.filter { c -> assignments.values.none { it.id == c.id } }
        val bestForAi = nonAssignedToOthers.maxByOrNull { card ->
            (if (card.suit == trumpSuit) 50 else 0) + card.rank.power + card.points
        } ?: nonAssignedToOthers.firstOrNull()

        if (bestForAi != null) {
            assignments[aiPlayerId] = bestForAi
        }

        return assignments
    }

    /**
     * اختيار الذكاء الاصطناعي للورقة التي سيلعبها في الجولة
     */
    fun chooseAiCardToPlay(
        hand: List<Card>,
        leadingSuit: Suit?,
        trumpSuit: Suit,
        isBuyer: Boolean,
        currentPlays: List<TrickPlay>
    ): Card {
        val legalCards = hand.filter { isCardPlayable(it, hand, leadingSuit) }
        if (legalCards.isEmpty()) return hand.first()

        // إذا كان الذكاء هو البادئ في الجولة
        if (leadingSuit == null) {
            // كبادئ: إذا كان مشتري، قد يقود بالترب أو بورقة قوية (آس)
            val trumpCards = legalCards.filter { it.suit == trumpSuit }
            val aces = legalCards.filter { it.rank == Rank.ACE }
            return when {
                aces.isNotEmpty() -> aces.first()
                trumpCards.isNotEmpty() && isBuyer -> trumpCards.maxByOrNull { it.rank.power } ?: trumpCards.first()
                else -> legalCards.maxByOrNull { it.rank.power } ?: legalCards.first()
            }
        }

        // إذا كان هناك ورقة قادت الجولة
        val hasLeadingSuit = hand.any { it.suit == leadingSuit }

        if (hasLeadingSuit) {
            // ملتزم بفئة البداية
            // إن أمكن الفوز بورقة مناسبة
            val currentWinningPlay = determineTrickWinner(currentPlays, leadingSuit, trumpSuit)
            val canBeat = legalCards.filter { it.rank.power > currentWinningPlay.card.rank.power }
            return if (canBeat.isNotEmpty()) {
                // الفوز بأقل ورقة فائزة
                canBeat.minByOrNull { it.rank.power } ?: canBeat.first()
            } else {
                // التخلص من أضعف ورقة من فئة البداية
                legalCards.minByOrNull { it.rank.power } ?: legalCards.first()
            }
        } else {
            // لا يملك فئة البداية -> يحق له القطع بالترب
            val trumpCards = legalCards.filter { it.suit == trumpSuit }
            return if (trumpCards.isNotEmpty()) {
                // قطع بالترب
                trumpCards.minByOrNull { it.rank.power } ?: trumpCards.first()
            } else {
                // التخلص من أقل ورقة فائدة (أقل نقاط وقوة)
                legalCards.minByOrNull { it.points * 10 + it.rank.power } ?: legalCards.first()
            }
        }
    }
}
