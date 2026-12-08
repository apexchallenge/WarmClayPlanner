package com.warmclay.planner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.warmclay.planner.data.Priority
import com.warmclay.planner.data.Repeat
import com.warmclay.planner.data.Schedule
import com.warmclay.planner.data.ScheduleDraft
import com.warmclay.planner.data.Status
import com.warmclay.planner.ui.theme.ClayColors
import com.warmclay.planner.ui.theme.color
import java.time.LocalDate
import java.time.YearMonth

/** 打开编辑面板的目标：schedule 为 null 表示新建；day 为当前查看日期。 */
data class EditTarget(val schedule: Schedule?, val day: LocalDate, val status: Status)

fun formatMinute(m: Int): String = "%02d:%02d".format(m / 60, m % 60)

fun formatDay(d: LocalDate): String {
    val w = listOf("一", "二", "三", "四", "五", "六", "日")[d.dayOfWeek.value - 1]
    return "${d.year}年${d.monthValue}月${d.dayOfMonth}日 周$w"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScheduleSheet(
    target: EditTarget,
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (ScheduleDraft) -> Unit,
    onDelete: (Schedule) -> Unit,
) {
    val s = target.schedule
    var title by remember { mutableStateOf(s?.title ?: "") }
    var note by remember { mutableStateOf(s?.note ?: "") }
    var date by remember { mutableStateOf(s?.let { LocalDate.ofEpochDay(it.startDay) } ?: target.day) }
    var minute by remember { mutableStateOf(s?.minuteOfDay) }
    var priority by remember { mutableStateOf(s?.priority ?: Priority.NORMAL) }
    var repeat by remember { mutableStateOf(s?.repeat ?: Repeat.ONCE) }
    var status by remember { mutableStateOf(target.status) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ClayColors.Bg,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 44.dp, height = 5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ClayColors.Sunken)
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (s == null) "新建日程" else "编辑日程",
                    fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ClayColors.Ink,
                    modifier = Modifier.weight(1f),
                )
                if (s != null) {
                    ClayIconButton(Icons.Rounded.Delete, "删除", size = 40.dp, tint = ClayColors.Urgent) { confirmDelete = true }
                }
            }
            Spacer(Modifier.height(18.dp))

            FieldLabel("标题")
            ClayTextField(title, { title = it.take(40) }, "要做什么？")
            Spacer(Modifier.height(14.dp))
            FieldLabel("备注（可选）")
            ClayTextField(note, { note = it.take(200) }, "补充说明…", singleLine = false, minLines = 2)
            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1.35f)) {
                    FieldLabel(if (repeat == Repeat.ONCE) "日期" else "开始日期")
                    ClayBox(Modifier.fillMaxWidth().height(52.dp), radius = 18.dp, elevation = 6.dp, onClick = { showDate = true }) {
                        Row(Modifier.padding(horizontal = 14.dp).align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DateRange, null, tint = ClayColors.PrimaryDeep, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("${date.monthValue}月${date.dayOfMonth}日 周${"一二三四五六日"[date.dayOfWeek.value - 1]}", color = ClayColors.Ink, fontSize = 15.sp)
                        }
                    }
                }
                Column(Modifier.weight(1f)) {
                    FieldLabel("时间")
                    ClayBox(Modifier.fillMaxWidth().height(52.dp), radius = 18.dp, elevation = 6.dp, onClick = { showTime = true }) {
                        Text(
                            minute?.let { formatMinute(it) } ?: "不定时",
                            color = if (minute == null) ClayColors.InkSoft else ClayColors.Ink,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 14.dp).align(Alignment.CenterStart),
                        )
                    }
                }
            }
            if (minute != null) {
                TextButton(onClick = { minute = null }, modifier = Modifier.align(Alignment.End)) {
                    Icon(Icons.Rounded.Close, null, tint = ClayColors.PrimaryDeep, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("改为不定时", color = ClayColors.PrimaryDeep, fontSize = 13.sp)
                }
            } else {
                Spacer(Modifier.height(18.dp))
            }

            FieldLabel("优先级")
            ClaySegment(
                Priority.entries, priority, { it.label }, { it.color }, { priority = it },
                sub = { it.hint },
            )
            Spacer(Modifier.height(18.dp))

            FieldLabel("重复")
            ClaySegment(
                Repeat.entries, repeat, { it.label }, { ClayColors.Honey }, { repeat = it },
                sub = { it.hint },
            )
            Spacer(Modifier.height(18.dp))

            val statusDay = if (repeat == Repeat.ONCE) date else target.day
            FieldLabel(if (repeat == Repeat.ONCE) "状态" else "状态（${statusDay.monthValue}月${statusDay.dayOfMonth}日 这一次）")
            ClaySegment(Status.entries, status, { it.label }, { it.color }, { status = it })
            Spacer(Modifier.height(26.dp))

            ClayButton(
                text = if (s == null) "添加日程" else "保存修改",
                modifier = Modifier.fillMaxWidth(),
                enabled = title.isNotBlank(),
            ) {
                onSave(
                    ScheduleDraft(
                        id = s?.id,
                        title = title,
                        note = note,
                        date = date,
                        minuteOfDay = minute,
                        priority = priority,
                        repeat = repeat,
                        status = status,
                        statusDay = statusDay,
                    )
                )
            }
        }
    }

    if (showDate) {
        DatePickDialog(date, today, onDismiss = { showDate = false }) { date = it; showDate = false }
    }
    if (showTime) {
        TimePickDialog(minute, onDismiss = { showTime = false }) { minute = it; showTime = false }
    }
    if (confirmDelete && s != null) {
        ConfirmDialog(
            title = "删除日程",
            text = if (s.repeat == Repeat.ONCE) "确定删除「${s.title}」吗？" else "「${s.title}」是重复日程，将删除全部重复及其状态记录。",
            confirm = "删除",
            onDismiss = { confirmDelete = false },
            onConfirm = { confirmDelete = false; onDelete(s) },
        )
    }
}

@Composable
fun FieldLabel(text: String) {
    Text(
        text,
        fontSize = 13.sp,
        color = ClayColors.InkSoft,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
fun DatePickDialog(initial: LocalDate, today: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.from(initial)) }
    var sel by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss) {
        Box(Modifier.padding(10.dp)) {
            Column(
                Modifier
                    .clay(ClayColors.Bg, 30.dp, 10.dp)
                    .padding(14.dp)
            ) {
                ClayCalendar(
                    month = month,
                    selected = sel,
                    today = today,
                    expanded = true,
                    marks = { DayMarks() },
                    onSelect = { sel = it; month = YearMonth.from(it) },
                    onPrev = { month = month.minusMonths(1) },
                    onNext = { month = month.plusMonths(1) },
                    onToggleExpand = null,
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { sel = today; month = YearMonth.from(today) }) {
                        Text("今天", color = ClayColors.PrimaryDeep)
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("取消", color = ClayColors.InkSoft) }
                    Spacer(Modifier.width(6.dp))
                    ClayButton("确定", Modifier.width(96.dp)) { onPick(sel) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickDialog(initial: Int?, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val base = initial ?: (9 * 60)
    val state = rememberTimePickerState(initialHour = base / 60, initialMinute = base % 60, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClayColors.Bg,
        shape = RoundedCornerShape(30.dp),
        confirmButton = {
            TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) {
                Text("确定", color = ClayColors.PrimaryDeep, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = ClayColors.InkSoft) }
        },
        title = { Text("选择时间", color = ClayColors.Ink) },
        text = { TimePicker(state = state) },
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClayColors.Bg,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, color = ClayColors.Ink, fontWeight = FontWeight.Bold) },
        text = { Text(text, color = ClayColors.Ink) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirm, color = ClayColors.Urgent, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = ClayColors.InkSoft) }
        },
    )
}
