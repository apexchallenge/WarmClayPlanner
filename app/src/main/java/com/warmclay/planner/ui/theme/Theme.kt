package com.warmclay.planner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.warmclay.planner.data.Priority
import com.warmclay.planner.data.Status

/** 暖色黏土调色板。 */
object ClayColors {
    val Bg = Color(0xFFF8EBDD)          // 奶油米
    val Surface = Color(0xFFFCF3EA)     // 黏土浅面
    val Sunken = Color(0xFFF1E0CF)      // 凹陷输入区
    val Ink = Color(0xFF5A3B2A)         // 深可可文字
    val InkSoft = Color(0xFF9C7B66)     // 次要文字
    val Primary = Color(0xFFEE9B6E)     // 蜜桃橙
    val PrimaryDeep = Color(0xFFD9794A) // 赤陶
    val Honey = Color(0xFFF5C26B)       // 蜂蜜黄
    val Weekend = Color(0xFFD9886A)

    val Urgent = Color(0xFFE9765E)      // 紧急：珊瑚红
    val Normal = Color(0xFFF2B562)      // 常规：琥珀
    val Flexible = Color(0xFFB4C796)    // 可延后：鼠尾草绿

    val StatusPending = Color(0xFFEBDCCB)
    val StatusDoing = Color(0xFFF7BB7A)
    val StatusDone = Color(0xFFB6D19A)

    val ShadowDark = Color(0xB3D2B396)
    val ShadowLight = Color(0xE6FFFFFF)

    val AvatarPalette = listOf(
        Color(0xFFF6B59B), Color(0xFFF7CE8A), Color(0xFFC9D9A5),
        Color(0xFFF2A7A0), Color(0xFFE6C3A6), Color(0xFFB9D5C8),
    )
}

val Priority.color: Color
    get() = when (this) {
        Priority.URGENT -> ClayColors.Urgent
        Priority.NORMAL -> ClayColors.Normal
        Priority.FLEXIBLE -> ClayColors.Flexible
    }

val Status.color: Color
    get() = when (this) {
        Status.PENDING -> ClayColors.StatusPending
        Status.DOING -> ClayColors.StatusDoing
        Status.DONE -> ClayColors.StatusDone
    }

@Composable
fun ClayTheme(content: @Composable () -> Unit) {
    val scheme = lightColorScheme(
        primary = ClayColors.PrimaryDeep,
        onPrimary = Color.White,
        primaryContainer = ClayColors.Primary,
        onPrimaryContainer = Color.White,
        secondary = ClayColors.Honey,
        onSecondary = ClayColors.Ink,
        secondaryContainer = ClayColors.StatusDoing,
        onSecondaryContainer = ClayColors.Ink,
        tertiaryContainer = ClayColors.Honey,
        onTertiaryContainer = ClayColors.Ink,
        background = ClayColors.Bg,
        onBackground = ClayColors.Ink,
        surface = ClayColors.Surface,
        onSurface = ClayColors.Ink,
        surfaceVariant = ClayColors.Sunken,
        onSurfaceVariant = ClayColors.InkSoft,
        surfaceContainerLowest = ClayColors.Surface,
        surfaceContainerLow = ClayColors.Surface,
        surfaceContainer = ClayColors.Surface,
        surfaceContainerHigh = ClayColors.Bg,
        surfaceContainerHighest = ClayColors.Sunken,
        outline = ClayColors.InkSoft,
        outlineVariant = ClayColors.Sunken,
    )
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
