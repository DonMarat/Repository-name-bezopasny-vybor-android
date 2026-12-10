package ru.bezopasnyvybor.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import ru.bezopasnyvybor.data.Product
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.bezopasnyvybor.domain.SafetyStatus

val Teal = Color(0xFF0B6B5F)
val TealDark = Color(0xFF084F46)
val Mint = Color(0xFFCFF3E8)
val ScreenBg = Color(0xFFF3F7F5)
val Ink = Color(0xFF17211F)
val Muted = Color(0xFF5B6B67)

val RedBg = Color(0xFFFFDAD6)
val RedFg = Color(0xFFB3261E)
val YellowBg = Color(0xFFFFEFC2)
val YellowFg = Color(0xFF8A5100)
val GreenBg = Color(0xFFD7F5E1)
val GreenFg = Color(0xFF0B6E3C)

fun SafetyStatus.bg(): Color = when (this) {
    SafetyStatus.RED -> RedBg; SafetyStatus.YELLOW -> YellowBg; SafetyStatus.GREEN -> GreenBg
}
fun SafetyStatus.fg(): Color = when (this) {
    SafetyStatus.RED -> RedFg; SafetyStatus.YELLOW -> YellowFg; SafetyStatus.GREEN -> GreenFg
}
fun SafetyStatus.icon(): ImageVector = when (this) {
    SafetyStatus.RED -> Icons.Filled.Error
    SafetyStatus.YELLOW -> Icons.Filled.Warning
    SafetyStatus.GREEN -> Icons.Filled.CheckCircle
}
/** Цвет всегда дублируется текстом (требование доступности). */
fun SafetyStatus.shortLabel(): String = when (this) {
    SafetyStatus.RED -> "Опасно"; SafetyStatus.YELLOW -> "Внимание"; SafetyStatus.GREEN -> "Безопасно"
}
fun SafetyStatus.headline(): String = when (this) {
    SafetyStatus.RED -> "КРАСНЫЙ: Содержит аллергены!"
    SafetyStatus.YELLOW -> "ЖЁЛТЫЙ: Требует внимания"
    SafetyStatus.GREEN -> "ЗЕЛЁНЫЙ: Продукт безопасен!"
}

@Composable
fun SafeChoiceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Teal, onPrimary = Color.White,
            primaryContainer = Mint, onPrimaryContainer = TealDark,
            secondaryContainer = Mint, onSecondaryContainer = TealDark,
            background = ScreenBg, surface = Color.White,
            surfaceVariant = Color(0xFFE6EEEB), onSurface = Ink, onSurfaceVariant = Muted,
            outline = Color(0xFFB8C7C2), outlineVariant = Color(0xFFD7E2DE),
            error = RedFg
        ),
        content = content
    )
}

@Composable
fun StatusPill(status: SafetyStatus, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(status.bg())
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(status.icon(), null, tint = status.fg(), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, color = status.fg(), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Фото товара берётся из res/drawable-nodpi/p_<штрихкод>.jpg (или .png / .webp).
 * Если файла нет - показывается эмодзи категории.
 */
@Composable
fun ProductThumb(product: Product, size: Dp = 56.dp) {
    val ctx = LocalContext.current
    val resId = remember(product.barcodeEan) {
        ctx.resources.getIdentifier("p_${product.barcodeEan}", "drawable", ctx.packageName)
    }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(16.dp)).background(Mint),
        contentAlignment = Alignment.Center
    ) {
        if (resId != 0) {
            Image(
                painter = painterResource(resId), contentDescription = product.name,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
            )
        } else {
            Text(product.emoji, fontSize = (size.value * 0.5f).sp)
        }
    }
}
