package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

private data class TourTipBullet(
    val icon: ImageVector,
    val label: String,
    val detail: String,
    val accent: Color
)

private data class TourSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val heroIcon: ImageVector,
    val tips: List<TourTipBullet>
)

@Composable
fun AaishaFirstLaunchTourDialog(
    onDismissAndFinish: () -> Unit
) {
    val slides = remember {
        listOf(
            TourSlide(
                badge = "1 • الشاشة الرئيسية",
                title = "شرح القوائم والأنظمة الرئيسية",
                subtitle = "كل قسم في النشاط التجاري له بطاقة مستقلة واضحة وسريعة الوصول.",
                heroIcon = Icons.Filled.Dashboard,
                tips = listOf(
                    TourTipBullet(
                        icon = Icons.Filled.PointOfSale,
                        label = "بطاقة نقطة البيع والمشتريات",
                        detail = "افتح البيع السريع (POS) أو المشتريات والمرتجعات والتقسيط بضغطة واحدة.",
                        accent = EmeraldDark
                    ),
                    TourTipBullet(
                        icon = Icons.Filled.Inventory2,
                        label = "المخازن والعملاء والخزينة",
                        detail = "تابع الأرصدة والموردين والعملاء والمصروفات والخزائن اليومية.",
                        accent = RoyalBlue
                    ),
                    TourTipBullet(
                        icon = Icons.Filled.PhonelinkSetup,
                        label = "بطاقة التطبيق الفرعي (.apk)",
                        detail = "لإرسال نسخة الموظف بربط آمن وإدارة صلاحيات البائعين.",
                        accent = AmberGold
                    )
                )
            ),
            TourSlide(
                badge = "2 • الأشرطة والأزرار",
                title = "شرح أزرار الشريط العلوي والتنقل السفلي",
                subtitle = "تنقّل سريع وتحكم فوري بالأمان والإعدادات من أي شاشة.",
                heroIcon = Icons.Filled.Menu,
                tips = listOf(
                    TourTipBullet(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        label = "الأزرار العلوية (رجوع / قفل / إعدادات / خروج)",
                        detail = "زر القفل يغلق المحطة فوراً لحماية البيانات، وزر الإعدادات يفتح المظهر والنسخ الاحتياطي.",
                        accent = RoyalBlue
                    ),
                    TourTipBullet(
                        icon = Icons.Filled.Settings,
                        label = "شريط التنقل السفلي",
                        detail = "يتيح القفز الفوري بين: الرئيسية، البيع، الشراء، الاستثمار، والإعدادات.",
                        accent = EmeraldDark
                    )
                )
            ),
            TourSlide(
                badge = "3 • سلة البيع السريعة",
                title = "شرح شاشة نقطة البيع (POS) والسلة",
                subtitle = "واجهة مركزة على السرعة: السلة تبدأ فارغة وواضحة دون ازدحام.",
                heroIcon = Icons.Filled.ShoppingCart,
                tips = listOf(
                    TourTipBullet(
                        icon = Icons.Filled.QrCode2,
                        label = "الباركود والبحث الفوري",
                        detail = "امسح الباركود أو اكتب اسم الصنف لإضافته فوراً إلى السلة.",
                        accent = RoyalBlue
                    ),
                    TourTipBullet(
                        icon = Icons.Filled.ShoppingCart,
                        label = "السلة الفارغة وتوجيه الدفع",
                        detail = "تظهر «السلة فارغة» في المنتصف قبل الإضافة، مع اختيار كاش أو إنستا باي أو آجل أو دليفري.",
                        accent = EmeraldDark
                    )
                )
            ),
            TourSlide(
                badge = "4 • المخازن وخزنة الباركود",
                title = "شرح شاشة المخازن وتفاصيل الصنف",
                subtitle = "إدارة شاملة للأصناف والأسعار الخمسة والباركودات المتعددة.",
                heroIcon = Icons.Filled.Inventory2,
                tips = listOf(
                    TourTipBullet(
                        icon = Icons.Filled.Inventory2,
                        label = "البحث وعرض التفاصيل (ProductView)",
                        detail = "اضغط على أي صنف لفتح شاشته الكاملة (المورد، الفئة، الرصيد، الضرائب، والربحية).",
                        accent = RoyalBlue
                    ),
                    TourTipBullet(
                        icon = Icons.Filled.QrCode2,
                        label = "زر الباركود الإضافي بجانب السعر",
                        detail = "احفظ باركودات متعددة في خزنة الباركود مع خيار إخفائها من قائمة الأصناف.",
                        accent = AmberGold
                    )
                )
            ),
            TourSlide(
                badge = "5 • المساعد الصوتي السريع",
                title = "التنفيذ الصوتي الذكي بدون نطق الاسم",
                subtitle = "تحدث بأمرك أو سؤالك مباشرة وسيتم التنفيذ والرد فوراً.",
                heroIcon = Icons.Filled.RecordVoiceOver,
                tips = listOf(
                    TourTipBullet(
                        icon = Icons.Filled.RecordVoiceOver,
                        label = "الزر العائم للمساعد الصوتي",
                        detail = "اضغط عليه في أي وقت لتحدث مباشر أو سؤال عن المبيعات والخزينة والأصناف.",
                        accent = EmeraldDark
                    ),
                    TourTipBullet(
                        icon = Icons.Filled.CheckCircle,
                        label = "يعمل حتى مع إغلاق التطبيق بصوت هادئ",
                        detail = "يمكنك التحكم بمستوى صوت النطق (هادئ افتراضياً) وتنفيذ الأوامر من الخلفية.",
                        accent = RoyalBlue
                    )
                )
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val slide = slides[currentIndex]
    val progress = (currentIndex + 1).toFloat() / slides.size.toFloat()
    val isLast = currentIndex == slides.lastIndex

    Dialog(
        onDismissRequest = onDismissAndFinish,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("first_launch_tour_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Hero Gradient Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(RoyalBlue, RoyalBlueDark)))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = AmberGold,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = slide.badge,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            TextButton(
                                onClick = onDismissAndFinish,
                                modifier = Modifier.testTag("tour_skip_button")
                            ) {
                                Text("تخطي الشرح", color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = CircleShape,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = slide.heroIcon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = slide.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = slide.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            color = AmberGold,
                            trackColor = Color.White.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }

                // Tips Content
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    slide.tips.forEach { tip ->
                        Surface(
                            color = tip.accent.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, tip.accent.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    color = tip.accent.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = tip.icon,
                                            contentDescription = null,
                                            tint = tip.accent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = tip.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = tip.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    // Navigation Buttons (Wide & Well-Spaced)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (currentIndex > 0) {
                            OutlinedButton(
                                onClick = { currentIndex-- },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("tour_prev_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("السابق", fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = {
                                if (isLast) {
                                    onDismissAndFinish()
                                } else {
                                    currentIndex++
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLast) EmeraldDark else RoyalBlue
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 52.dp)
                                .testTag("tour_next_or_finish_button")
                        ) {
                            Text(
                                text = if (isLast) "ابدأ الاستخدام الآن" else "التالي (${currentIndex + 1}/${slides.size})",
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLast) Icons.Filled.CheckCircle else Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null
                            )
                        }
                    }
                }
            }
        }
    }
}
