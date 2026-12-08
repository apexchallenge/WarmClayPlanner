package com.warmclay.planner.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmclay.planner.PlannerViewModel
import com.warmclay.planner.data.Occurrence
import com.warmclay.planner.data.Repeat
import com.warmclay.planner.data.Status
import com.warmclay.planner.data.SysEvent
import com.warmclay.planner.data.User
import com.warmclay.planner.data.occurrenceOrder
import com.warmclay.planner.data.occurrencesOn
import com.warmclay.planner.ui.theme.ClayColors
import com.warmclay.planner.ui.theme.color
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PlannerApp(vm: PlannerViewModel) {
    val loaded by vm.loaded.collectAsState()
    val users by vm.users.collectAsState()
    val currentId by vm.currentUserId.collectAsState()
    Box(Modifier.fillMaxSize().background(ClayColors.Bg)) {
        val user = users.firstOrNull { it.id == currentId }
        when {
            !loaded -> Unit
            user == null -> RegisterScreen(users, onCreate = vm::addUser, onPick = vm::switchUser)
            else -> HomeScreen(vm, user, users)
        }
    }
}

@Composable
fun HomeScreen(vm: PlannerViewModel, user: User, users: List<User>) {
    val schedules by vm.schedules.collectAsState()
    val statuses by vm.statuses.collectAsState()
    val selected by vm.selectedDate.collectAsState()
    val month by vm.visibleMonth.collectAsState()
    val today by vm.today.collectAsState()
    val sysEvents by vm.sysEvents.collectAsState()
    val sysEnabled by vm.sysCalendarEnabled.collectAsState()
    val sysDenied by vm.sysCalendarDenied.collectAsState()

    var expanded by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EditTarget?>(null) }
    var showUsers by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.onCalendarPermissionResult(it)
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (vm.consumeFirstCalendarAsk()) permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
    }

    val occurrences = remember(schedules, statuses, selected) {
        occurrencesOn(selected, schedules, statuses).sortedWith(occurrenceOrder)
    }
    val daySys = if (sysEnabled) sysEvents[selected].orEmpty() else emptyList()
    val marks: (LocalDate) -> DayMarks = { d ->
        val occ = occurrencesOn(d, schedules, statuses)
        DayMarks(
            pending = occ.filter { it.status != Status.DONE }.map { it.schedule.priority }.distinct().sorted(),
            allDone = occ.isNotEmpty() && occ.all { it.status == Status.DONE },
            hasSystem = sysEnabled && !sysEvents[d].isNullOrEmpty(),
        )
    }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = topInset + 14.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                Header(user, today, onAvatar = { showUsers = true }, onSettings = { showSettings = true })
            }
            item(key = "calendar") {
                ClayCalendar(
                    month = month,
                    selected = selected,
                    today = today,
                    expanded = expanded,
                    marks = marks,
                    onSelect = vm::selectDate,
                    onPrev = { if (expanded) vm.shiftMonth(-1) else vm.selectDate(selected.minusWeeks(1)) },
                    onNext = { if (expanded) vm.shiftMonth(1) else vm.selectDate(selected.plusWeeks(1)) },
                    onToggleExpand = {
                        expanded = !expanded
                        if (expanded) vm.selectDate(selected)
                    },
                )
            }
            item(key = "summary") { Summary(occurrences) }
            item(key = "title") {
                SectionTitle(
                    title = if (selected == today) "今天的日程" else "${selected.monthValue}月${selected.dayOfMonth}日的日程",
                    trailing = if (selected != today) "回到今天" else null,
                    onTrailing = vm::backToToday,
                )
            }
            if (occurrences.isEmpty()) {
                item(key = "empty") { EmptyCard() }
            }
            items(occurrences, key = { "s${it.schedule.id}" }) { occ ->
                ScheduleCard(
                    occ = occ,
                    onClick = { editing = EditTarget(occ.schedule, selected, occ.status) },
                    onStatus = { vm.setStatus(occ.schedule.id, occ.day, it) },
                )
            }
            if (daySys.isNotEmpty()) {
                item(key = "sysTitle") { SectionTitle("系统日历", trailing = "只读", onTrailing = null) }
                items(daySys, key = { "e${it.id}_${it.begin}" }) { SysEventCard(it) }
            }
        }

        ClayBox(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = 24.dp)
                .size(64.dp),
            color = ClayColors.Primary,
            radius = 24.dp,
            elevation = 12.dp,
            contentAlignment = Alignment.Center,
            onClick = { editing = EditTarget(null, selected, Status.PENDING) },
        ) {
            Icon(Icons.Rounded.Add, "添加日程", tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }

    editing?.let { target ->
        key(target) {
            EditScheduleSheet(
                target = target,
                today = today,
                onDismiss = { editing = null },
                onSave = { vm.saveSchedule(it); editing = null },
                onDelete = { vm.deleteSchedule(it.id); editing = null },
            )
        }
    }

    if (showUsers) {
        UserSheet(
            users = users,
            currentId = user.id,
            onSwitch = { vm.switchUser(it); showUsers = false },
            onAdd = { n, a, c -> vm.addUser(n, a, c); showUsers = false },
            onDelete = { vm.deleteUser(it.id) },
            onDismiss = { showUsers = false },
        )
    }

    if (showSettings) {
        SettingsDialog(
            enabled = sysEnabled && vm.hasCalendarPermission(),
            denied = sysDenied,
            onToggle = { on ->
                when {
                    !on -> vm.setSysCalendarEnabled(false)
                    vm.hasCalendarPermission() -> vm.setSysCalendarEnabled(true)
                    else -> permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                }
            },
            onOpenAppSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
            onDismiss = { showSettings = false },
        )
    }
}

private val headerDateFormat = DateTimeFormatter.ofPattern("M月d日 EEEE", java.util.Locale.CHINA)

private fun greeting(): String = when (LocalTime.now().hour) {
    in 0..5 -> "夜深了"
    in 6..10 -> "早上好"
    in 11..13 -> "中午好"
    in 14..17 -> "下午好"
    else -> "晚上好"
}

@Composable
private fun Header(user: User, today: LocalDate, onAvatar: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Avatar(user, 52.dp, onClick = onAvatar)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "${greeting()}，${user.name}",
                fontSize = 21.sp, fontWeight = FontWeight.Bold, color = ClayColors.Ink,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(today.format(headerDateFormat), fontSize = 13.sp, color = ClayColors.InkSoft)
        }
        ClayIconButton(Icons.Rounded.Settings, "设置", onClick = onSettings)
    }
}

@Composable
private fun Summary(occ: List<Occurrence>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Status.entries.forEach { st ->
            val n = occ.count { it.status == st }
            ClayBox(Modifier.weight(1f).height(72.dp), color = st.color, radius = 22.dp, elevation = 7.dp) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text("$n", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ClayColors.Ink)
                    Text(st.label, fontSize = 12.sp, color = ClayColors.Ink.copy(alpha = 0.75f))
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, trailing: String?, onTrailing: (() -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ClayColors.Ink, modifier = Modifier.weight(1f))
        if (trailing != null) {
            if (onTrailing != null) {
                ClayBox(color = ClayColors.Honey, radius = 14.dp, elevation = 4.dp, onClick = onTrailing) {
                    Text(trailing, fontSize = 12.sp, color = ClayColors.Ink, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            } else {
                Text(trailing, fontSize = 12.sp, color = ClayColors.InkSoft)
            }
        }
    }
}

@Composable
private fun EmptyCard() {
    ClayBox(Modifier.fillMaxWidth(), radius = 26.dp, elevation = 6.dp) {
        Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌤️", fontSize = 36.sp)
            Spacer(Modifier.height(8.dp))
            Text("这一天还没有安排", fontSize = 15.sp, color = ClayColors.Ink, fontWeight = FontWeight.SemiBold)
            Text("点右下角的 + 添加日程", fontSize = 12.sp, color = ClayColors.InkSoft, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun ScheduleCard(occ: Occurrence, onClick: () -> Unit, onStatus: (Status) -> Unit) {
    val s = occ.schedule
    val done = occ.status == Status.DONE
    ClayBox(Modifier.fillMaxWidth(), radius = 24.dp, elevation = 8.dp, onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 7.dp, height = 44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(s.priority.color)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    s.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (done) ClayColors.InkSoft else ClayColors.Ink,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tag(s.priority.label, s.priority.color)
                    if (s.repeat != Repeat.ONCE) Tag("↻ ${s.repeat.label}", ClayColors.Honey)
                    Text(s.minuteOfDay?.let { formatMinute(it) } ?: "不定时", fontSize = 12.sp, color = ClayColors.InkSoft)
                }
                if (s.note.isNotBlank()) {
                    Text(
                        s.note, fontSize = 12.sp, color = ClayColors.InkSoft,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            StatusPill(occ.status, onStatus)
        }
    }
}

@Composable
private fun StatusPill(status: Status, onStatus: (Status) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        ClayBox(color = status.color, radius = 16.dp, elevation = 5.dp, onClick = { menuOpen = true }) {
            Text(
                "${status.label} ▾",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ClayColors.Ink,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            Status.entries.forEach { st ->
                DropdownMenuItem(
                    text = { Text(st.label, color = ClayColors.Ink, fontWeight = if (st == status) FontWeight.Bold else FontWeight.Normal) },
                    leadingIcon = {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(st.color))
                    },
                    onClick = { menuOpen = false; onStatus(st) },
                )
            }
        }
    }
}

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
private fun SysEventCard(ev: SysEvent) {
    val zone = ZoneId.systemDefault()
    val time = if (ev.allDay) "全天" else {
        val b = Instant.ofEpochMilli(ev.begin).atZone(zone)
        val e = Instant.ofEpochMilli(ev.end).atZone(zone)
        "${b.format(timeFormat)} – ${e.format(timeFormat)}"
    }
    val dot = if (ev.color != 0) Color(ev.color) else ClayColors.Honey
    ClayBox(Modifier.fillMaxWidth(), color = ClayColors.Bg, radius = 20.dp, elevation = 4.dp) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(ev.title, fontSize = 14.sp, color = ClayColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(time, ev.calendarName).filter { it.isNotBlank() }.joinToString(" · "),
                    fontSize = 11.sp, color = ClayColors.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    enabled: Boolean,
    denied: Boolean,
    onToggle: (Boolean) -> Unit,
    onOpenAppSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ClayColors.Bg,
        shape = RoundedCornerShape(28.dp),
        title = { Text("设置", color = ClayColors.Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("显示系统日历事件", color = ClayColors.Ink, fontWeight = FontWeight.SemiBold)
                        Text("只读取手机日历（含节假日订阅），不修改、不上传", fontSize = 12.sp, color = ClayColors.InkSoft)
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = enabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = ClayColors.Primary,
                            checkedThumbColor = Color.White,
                            uncheckedTrackColor = ClayColors.Sunken,
                            uncheckedThumbColor = ClayColors.InkSoft,
                            uncheckedBorderColor = ClayColors.Sunken,
                        ),
                    )
                }
                if (denied && !enabled) {
                    Spacer(Modifier.height(10.dp))
                    Text("日历权限被拒绝。如系统不再弹窗，请到系统设置中手动开启。", fontSize = 12.sp, color = ClayColors.Urgent)
                    TextButton(onClick = onOpenAppSettings) {
                        Text("前往系统设置", color = ClayColors.PrimaryDeep)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("· 日期与时间取自本机系统时钟\n· 所有数据仅保存在本机，App 无网络权限", fontSize = 12.sp, color = ClayColors.InkSoft)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("完成", color = ClayColors.PrimaryDeep, fontWeight = FontWeight.Bold) }
        },
    )
}
