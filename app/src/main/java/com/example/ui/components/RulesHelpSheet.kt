package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.FeltGreenDark
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceDarkNavy

@Composable
fun RulesHelpSheet(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("rules_help_dialog"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDarkNavy),
            border = BorderStroke(1.5.dp, GoldPrimary),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // رأس النافذة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "قواعد لعبة الترب (5 لاعبين)",
                            color = GoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                RuleSection(
                    title = "1. نظرة عامة والمكونات",
                    content = "• عدد اللاعبين: 5 لاعبين.\n" +
                            "• الأوراق: 40 ورقة فقط (10 أوراق في كل فئة من فئات الترب: 2، اليكه، الشايب، البنت، الغلام، 10، 9، 8، 7، 6).\n" +
                            "• الفئات (الترب): سبيت ♠، حمرا ♥، دمني ♦، كراول ♣. (2 كراول هي الجوكر وتساوي 25ن).\n" +
                            "• إجمالي نقاط الأوراق: 187 نقطة ثابتة."
                )

                RuleSection(
                    title = "2. التوزيع والمزاد",
                    content = "• يُوزع 7 ورق لكل لاعب (35 ورقة)، و5 ورق غير مكشوفة (مقلوبة) في الميدان (مجموع الـ 40 ورقة بالكامل دون أي ورق مهمل).\n" +
                            "• يطّلع اللاعب على أوراقه الـ 7 ويفحصها جيداً قبل وأثناء المزاد.\n" +
                            "• يبدأ المزاد من 100 نقطة ورفعه حر.\n" +
                            "• قاعدة السقف: الحد الأقصى للرفع هو 187 نقطة ولا يجوز تجاوزه.\n" +
                            "• أعلى مزايد يفوز بالمزاد ويصبح (المشتري)."
                )

                RuleSection(
                    title = "3. أخذ الميدان والتوزيع الحر من الـ 12 ورقة",
                    content = "• الفائز بالمزاد يأخذ الـ 5 ورق من الميدان لتنضم إلى أوراقه الـ 7 (مجموع 12 ورقة).\n" +
                            "• حرية الاختيار للتوزيع: يختار المشتري بحرية أي ورقة من بين الـ 12 ورقة لتوزيعها لكل لاعب (بما فيهم نفسه).\n" +
                            "• النتيجة: يصبح لدى كل لاعب 8 أوراق (تُلعب في 8 أكلات/جولات بالكامل).\n"
                )

                RuleSection(
                    title = "4. التصريح بنوع الترب",
                    content = "• قبل بدء أول جولة، يجب على المشتري التصريح بفئة الترب الخاصة به، ويلزمه طوال الـ 8 جولات."
                )

                RuleSection(
                    title = "5. قوة الأوراق ونظام النقاط",
                    content = "• الأوراق الـ 10 المشاركة فقط تنازلياً حسب القوة:\n" +
                            "  الرقم 2 (أقوى ورقة في الميدان) > الآس (اليكه) > الملك (الشايب) > الملكة (البنت) > الجاك (الغلام) > 10 > 9 > 8 > 7 > 6.\n" +
                            "• النقاط:\n" +
                            "  - الرقم 2 في فئة الكراول: هي الجوكر وتساوي 25 نقطة.\n" +
                            "  - الرقم 2 في الفئات الأخرى (سبيت، حمرا، دمني): تساوي 10 نقاط لكل ورقة.\n" +
                            "  - الآس (اليكه): 11 نقطة لجميع الفئات.\n" +
                            "  - الملك/الملكة/الجاك: 4 نقاط لكل ورقة.\n" +
                            "  - العشرة (10): 10 نقاط لجميع الفئات.\n" +
                            "  - الأرقام (9، 8، 7، 6): 0 نقاط.\n" +
                            "  - المجموع الإجمالي الثابت = 187 نقطة."
                )

                RuleSection(
                    title = "6. القاعدة الذهبية (حساب الفوز)",
                    content = "في نهاية الـ 8 جولات:\n" +
                            "1. يتم جمع نقاط الخصوم الأربعة فقط (دون نقاط المشتري).\n" +
                            "2. يُضاف إليها قيمة المزاد الفائز.\n" +
                            "3. إذا كان (نقاط الخصوم + المزاد) ≤ 187 ← فوز المشتري (بما في ذلك حالة التساوي 187 بالضبط).\n" +
                            "4. إذا كان المجموع > 187 ← خسارة المشتري."
                )

                RuleSection(
                    title = "7. تدوير الموزع وبدء اللعبة",
                    content = "• يمشي توزيع الورق بالتتالي بين اللاعبين الخمسة، في كل جولة موزع جديد.\n" +
                            "• من يبدأ المزاد واللعبة هو أول لاعب بعد من قام بتوزيع الورق."
                )

                RuleSection(
                    title = "8. نظام الكروت الحمر والسود ونهاية اللعبة",
                    content = "• إذا فاز المشتري بالجولة يحصل على كرت أحمر 🟥.\n" +
                            "• إذا خسر المشتري يحصل على كرت أسود ⬛.\n" +
                            "• إذا اشترى نفس اللاعب وفاز مرة أخرى يحصل على كرت أحمر ثانٍ ويعتبر فاز باللعبة ويخرج من طور الشراء.\n" +
                            "• إذا خسر نفس اللاعب مرة أخرى يحصل على كرت أسود ثانٍ ويعتبر خاسراً.\n" +
                            "• تنتهي اللعبة بين الـ 5 لاعبين بمجرد حصول أي شخص على كرتين سود ⬛⬛، ثم تبدأ لعبة جديدة كلياً."
                )
            }
        }
    }
}

@Composable
private fun RuleSection(title: String, content: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(FeltGreenDark, RoundedCornerShape(10.dp))
            .padding(10.dp)
    ) {
        Text(text = title, color = GoldLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = content, color = Color.White.copy(alpha = 0.9f), fontSize = 11.5.sp, lineHeight = 16.sp)
    }
}
