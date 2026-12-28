package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GamePhase
import com.example.model.GameUIState
import com.example.model.Suit
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.DangerRed
import com.example.ui.theme.FeltGreenDark
import com.example.ui.theme.FeltGreenMedium
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuitBlack
import com.example.ui.theme.SuitRed
import com.example.ui.theme.SurfaceCardContainer

@Composable
fun ScoreBoardHeader(
    uiState: GameUIState,
    onOpenRules: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("scoreboard_header"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCardContainer.copy(alpha = 0.94f)),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // الصف العلوي: الجولة، الموزع، نوع الترب، أزرار المساعدة والسجل
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // عداد الجولات والموزع
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = FeltGreenDark,
                        border = BorderStroke(1.dp, GoldPrimary)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (uiState.phase) {
                                    GamePhase.TRICK_PLAYING -> "شولة ${uiState.currentRound}/8"
                                    GamePhase.INITIAL_DEAL -> "توزيع"
                                    GamePhase.AUCTION -> "المزاد"
                                    GamePhase.FIELD_DISTRIBUTION -> "الميدان"
                                    GamePhase.DECLARE_TRUMP -> "الترب"
                                    GamePhase.GAME_OVER -> "النتيجة"
                                    else -> "الترب"
                                },
                                color = GoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.testTag("round_counter_text")
                            )
                        }
                    }

                    // شارة الموزع الحالي
                    val dealerName = uiState.dealer?.name ?: "غير محدد"
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GoldDark.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الموزع: $dealerName 🎴",
                                color = GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // نوع الترب المصرح به
                if (uiState.trumpSuit != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = FeltGreenDark,
                        border = BorderStroke(1.dp, GoldPrimary)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الترب: ",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 12.sp
                            )
                            Text(
                                text = "${uiState.trumpSuit.arabicName} ${uiState.trumpSuit.symbol}",
                                color = if (uiState.trumpSuit.isRed) SuitRed else GoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                // أزرار المساعدة وسجل المباريات
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenRules,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = "قواعد اللعبة",
                            tint = GoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "سجل المباريات",
                            tint = GoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // في مرحلة اللعب: شريط متابعة المعادلة الذهبية
            if (uiState.phase == GamePhase.TRICK_PLAYING || uiState.phase == GamePhase.GAME_OVER) {
                Spacer(modifier = Modifier.height(6.dp))

                val opponentsPts = uiState.opponentsTotalPoints
                val bid = uiState.winningBid
                val totalSum = uiState.goldenSum
                val buyerName = uiState.buyer?.name ?: "المشتري"
                val progress = (totalSum / 187f).coerceIn(0f, 1f)
                val isDanger = totalSum > 187

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المشتري: $buyerName ($bid نقطة)",
                        color = GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        text = "نقاط الخصوم ($opponentsPts) + المزاد ($bid) = $totalSum / 187",
                        color = if (isDanger) DangerRed else SuccessGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (isDanger) DangerRed else if (totalSum > 160) AmberAccent else SuccessGreen,
                    trackColor = Color.White.copy(alpha = 0.15f)
                )
            }
        }
    }
}
