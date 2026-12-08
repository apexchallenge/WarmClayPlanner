package com.warmclay.planner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmclay.planner.data.Priority
import com.warmclay.planner.ui.theme.ClayColors
import com.warmclay.planner.ui.theme.color
import java.time.LocalDate
import java.time.YearMonth

/** 日历格子上的小标记。 */
data class DayMarks(
    val pending: List<Priority> = emptyList(),
    val allDone: Boolean = false,
    val hasSystem: Boolean = false,
)

private val WeekLabels = listOf("一", "二", "三", "四", "五", "六", "日")

private fun weekStart(d: LocalDate): LocalDate = d.minusDays((d.dayOfWeek.value - 1).toLong())

private fun monthGrid(month: YearMonth): List<LocalDate> {
    val first = month.atDay(1)
    val start = weekStart(first)
    val offset = first.dayOfWeek.value - 1
    val cells = ((offset + month.lengthOfMonth() + 6) / 7) * 7
    return (0 until cells).map { start.plusDays(it.toLong()) }
}

@Composable
fun ClayCalendar(
    month: YearMonth,
    selected: LocalDate,
    today: LocalDate,
    expanded: Boolean,
    marks: (LocalDate) -> DayMarks,
    onSelect: (LocalDate) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleExpand: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val shownMonth = if (expanded) month else YearMonth.from(selected)
    ClayBox(modifier.fillMaxWidth(), color = ClayColors.Surface, radius = 28.dp, elevation = 9.dp) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = if (onToggleExpand != null) 4.dp else 14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ClayIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "上一页", size = 36.dp, elevation = 4.dp, onClick = onPrev)
                Text(
                    "${shownMonth.year}年${shownMonth.monthValue}月",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = ClayColors.Ink,
                )
                ClayIconButton(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "下一页", size = 36.dp, elevation = 4.dp, onClick = onNext)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                WeekLabels.forEachIndexed { i, l ->
                    Text(
                        l,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        color = if (i >= 5) ClayColors.Weekend else ClayColors.InkSoft,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            val days = if (expanded) monthGrid(month) else (0..6).map { weekStart(selected).plusDays(it.toLong()) }
            days.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { d ->
                        DayCell(
                            day = d,
                            inMonth = !expanded || YearMonth.from(d) == month,
                            isSelected = d == selected,
                            isToday = d == today,
                            marks = marks(d),
                            onClick = { onSelect(d) },
                        )
                    }
                }
            }
            if (onToggleExpand != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clickable(remember { MutableInteractionSource() }, null) { onToggleExpand() },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = ClayColors.InkSoft,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(if (expanded) "收起为周视图" else "展开月历", fontSize = 12.sp, color = ClayColors.InkSoft)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    day: LocalDate,
    inMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    marks: DayMarks,
    onClick: () -> Unit,
) {
    Column(
        Modifier
            .weight(1f)
            .height(56.dp)
            .alpha(if (inMonth) 1f else 0.38f)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val numberColor = when {
            isSelected -> Color.White
            day.dayOfWeek.value >= 6 -> ClayColors.Weekend
            else -> ClayColors.Ink
        }
        val number: @Composable () -> Unit = {
            Text(
                day.dayOfMonth.toString(),
                color = numberColor,
                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                fontSize = 15.sp,
            )
        }
        when {
            isSelected -> ClayBox(
                Modifier.size(36.dp), color = ClayColors.Primary, radius = 13.dp, elevation = 5.dp,
                contentAlignment = Alignment.Center,
            ) { number() }

            isToday -> Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .border(2.dp, ClayColors.Primary, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) { number() }

            else -> Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) { number() }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.height(6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            marks.pending.take(3).forEach { p -> Dot(p.color) }
            if (marks.pending.isEmpty() && marks.allDone) Dot(ClayColors.StatusDone)
            if (marks.hasSystem) {
                Box(
                    Modifier
                        .size(5.dp)
                        .border(1.2.dp, ClayColors.InkSoft, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun Dot(c: Color) {
    Box(
        Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(c)
    )
}
