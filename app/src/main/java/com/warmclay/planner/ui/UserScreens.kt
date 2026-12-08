package com.warmclay.planner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmclay.planner.data.User
import com.warmclay.planner.ui.theme.ClayColors

val AvatarChoices = listOf("🐻", "🦊", "🐰", "🐱", "🐼", "🐨", "🦁", "🐯", "🐶", "🐧", "🌻", "🍊")

/** 注册表单：名字 + 头像 + 底色。 */
@Composable
fun UserForm(submitText: String, existingNames: List<String>, onSubmit: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf(AvatarChoices.first()) }
    var colorIndex by remember { mutableIntStateOf(0) }
    val trimmed = name.trim()
    val duplicated = existingNames.any { it == trimmed }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(User(0, trimmed, avatar, colorIndex), 64.dp, elevation = 8.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                FieldLabel("名字")
                ClayTextField(name, { name = it.take(12) }, "例如：小陶、工作号")
            }
        }
        if (duplicated) {
            Text("这个名字已经存在啦", color = ClayColors.Urgent, fontSize = 12.sp, modifier = Modifier.padding(start = 84.dp, top = 6.dp))
        }
        Spacer(Modifier.height(18.dp))
        FieldLabel("头像")
        AvatarChoices.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                row.forEach { a ->
                    val sel = a == avatar
                    val cellMod = Modifier.size(44.dp)
                    if (sel) {
                        ClayBox(cellMod, color = ClayColors.AvatarPalette[colorIndex], radius = 16.dp, elevation = 6.dp, contentAlignment = Alignment.Center, onClick = { avatar = a }) {
                            Text(a, fontSize = 22.sp)
                        }
                    } else {
                        Box(
                            cellMod.claySunken(radius = 16.dp)
                                .clickable(remember { MutableInteractionSource() }, null) { avatar = a },
                            contentAlignment = Alignment.Center,
                        ) { Text(a, fontSize = 20.sp) }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        FieldLabel("底色")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ClayColors.AvatarPalette.forEachIndexed { i, c ->
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(c)
                        .then(if (i == colorIndex) Modifier.border(3.dp, ClayColors.PrimaryDeep, CircleShape) else Modifier)
                        .clickable(remember { MutableInteractionSource() }, null) { colorIndex = i }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        ClayButton(
            submitText,
            Modifier.fillMaxWidth(),
            enabled = trimmed.isNotEmpty() && !duplicated,
        ) { onSubmit(trimmed, avatar, colorIndex) }
    }
}

/** 首次启动 / 没有选中用户时的注册页。 */
@Composable
fun RegisterScreen(users: List<User>, onCreate: (String, String, Int) -> Unit, onPick: (Long) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        ClayBox(Modifier.size(84.dp).align(Alignment.CenterHorizontally), color = ClayColors.Primary, radius = 30.dp, elevation = 12.dp, contentAlignment = Alignment.Center) {
            Text("🗓️", fontSize = 40.sp)
        }
        Spacer(Modifier.height(20.dp))
        Text("暖陶日程", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = ClayColors.Ink, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Text(
            "数据只保存在这台手机上，不联网\n每个身份的日程彼此独立",
            fontSize = 13.sp, color = ClayColors.InkSoft, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Spacer(Modifier.height(26.dp))

        if (users.isNotEmpty()) {
            FieldLabel("选择已有身份")
            users.forEach { u ->
                ClayBox(Modifier.fillMaxWidth().padding(vertical = 6.dp), radius = 22.dp, onClick = { onPick(u.id) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(u, 40.dp, elevation = 4.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(u.name, fontSize = 16.sp, color = ClayColors.Ink, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        ClayBox(Modifier.fillMaxWidth(), radius = 30.dp, elevation = 10.dp) {
            Column(Modifier.padding(20.dp)) {
                Text("注册新身份", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ClayColors.Ink)
                Spacer(Modifier.height(14.dp))
                UserForm("创建并进入", users.map { it.name }, onCreate)
            }
        }
    }
}

/** 底部面板：切换 / 新建 / 删除身份。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserSheet(
    users: List<User>,
    currentId: Long?,
    onSwitch: (Long) -> Unit,
    onAdd: (String, String, Int) -> Unit,
    onDelete: (User) -> Unit,
    onDismiss: () -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<User?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ClayColors.Bg,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
        ) {
            Text("切换身份", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ClayColors.Ink)
            Text("不同身份的日程互不可见", fontSize = 12.sp, color = ClayColors.InkSoft, modifier = Modifier.padding(top = 2.dp))
            Spacer(Modifier.height(16.dp))
            users.forEach { u ->
                val isCurrent = u.id == currentId
                ClayBox(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    color = if (isCurrent) ClayColors.Surface else ClayColors.Bg,
                    radius = 22.dp,
                    elevation = if (isCurrent) 8.dp else 4.dp,
                    onClick = { onSwitch(u.id) },
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(u, 42.dp, elevation = 4.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(u.name, fontSize = 16.sp, color = ClayColors.Ink, fontWeight = FontWeight.SemiBold)
                            if (isCurrent) Text("当前使用中", fontSize = 11.sp, color = ClayColors.PrimaryDeep)
                        }
                        if (isCurrent) {
                            Icon(Icons.Rounded.Check, null, tint = ClayColors.PrimaryDeep)
                            Spacer(Modifier.width(8.dp))
                        }
                        ClayIconButton(Icons.Rounded.Delete, "删除身份", size = 36.dp, tint = ClayColors.InkSoft, elevation = 3.dp) { toDelete = u }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            if (adding) {
                ClayBox(Modifier.fillMaxWidth(), radius = 26.dp, elevation = 8.dp) {
                    Column(Modifier.padding(18.dp)) {
                        Text("新建身份", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ClayColors.Ink)
                        Spacer(Modifier.height(12.dp))
                        UserForm("创建并切换", users.map { it.name }) { n, a, c ->
                            adding = false
                            onAdd(n, a, c)
                        }
                    }
                }
            } else {
                ClayBox(
                    Modifier.fillMaxWidth().height(54.dp),
                    color = ClayColors.Honey, radius = 20.dp,
                    onClick = { adding = true }, contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Add, null, tint = ClayColors.Ink)
                        Spacer(Modifier.width(6.dp))
                        Text("新建身份", color = ClayColors.Ink, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    toDelete?.let { u ->
        ConfirmDialog(
            title = "删除身份",
            text = "将删除「${u.name}」及其全部日程，且无法恢复。",
            confirm = "删除",
            onDismiss = { toDelete = null },
            onConfirm = { toDelete = null; onDelete(u) },
        )
    }
}
