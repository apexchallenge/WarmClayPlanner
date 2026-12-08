package com.warmclay.planner.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmclay.planner.data.User
import com.warmclay.planner.ui.theme.ClayColors

/**
 * 黏土拟态（Claymorphism）凸起效果：
 * 外层 = 右下深色柔影 + 左上白色高光影；内层 = 左上光泽渐变 + 内描边高光 + 右下内阴影。
 */
fun Modifier.clay(color: Color, radius: Dp = 24.dp, elevation: Dp = 8.dp): Modifier = this
    .drawBehind {
        val r = radius.toPx()
        val e = elevation.toPx()
        if (e > 0.5f) drawIntoCanvas { canvas ->
            val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            p.color = color.toArgb()
            p.setShadowLayer(e * 1.6f, e * 0.7f, e * 0.9f, ClayColors.ShadowDark.toArgb())
            canvas.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, p)
            p.setShadowLayer(e * 1.2f, -e * 0.5f, -e * 0.5f, ClayColors.ShadowLight.toArgb())
            canvas.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, r, r, p)
        }
    }
    .clip(RoundedCornerShape(radius))
    .background(color)
    .drawBehind {
        val r = radius.toPx()
        // 左上光泽 → 右下微暗
        drawRect(
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.38f),
                0.5f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.05f),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
        )
        // 右下内阴影
        val inner = 6.dp.toPx()
        drawRoundRect(
            Brush.linearGradient(
                0.55f to Color.Transparent,
                1f to Color(0x22A0623C),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
            topLeft = Offset(inner / 2, inner / 2),
            size = Size(size.width - inner, size.height - inner),
            cornerRadius = CornerRadius(r),
            style = Stroke(inner),
        )
        // 左上内描边高光
        val sw = 2.dp.toPx()
        drawRoundRect(
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.9f), Color.White.copy(alpha = 0f)),
                start = Offset.Zero,
                end = Offset(size.width * 0.55f, size.height * 0.75f),
            ),
            topLeft = Offset(sw / 2, sw / 2),
            size = Size(size.width - sw, size.height - sw),
            cornerRadius = CornerRadius(r),
            style = Stroke(sw),
        )
    }

/** 黏土凹陷效果（输入框、未选中的分段按钮）。 */
fun Modifier.claySunken(color: Color = ClayColors.Sunken, radius: Dp = 18.dp): Modifier = this
    .clip(RoundedCornerShape(radius))
    .background(color)
    .drawBehind {
        val shade = Color(0x66C9A586)
        drawRect(Brush.verticalGradient(listOf(shade, Color.Transparent), startY = 0f, endY = 12.dp.toPx()))
        drawRect(Brush.horizontalGradient(listOf(shade.copy(alpha = 0.25f), Color.Transparent), startX = 0f, endX = 10.dp.toPx()))
        drawRect(
            Brush.verticalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.7f)),
                startY = size.height - 10.dp.toPx(),
                endY = size.height,
            )
        )
    }

/** 可点击的黏土容器，按下时有回弹缩放与阴影收敛。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClayBox(
    modifier: Modifier = Modifier,
    color: Color = ClayColors.Surface,
    radius: Dp = 24.dp,
    elevation: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "clayScale")
    val elev = if (pressed) elevation * 0.35f else elevation
    var m = modifier
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clay(color, radius, elev)
    if (onClick != null) {
        m = m.combinedClickable(
            interactionSource = interaction,
            indication = null,
            onLongClick = onLongClick,
            onClick = onClick,
        )
    }
    Box(m, contentAlignment = contentAlignment, content = content)
}

@Composable
fun ClayButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ClayColors.Primary,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ClayBox(
        modifier = modifier.height(54.dp).alpha(if (enabled) 1f else 0.5f),
        color = color,
        radius = 20.dp,
        elevation = 8.dp,
        onClick = if (enabled) onClick else null,
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = contentColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun ClayIconButton(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    color: Color = ClayColors.Surface,
    tint: Color = ClayColors.Ink,
    elevation: Dp = 6.dp,
    onClick: () -> Unit,
) {
    ClayBox(
        modifier = modifier.size(size),
        color = color,
        radius = size * 0.38f,
        elevation = elevation,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun ClayTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    Box(
        modifier
            .fillMaxWidth()
            .claySunken()
            .padding(horizontal = 16.dp, vertical = 15.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = ClayColors.InkSoft.copy(alpha = 0.75f), fontSize = 15.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = singleLine,
            minLines = minLines,
            maxLines = if (singleLine) 1 else 5,
            textStyle = TextStyle(color = ClayColors.Ink, fontSize = 15.sp),
            cursorBrush = SolidColor(ClayColors.PrimaryDeep),
        )
    }
}

/** 分段选择：选中项凸起，其余凹陷。 */
@Composable
fun <T> ClaySegment(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    color: (T) -> Color,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    sub: ((T) -> String)? = null,
) {
    androidx.compose.foundation.layout.Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
    ) {
        options.forEach { opt ->
            val isSel = opt == selected
            val cellModifier = Modifier.weight(1f).height(if (sub != null) 58.dp else 46.dp)
            if (isSel) {
                ClayBox(cellModifier, color = color(opt), radius = 16.dp, elevation = 6.dp, onClick = { onSelect(opt) }, contentAlignment = Alignment.Center) {
                    SegmentLabel(label(opt), sub?.invoke(opt), selected = true)
                }
            } else {
                Box(
                    cellModifier
                        .claySunken(radius = 16.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(opt) },
                    contentAlignment = Alignment.Center,
                ) {
                    SegmentLabel(label(opt), sub?.invoke(opt), selected = false)
                }
            }
        }
    }
}

@Composable
private fun SegmentLabel(text: String, sub: String?, selected: Boolean) {
    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text,
            color = if (selected) ClayColors.Ink else ClayColors.InkSoft,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp,
        )
        if (sub != null) {
            Text(sub, color = ClayColors.InkSoft.copy(alpha = if (selected) 0.95f else 0.7f), fontSize = 10.sp)
        }
    }
}

@Composable
fun Avatar(user: User, size: Dp, onClick: (() -> Unit)? = null, elevation: Dp = 6.dp) {
    val c = ClayColors.AvatarPalette[user.colorIndex.mod(ClayColors.AvatarPalette.size)]
    ClayBox(
        Modifier.size(size),
        color = c,
        radius = size / 2,
        elevation = elevation,
        onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Text(user.avatar, fontSize = (size.value * 0.48f).sp)
    }
}

/** 小标签（优先级、重复方式）。 */
@Composable
fun Tag(text: String, color: Color) {
    Box(
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.28f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(text, fontSize = 11.sp, color = ClayColors.Ink, fontWeight = FontWeight.Medium)
    }
}
