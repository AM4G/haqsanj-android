package ir.hsai.app.ui.screens.deadlines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ir.hsai.app.ui.components.JalaliDate
import ir.hsai.app.ui.components.JalaliDateUtils
import ir.hsai.app.ui.components.toAsciiDigits
import ir.hsai.app.ui.components.toPersianDigits
import ir.hsai.app.ui.theme.CardBorder
import ir.hsai.app.ui.theme.CardBorderSubtle
import ir.hsai.app.ui.theme.Gold
import ir.hsai.app.ui.theme.GoldSoft
import ir.hsai.app.ui.theme.Ink
import ir.hsai.app.ui.theme.Panel
import ir.hsai.app.ui.theme.Panel2
import ir.hsai.app.ui.theme.TextMain
import ir.hsai.app.ui.theme.TextMuted
import java.time.LocalDate
import java.util.Locale

@Composable
fun JalaliDatePickerDialog(
    initialIsoDate: String? = null,
    onDateSelected: (jalali: JalaliDate, isoGregorian: String, formattedJalali: String) -> Unit,
    onDismiss: () -> Unit
) {
    val today = remember { JalaliDateUtils.currentJalaliDate() }
    val initialJalali = remember(initialIsoDate) {
        parseInitialIsoToJalali(initialIsoDate) ?: today
    }

    var viewYear by remember { mutableIntStateOf(initialJalali.year) }
    var viewMonth by remember { mutableIntStateOf(initialJalali.month) }
    var selectedYear by remember { mutableIntStateOf(initialJalali.year) }
    var selectedMonth by remember { mutableIntStateOf(initialJalali.month) }
    var selectedDay by remember { mutableIntStateOf(initialJalali.day) }

    val monthLength = JalaliDateUtils.jalaliMonthLength(viewYear, viewMonth)
    val firstDayOffset = remember(viewYear, viewMonth) {
        val g = JalaliDateUtils.jalaliToGregorian(viewYear, viewMonth, 1)
        (g.dayOfWeek.value + 1) % 7
    }
    val totalCells = ((firstDayOffset + monthLength + 6) / 7) * 7
    val selectedDateObj = JalaliDate(
        year = selectedYear,
        month = selectedMonth,
        day = selectedDay.coerceAtMost(JalaliDateUtils.jalaliMonthLength(selectedYear, selectedMonth))
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Panel,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "انتخاب تاریخ سررسید (شمسی)",
                    color = GoldSoft,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = JalaliDateUtils.formatJalaliLong(selectedDateObj),
                    color = TextMain,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                HorizontalDivider(color = CardBorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            if (viewMonth == 1) {
                                viewMonth = 12
                                viewYear -= 1
                            } else {
                                viewMonth -= 1
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "ماه قبل",
                            tint = GoldSoft
                        )
                    }
                    Text(
                        text = "${JalaliDateUtils.jalaliMonthName(viewMonth)} ${toPersianDigits(viewYear)}",
                        color = TextMain,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = {
                            if (viewMonth == 12) {
                                viewMonth = 1
                                viewYear += 1
                            } else {
                                viewMonth += 1
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "ماه بعد",
                            tint = GoldSoft
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { viewYear -= 1 }) {
                        Text("سال قبل", color = TextMuted, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(
                        onClick = {
                            viewYear = today.year
                            viewMonth = today.month
                            selectedYear = today.year
                            selectedMonth = today.month
                            selectedDay = today.day
                        }
                    ) {
                        Text("امروز", color = GoldSoft, style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(onClick = { viewYear += 1 }) {
                        Text("سال بعد", color = TextMuted, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEach { dayName ->
                        Text(
                            text = dayName,
                            color = TextMuted,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val rows = totalCells / 7
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstDayOffset + 1
                                if (dayNum in 1..monthLength) {
                                    val isSelected = viewYear == selectedYear &&
                                        viewMonth == selectedMonth &&
                                        dayNum == selectedDay
                                    val isToday = viewYear == today.year &&
                                        viewMonth == today.month &&
                                        dayNum == today.day

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .clickable {
                                                selectedYear = viewYear
                                                selectedMonth = viewMonth
                                                selectedDay = dayNum
                                            },
                                        shape = CircleShape,
                                        color = when {
                                            isSelected -> Gold
                                            isToday -> Panel2
                                            else -> Color.Transparent
                                        },
                                        border = if (isToday && !isSelected) {
                                            BorderStroke(1.dp, Gold.copy(alpha = 0.6f))
                                        } else {
                                            null
                                        }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = toPersianDigits(dayNum),
                                                color = if (isSelected) Ink else TextMain,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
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

                HorizontalDivider(color = CardBorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("انصراف", color = TextMuted, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val clampedDay = selectedDay.coerceAtMost(
                                JalaliDateUtils.jalaliMonthLength(selectedYear, selectedMonth)
                            )
                            val finalJalali = JalaliDate(selectedYear, selectedMonth, clampedDay)
                            val iso = JalaliDateUtils.formatIsoGregorian(selectedYear, selectedMonth, clampedDay)
                            val formatted = toPersianDigits(
                                String.format(
                                    Locale.US,
                                    "%04d/%02d/%02d",
                                    selectedYear,
                                    selectedMonth,
                                    clampedDay
                                )
                            )
                            onDateSelected(finalJalali, iso, formatted)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold,
                            contentColor = Ink
                        ),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Text(
                            text = "تایید تاریخ",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun parseInitialIsoToJalali(rawIso: String?): JalaliDate? {
    val cleaned = toAsciiDigits(rawIso.orEmpty().trim())
    if (cleaned.length < 10) return null
    return try {
        val local = LocalDate.parse(cleaned.substring(0, 10))
        JalaliDateUtils.gregorianToJalali(local.year, local.monthValue, local.dayOfMonth)
    } catch (_: Exception) {
        null
    }
}
