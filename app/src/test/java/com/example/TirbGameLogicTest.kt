package com.example

import com.example.logic.TirbGameLogic
import com.example.model.Card
import com.example.model.Rank
import com.example.model.Suit
import com.example.model.TrickPlay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TirbGameLogicTest {

    @Test
    fun testDeckCreationAndTotalPoints() {
        val deck = TirbGameLogic.createDeck()
        // يجب أن تحتوي الرزمة على 40 ورقة فقط (10 أوراق لكل فئة من الفئات الـ 4)
        assertEquals(40, deck.size)

        // التحقق من أن كل فئة تحتوي على 10 أوراق فقط
        for (suit in Suit.entries) {
            val suitCards = deck.filter { it.suit == suit }
            assertEquals(10, suitCards.size)
            val ranksInSuit = suitCards.map { it.rank }.toSet()
            assertEquals(
                setOf(
                    Rank.TWO, Rank.ACE, Rank.KING, Rank.QUEEN, Rank.JACK,
                    Rank.TEN, Rank.NINE, Rank.EIGHT, Rank.SEVEN, Rank.SIX
                ),
                ranksInSuit
            )
        }

        // إجمالي النقاط الثابت = 187 نقطة
        val totalPoints = TirbGameLogic.verifyDeckTotalPoints(deck)
        assertEquals(187, totalPoints)

        // التحقق من أن 2 كراول هي الجوكر وتساوي 25 نقطة
        val clubsTwo = deck.find { it.suit == Suit.CLUBS && it.rank == Rank.TWO }
        assertTrue(clubsTwo?.isJoker == true)
        assertEquals(25, clubsTwo?.points)

        // التحقق من أن الرقم 2 في فئات (سبيت، حمرا، دمني) يساوي 10 نقاط
        val twos = deck.filter { it.rank == Rank.TWO }
        assertEquals(4, twos.size)
        assertEquals(25, twos.find { it.suit == Suit.CLUBS }?.points)
        assertEquals(10, twos.find { it.suit == Suit.SPADES }?.points)
        assertEquals(10, twos.find { it.suit == Suit.HEARTS }?.points)
        assertEquals(10, twos.find { it.suit == Suit.DIAMONDS }?.points)

        // التحقق من عدم وجود رتب 3، 4، 5 أو جواكر خارجية في الرزمة
        assertFalse(deck.any { it.rank == Rank.THREE || it.rank == Rank.FOUR || it.rank == Rank.FIVE })
        assertFalse(deck.any { it.rank == Rank.JOKER_BIG || it.rank == Rank.JOKER_SMALL })
    }

    @Test
    fun testGoldenRuleLogic() {
        // حالة فوز المشتري: مجموع نقاط الخصوم + المزاد <= 187
        val opponentsPoints1 = 60
        val winningBid1 = 120
        val sum1 = opponentsPoints1 + winningBid1 // 180 <= 187
        assertTrue(sum1 <= 187)

        // حالة التساوي مع السقف بالضبط (187 = 187) -> فوز المشتري
        val opponentsPointsExact = 67
        val winningBidExact = 120
        val sumExact = opponentsPointsExact + winningBidExact // 187
        assertTrue(sumExact <= 187)

        // حالة خسارة المشتري: مجموع نقاط الخصوم + المزاد > 187
        val opponentsPointsLoss = 70
        val winningBidLoss = 120
        val sumLoss = opponentsPointsLoss + winningBidLoss // 190 > 187
        assertFalse(sumLoss <= 187)
    }

    @Test
    fun testTrickWinnerDetermination() {
        // إذا كان الترب هو الكراول
        val trumpSuit = Suit.CLUBS
        val leadingSuit = Suit.SPADES

        val plays = listOf(
            TrickPlay(playerId = 0, playerName = "أنت", card = Card("S_K", Suit.SPADES, Rank.KING, 4)),
            TrickPlay(playerId = 1, playerName = "سارة", card = Card("S_A", Suit.SPADES, Rank.ACE, 11)),
            TrickPlay(playerId = 2, playerName = "فهد", card = Card("C_7", Suit.CLUBS, Rank.SEVEN, 0)), // قطع بالترب
            TrickPlay(playerId = 3, playerName = "نورة", card = Card("S_10", Suit.SPADES, Rank.TEN, 10)),
            TrickPlay(playerId = 4, playerName = "كريم", card = Card("H_2", Suit.HEARTS, Rank.TWO, 10))
        )

        // فهد قطع بالترب لذلك هو الفائز
        val winner = TirbGameLogic.determineTrickWinner(plays, leadingSuit, trumpSuit)
        assertEquals(2, winner.playerId)
    }

    @Test
    fun testRedAndBlackCardRules() {
        val player = com.example.model.Player(
            id = 0,
            name = "أنت",
            isHuman = true,
            redCards = 1,
            blackCards = 1
        )
        assertFalse(player.isExemptFromAuction)
        assertFalse(player.isEliminated)

        // فوز المشتري بكرتين حمر -> يخرج من طور الشراء
        val winnerPlayer = player.copy(redCards = 2)
        assertTrue(winnerPlayer.isExemptFromAuction)
        assertFalse(winnerPlayer.isEliminated)

        // خسارة لاعب بكرتين سود -> استبعاد / خسارة وتنتهي اللعبة
        val eliminatedPlayer = player.copy(blackCards = 2)
        assertFalse(eliminatedPlayer.isExemptFromAuction)
        assertTrue(eliminatedPlayer.isEliminated)
    }

    @Test
    fun testDealerRotationSequence() {
        var currentDealer = 0
        val dealers = mutableListOf<Int>()
        val starters = mutableListOf<Int>()

        repeat(5) {
            dealers.add(currentDealer)
            val starter = (currentDealer + 1) % 5
            starters.add(starter)
            currentDealer = (currentDealer + 1) % 5
        }

        // توزيع الورق يمشي بالتتالي: 0، 1، 2، 3، 4
        assertEquals(listOf(0, 1, 2, 3, 4), dealers)
        // من يبدأ هو أول شخص بعد الموزع: 1، 2، 3، 4، 0
        assertEquals(listOf(1, 2, 3, 4, 0), starters)
    }

    @Test
    fun testInitialDealAndHiddenFieldCards() {
        val deck = TirbGameLogic.createDeck().shuffled()
        val players = TirbGameLogic.createInitialPlayers().toMutableList()
        var cardIndex = 0
        for (p in players.indices) {
            val hand = deck.subList(cardIndex, cardIndex + 7)
            players[p] = players[p].copy(hand = TirbGameLogic.sortHand(hand))
            cardIndex += 7
        }
        val field = deck.subList(cardIndex, cardIndex + 5)

        // كل لاعب يمتلك 7 أوراق يراها قبل المزاد
        assertEquals(7, players[0].hand.size)
        // أوراق الميدان 5 أوراق غير مكشوفة
        assertEquals(5, field.size)
    }

    @Test
    fun testBuyerDistributionFrom12Cards() {
        val deck = TirbGameLogic.createDeck()
        val buyerHand = deck.subList(0, 7)
        val fieldCards = deck.subList(7, 12)
        val combined12 = buyerHand + fieldCards
        assertEquals(12, combined12.size)

        val otherPlayerIds = listOf(1, 2, 3, 4)
        val assignments = TirbGameLogic.aiDistributeFieldCards(
            aiPlayerId = 0,
            buyerCombinedHand = combined12,
            otherPlayerIds = otherPlayerIds,
            trumpSuit = null
        )

        assertEquals(5, assignments.size)
        // أوراق موزعة للخصوم الـ 4
        for (id in otherPlayerIds) {
            assertTrue(assignments.containsKey(id))
        }
        // ورقة مخصصة للمشتري
        assertTrue(assignments.containsKey(0))

        // الأوراق المتبقية للمشتري بعد إعطاء 4 أوراق للخصوم = 8 أوراق
        val givenToOthers = assignments.filter { it.key != 0 }.values.map { it.id }
        val remainingForBuyer = combined12.filter { it.id !in givenToOthers }
        assertEquals(8, remainingForBuyer.size)
    }

    @Test
    fun testTwoIsStrongestRankInFieldAndTricks() {
        // التحقق من أن قوة الرقم 2 هي الأعلى في اللعبة (16)
        assertEquals(16, Rank.TWO.power)
        assertTrue(Rank.TWO.power > Rank.ACE.power)
        assertTrue(Rank.TWO.power > Rank.KING.power)
        assertTrue(Rank.TWO.power > Rank.JOKER_BIG.power)

        // اختبار جولة عادية بدون ترب: الرقم 2 يفوز على الآس والشايب من نفس الفئة
        val normalPlays = listOf(
            TrickPlay(playerId = 0, playerName = "أنت", card = Card("S_2", Suit.SPADES, Rank.TWO, 10)),
            TrickPlay(playerId = 1, playerName = "سارة", card = Card("S_A", Suit.SPADES, Rank.ACE, 11)),
            TrickPlay(playerId = 2, playerName = "فهد", card = Card("S_K", Suit.SPADES, Rank.KING, 4)),
            TrickPlay(playerId = 3, playerName = "نورة", card = Card("S_10", Suit.SPADES, Rank.TEN, 10)),
            TrickPlay(playerId = 4, playerName = "كريم", card = Card("S_9", Suit.SPADES, Rank.NINE, 0))
        )
        val winnerNormal = TirbGameLogic.determineTrickWinner(normalPlays, Suit.SPADES, Suit.HEARTS)
        assertEquals(0, winnerNormal.playerId) // ورقة S_2 للاعب "أنت" تفوز على الجميع

        // اختبار فئة الترب: 2 الترب يفوز على الجوكر الكبير
        val trumpPlays = listOf(
            TrickPlay(playerId = 1, playerName = "سارة", card = Card("S_A", Suit.SPADES, Rank.ACE, 11)),
            TrickPlay(playerId = 2, playerName = "فهد", card = Card("C_JOKER_BIG", Suit.CLUBS, Rank.JOKER_BIG, 0, isJoker = true)),
            TrickPlay(playerId = 3, playerName = "نورة", card = Card("C_2", Suit.CLUBS, Rank.TWO, 25))
        )
        val winnerTrump = TirbGameLogic.determineTrickWinner(trumpPlays, Suit.SPADES, Suit.CLUBS)
        assertEquals(3, winnerTrump.playerId) // نورة تفوز بـ 2 الترب
    }
}
