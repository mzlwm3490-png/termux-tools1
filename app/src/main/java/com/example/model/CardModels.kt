package com.example.model

/**
 * 4 فئات (الترب): سبيت ♠، حمرا ♥، دمني ♦، كراول ♣
 * يعتبر الجوكر تابعاً لفئة الكراول
 */
enum class Suit(
    val arabicName: String,
    val symbol: String,
    val isRed: Boolean
) {
    SPADES("سبيت", "♠", false),
    HEARTS("حمرا", "♥", true),
    DIAMONDS("دمني", "♦", true),
    CLUBS("كراول", "♣", false);

    companion object {
        fun fromSymbol(symbol: String): Suit? = entries.find { it.symbol == symbol }
    }
}

/**
 * ترتيب قوة الأوراق ونقاطها الثابتة:
 * الأوراق المشاركة في اللعبة 10 أوراق فقط لكل فئة (40 ورقة إجمالاً):
 * 1. الرقم 2 - أقوى صنف ورق في الميدان واللعبة (25ن في الكراول "الجوكر"، و10ن في السبيت والحمرا والدمني)
 * 2. الآس (اليكه) - 11ن
 * 3. الملك (الشايب) - 4ن
 * 4. الملكة (البنت) - 4ن
 * 5. الجاك/الولد (الغلام) - 4ن
 * 6. العشرة (10) - 10ن
 * 7. التسعة (9) - 0ن
 * 8. الثمانية (8) - 0ن
 * 9. السبعة (7) - 0ن
 * 10. الستة (6) - 0ن
 * المجموع الإجمالي الثابت = 187 نقطة
 */
enum class Rank(
    val power: Int,
    val arabicName: String,
    val label: String
) {
    TWO(16, "اثنان", "2"),
    ACE(13, "آس (يكه)", "A"),
    KING(12, "شايب", "K"),
    QUEEN(11, "بنت", "Q"),
    JACK(10, "غلام", "J"),
    TEN(9, "عشرة", "10"),
    NINE(8, "تسعة", "9"),
    EIGHT(7, "ثمانية", "8"),
    SEVEN(6, "سبعة", "7"),
    SIX(5, "ستة", "6"),
    JOKER_BIG(15, "جوكر كبير", "★"),
    JOKER_SMALL(14, "جوكر صغير", "☆"),
    FIVE(4, "خمسة", "5"),
    FOUR(3, "أربعة", "4"),
    THREE(2, "ثلاثة", "3");

    companion object {
        /**
         * الأوراق الـ 10 المشاركة فقط في اللعبة لكل فئة
         */
        val ACTIVE_RANKS = listOf(
            TWO, ACE, KING, QUEEN, JACK, TEN, NINE, EIGHT, SEVEN, SIX
        )
    }
}

data class Card(
    val id: String,
    val suit: Suit,
    val rank: Rank,
    val points: Int,
    val isJoker: Boolean = false
) {
    val shortLabel: String
        get() = when (rank) {
            Rank.JOKER_BIG, Rank.JOKER_SMALL -> "🃏"
            else -> rank.label
        }

    val displayTitleArabic: String
        get() = when (rank) {
            Rank.JOKER_BIG -> "جوكر كبير (0ن)"
            Rank.JOKER_SMALL -> "جوكر صغير (0ن)"
            Rank.TWO -> if (suit == Suit.CLUBS) "2 كراول (الجوكر - 25ن)" else "2 ${suit.arabicName} (10ن)"
            Rank.ACE -> "يكه ${suit.arabicName} (11ن)"
            Rank.KING -> "شايب ${suit.arabicName} (4ن)"
            Rank.QUEEN -> "بنت ${suit.arabicName} (4ن)"
            Rank.JACK -> "غلام ${suit.arabicName} (4ن)"
            Rank.TEN -> "10 ${suit.arabicName} (10ن)"
            else -> "${rank.label} ${suit.arabicName}"
        }
}

data class Player(
    val id: Int,
    val name: String,
    val isHuman: Boolean,
    val hand: List<Card> = emptyList(),
    val pointsWon: Int = 0,
    val tricksWon: Int = 0,
    val hasPassedAuction: Boolean = false,
    val currentBid: Int = 0,
    val redCards: Int = 0,
    val blackCards: Int = 0
) {
    val isExemptFromAuction: Boolean
        get() = redCards >= 2

    val isEliminated: Boolean
        get() = blackCards >= 2
}

data class TrickPlay(
    val playerId: Int,
    val playerName: String,
    val card: Card
)

enum class GamePhase {
    INITIAL_DEAL,        // التوزيع الأولي: 7 لكل لاعب و 5 في الميدان
    AUCTION,             // المزاد من 100 إلى 187
    FIELD_DISTRIBUTION,  // الفائز يأخذ الميدان ويوزع الـ5 ورق (ورقة لكل لاعب)
    DECLARE_TRUMP,       // التصريح بنوع الترب
    TRICK_PLAYING,       // الـ 8 جولات
    GAME_OVER            // النتيجة النهائية وحكم القاعدة الذهبية
}

data class GameUIState(
    val phase: GamePhase = GamePhase.INITIAL_DEAL,
    val players: List<Player> = emptyList(),
    val dealerPlayerId: Int = 0,                       // موزع الأوراق الحالي
    val matchRoundNumber: Int = 1,                     // رقم الجولة في المباراة التراكمية
    val isMatchOver: Boolean = false,                  // هل انتهت اللعبة التنافسية بحصول شخص على كرتين سود
    val matchLoserPlayerId: Int? = null,               // اللاعب الخاسر (صاحب كرتين سود)
    val roundRedCardAwardedPlayerId: Int? = null,      // اللاعب الذي نال كرت أحمر هذه الجولة
    val roundBlackCardAwardedPlayerId: Int? = null,    // اللاعب الذي نال كرت أسود هذه الجولة
    val fieldCards: List<Card> = emptyList(),          // الـ 5 ورق الأصلية في الميدان
    val unassignedFieldCards: List<Card> = emptyList(),// الأوراق المتبقية للتوزيع
    val fieldAssignments: Map<Int, Card> = emptyMap(), // اللاعب -> الورقة الموزعة له
    val currentTurnPlayerId: Int = 0,
    val starterPlayerId: Int = 0,
    val buyerId: Int? = null,
    val winningBid: Int = 100,
    val currentAuctionBid: Int = 100,
    val highestBidderId: Int? = null,
    val trumpSuit: Suit? = null,
    val currentRound: Int = 1,                         // 1 إلى 8
    val currentTrickCards: List<TrickPlay> = emptyList(),
    val leadingSuit: Suit? = null,
    val lastTrickWinnerId: Int? = null,
    val lastTrickPoints: Int = 0,
    val showLastTrickSummary: Boolean = false,
    val gameLog: List<String> = emptyList(),
    val winnerCelebration: String? = null,
    val isAiThinking: Boolean = false,
    val selectedCardForDistribution: Card? = null
) {
    val buyer: Player?
        get() = buyerId?.let { id -> players.find { it.id == id } }

    val dealer: Player?
        get() = players.find { it.id == dealerPlayerId }

    val opponentsTotalPoints: Int
        get() = players.filter { it.id != buyerId }.sumOf { it.pointsWon }

    val goldenSum: Int
        get() = opponentsTotalPoints + winningBid

    val isBuyerWinner: Boolean
        get() = goldenSum <= 187

    val humanPlayer: Player?
        get() = players.find { it.isHuman }
}
