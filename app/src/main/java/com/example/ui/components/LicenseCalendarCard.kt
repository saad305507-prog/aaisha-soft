package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.LicenseTrialState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalBlue
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun dayStartKey(millis: Long): Triple<Int, Int, Int> {
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    return Triple(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
}

@Composable
fun LicenseCalendarCard(
    licenseState: LicenseTrialState,
    modifier: Modifier = Modifier
) {
    val initialCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }

    val monthCal = remember(displayYear, displayMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val monthTitle = remember(displayYear, displayMonth) {
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("ar")).format(monthCal.time)
    }

    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOffset = (monthCal.get(Calendar.DAY_OF_WEEK) % 7) // Saturday = 0 in Arabic week
    val todayKey = remember { dayStartKey(System.currentTimeMillis()) }
    val startKey = remember(licenseState.licenseStartMillis) { dayStartKey(licenseState.licenseStartMillis) }
    val expiryKey = remember(licenseState.licenseExpiryMillis) { dayStartKey(licenseState.licenseExpiryMillis) }
    val warningStartMillis = remember(licenseState.licenseExpiryMillis) {
        (licenseState.licenseExpiryMillis - 7L * 86_400_000L).coerceAtLeast(0L)
    }

    val dayHeaders = listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = RoyalBlue)
                    Spacer(Modifier.width(8.dp))
                    Text("تقويم التراخيص والصلاحية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 0) {
                                displayMonth = 11
                                displayYear -= 1
                            } else {
                                displayMonth -= 1
                            }
                        },
                        modifier = Modifier.testTag("calendar_prev_month")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "الشهر السابق")
                    }
                    Text(monthTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    IconButton(
                        onClick = {
                            if (displayMonth == 11) {
                                displayMonth = 0
                                displayYear += 1
                            } else {
                                displayMonth += 1
                            }
                        },
                        modifier = Modifier.testTag("calendar_next_month")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "الشهر التالي")
                    }
                }
            }

            // Weekday row
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Month cells
            val totalSlots = firstDayOffset + daysInMonth
            val rows = (totalSlots + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - firstDayOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellKey = Triple(displayYear, displayMonth, dayNum)
                                val cellMillis = Calendar.getInstance().apply {
                                    set(displayYear, displayMonth, dayNum, 12, 0, 0)
                                }.timeInMillis

                                val isExpiry = cellKey == expiryKey
                                val isStart = cellKey == startKey
                                val isToday = cellKey == todayKey
                                val isWarning = !isExpiry && licenseState.licenseExpiryMillis > 0L &&
                                    cellMillis in warningStartMillis..licenseState.licenseExpiryMillis

                                val bgColor = when {
                                    isExpiry -> CrimsonAlert
                                    isStart -> RoyalBlue
                                    isWarning -> AmberGold.copy(alpha = 0.25f)
                                    isToday -> EmeraldDark.copy(alpha = 0.2f)
                                    else -> Color.Transparent
                                }
                                val textColor = when {
                                    isExpiry || isStart -> Color.White
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                val border = if (isToday && !isExpiry && !isStart) {
                                    BorderStroke(1.5.dp, EmeraldDark)
                                } else null

                                Surface(
                                    shape = CircleShape,
                                    color = bgColor,
                                    border = border,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isToday || isExpiry || isStart) FontWeight.ExtraBold else FontWeight.Medium,
                                            color = textColor
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }

            // Legend + exact dates summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalendarLegendDot("اليوم", EmeraldDark)
                CalendarLegendDot("بداية الترخيص", RoyalBlue)
                CalendarLegendDot("فترة التنبيه", AmberGold)
                CalendarLegendDot("تاريخ الانتهاء", CrimsonAlert)
            }

            Surface(
                color = (if (licenseState.isLicenseExpired) CrimsonAlert else EmeraldDark).copy(alpha = 0.09f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "الخطة: ${licenseState.licenseType} • البداية: ${licenseState.licenseStartDateText} • الانتهاء: ${licenseState.licenseExpiryDateText}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (licenseState.isLicenseExpired) {
                            "الحالة: منتهي الصلاحية — يتوقف التطبيق تماماً حتى يتم التجديد"
                        } else if (licenseState.isActivated) {
                            "الحالة: ترخيص ساري (متبقي ${licenseState.licenseDaysRemaining} يوم)"
                        } else {
                            "الحالة: فترة تجربة (${licenseState.trialDaysRemaining} يوم / ${licenseState.trialSalesRemaining} فاتورة)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (licenseState.isLicenseExpired) CrimsonAlert else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
