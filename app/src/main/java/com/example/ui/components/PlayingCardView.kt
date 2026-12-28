package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Card
import com.example.model.Rank
import com.example.model.Suit
import com.example.ui.theme.CardIvory
import com.example.ui.theme.FeltGreenDark
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JokerViolet
import com.example.ui.theme.SuitBlack
import com.example.ui.theme.SuitRed

@Composable
fun PlayingCardView(
    card: Card,
    modifier: Modifier = Modifier,
    width: Dp = 64.dp,
    height: Dp = 92.dp,
    isSelected: Boolean = false,
    isPlayable: Boolean = true,
    showPointsBadge: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val offsetY by animateDpAsState(
        targetValue = if (isSelected) (-10).dp else 0.dp,
        label = "cardElevation"
    )

    val suitColor = when {
        card.isJoker -> JokerViolet
        card.suit.isRed -> SuitRed
        else -> SuitBlack
    }

    val borderStroke = when {
        isSelected -> BorderStroke(2.5.dp, GoldPrimary)
        card.isJoker -> BorderStroke(1.5.dp, GoldDark)
        else -> BorderStroke(0.8.dp, Color(0x33000000))
    }

    // صورة الملك (شائب)، الملكة (امرأة)، الغلام (رجل) في كل الفئات
    val courtDrawableRes = when (card.rank) {
        Rank.KING -> R.drawable.img_king_card
        Rank.QUEEN -> R.drawable.img_queen_card
        Rank.JACK -> R.drawable.img_jack_card
        else -> null
    }

    Card(
        modifier = modifier
            .width(width)
            .height(height)
            .offset(y = offsetY)
            .alpha(if (isPlayable) 1f else 0.45f)
            .shadow(if (isSelected) 8.dp else 3.dp, RoundedCornerShape(8.dp))
            .testTag("card_${card.id}")
            .then(
                if (onClick != null && isPlayable) {
                    Modifier.clickable { onClick() }
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardIvory
        ),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 2.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // ركن علوي أيسر (الرتبة والرمز)
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.shortLabel,
                    color = suitColor,
                    fontSize = if (card.shortLabel.length > 1) 11.sp else 13.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 13.sp
                )
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = 11.sp,
                    lineHeight = 11.sp
                )
            }

            // وسط الورقة (الرمز الرئيسي أو رسمة الملك/الملكة/الغلام)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                if (card.isJoker) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "جوكر",
                            tint = GoldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (card.rank == Rank.TWO) "2 JOKER" else "JOKER",
                            color = suitColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (courtDrawableRes != null) {
                    val portraitWidth = (width.value * 0.52f).dp.coerceIn(24.dp, 46.dp)
                    val portraitHeight = (height.value * 0.44f).dp.coerceIn(30.dp, 54.dp)
                    Box(
                        modifier = Modifier
                            .width(portraitWidth)
                            .height(portraitHeight)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White)
                            .border(BorderStroke(1.dp, GoldDark.copy(alpha = 0.75f)), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = courtDrawableRes),
                            contentDescription = card.displayTitleArabic,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        // رمز فئة الورقة مصغر في زاوية الرسمة لتأكيد الفئة في كل الفئات
                        Text(
                            text = card.suit.symbol,
                            color = suitColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .background(CardIvory.copy(alpha = 0.88f), RoundedCornerShape(topStart = 4.dp))
                                .padding(horizontal = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = card.suit.symbol,
                        color = suitColor,
                        fontSize = (width.value * 0.38f).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // ركن سفلي أيمن مقلوب
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .rotate(180f)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = card.shortLabel,
                    color = suitColor,
                    fontSize = if (card.shortLabel.length > 1) 11.sp else 13.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 13.sp
                )
                Text(
                    text = card.suit.symbol,
                    color = suitColor,
                    fontSize = 11.sp,
                    lineHeight = 11.sp
                )
            }

            // شارة النقاط الثابتة (أعلى اليمين)
            if (showPointsBadge && card.points > 0) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp),
                    shape = RoundedCornerShape(4.dp),
                    color = if (card.points >= 25) JokerViolet else GoldDark
                ) {
                    Text(
                        text = "${card.points}ن",
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}

/**
 * ظهر ورقة اللعب (لأيدي الخصوم أو رزمة الميدان)
 */
@Composable
fun CardBackView(
    modifier: Modifier = Modifier,
    width: Dp = 48.dp,
    height: Dp = 68.dp
) {
    Card(
        modifier = modifier
            .width(width)
            .height(height)
            .shadow(2.dp, RoundedCornerShape(6.dp)),
        shape = RoundedCornerShape(6.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B3A4B)),
        border = BorderStroke(1.dp, GoldDark)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .background(Color(0xFF0F2537), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "بطاقة مقلوبة",
                tint = GoldLight.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
