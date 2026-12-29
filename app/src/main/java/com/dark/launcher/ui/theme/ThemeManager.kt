package com.dark.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Textos de la interfaz que cambian con cada estilo. */
@Immutable
data class StyleNames(
    val apps: String,
    val panel: String,
    val notes: String,
    val ram: String,
    val battery: String,
    val recents: String,
    val search: String,
)

enum class LauncherStyle(val title: String, val isLight: Boolean, val names: StyleNames) {
    CLASSIC(
        title = "Clásico",
        isLight = false,
        names = StyleNames("Aplicaciones", "Utilidades", "Notas rápidas", "Memoria RAM", "Batería", "Recientes", "Buscar apps"),
    ),
    MUSHOKU(
        title = "Anime · Grimorio",
        isLight = true,
        names = StyleNames("Grimorio de Artes", "Gremio de Aventureros", "Diario de Misiones", "Reserva de Maná", "Vigor", "Hechizos recientes", "Invocar app"),
    );

    companion object {
        fun from(name: String?): LauncherStyle = entries.firstOrNull { it.name == name } ?: CLASSIC
    }
}

@Immutable
data class VisualConfig(
    val style: LauncherStyle,
    val liquidGlass: Boolean,
    val realBlur: Boolean,
    val panelShape: Shape,
)

val LocalVisuals = staticCompositionLocalOf<VisualConfig> { error("Falta DarksTheme") }

private val ClassicColors = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF0B1B33),
    secondary = Color(0xFFB7C4D6),
    background = Color(0xFF101216),
    onBackground = Color(0xFFF1F3F5),
    surface = Color(0xFF1C1F25),
    onSurface = Color(0xFFF1F3F5),
    surfaceVariant = Color(0xFF2A2E36),
    onSurfaceVariant = Color(0xFFC5CAD3),
    outline = Color(0xFF6B7280),
)

private val MushokuColors = lightColorScheme(
    primary = Color(0xFF1F4E9C),        // azul mágico
    onPrimary = Color(0xFFFFF8E7),
    secondary = Color(0xFF8C6422),      // bronce
    background = Color(0xFFF0E2C0),     // pergamino
    onBackground = Color(0xFF33240F),
    surface = Color(0xFFFAF0D7),
    onSurface = Color(0xFF33240F),
    surfaceVariant = Color(0xFFE6D3A8),
    onSurfaceVariant = Color(0xFF55401F),
    outline = Color(0xFFB08A3E),        // dorado
)

private fun typographyFor(style: LauncherStyle): Typography {
    val base = Typography()
    if (style != LauncherStyle.MUSHOKU) return base
    return base.copy(
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Serif),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.Serif),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.Serif),
    )
}

@Composable
fun DarksTheme(
    style: LauncherStyle,
    liquidGlass: Boolean,
    allowBlur: Boolean,
    content: @Composable () -> Unit,
) {
    val visuals = VisualConfig(
        style = style,
        liquidGlass = liquidGlass,
        // RenderEffect existe desde Android 12; en ahorro de energía no se desenfoca.
        realBlur = liquidGlass && allowBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        panelShape = if (style == LauncherStyle.MUSHOKU) CutCornerShape(16.dp) else RoundedCornerShape(24.dp),
    )
    CompositionLocalProvider(LocalVisuals provides visuals) {
        MaterialTheme(
            colorScheme = if (style == LauncherStyle.MUSHOKU) MushokuColors else ClassicColors,
            typography = typographyFor(style),
            content = content,
        )
    }
}

/**
 * Fondo vectorial. Para usar tu propia imagen, cambia el contenido de esta función
 * (por ejemplo con drawImage); el efecto cristal la desenfocará automáticamente.
 */
fun DrawScope.drawWallpaper(style: LauncherStyle, full: Size) {
    when (style) {
        LauncherStyle.CLASSIC -> {
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0xFF0E1116), Color(0xFF1B2433), Color(0xFF12151C)),
                    start = Offset.Zero,
                    end = Offset(full.width, full.height),
                ),
                size = full,
            )
            drawCircle(Color(0x553D6FB6), full.minDimension * 0.45f, Offset(full.width * 0.9f, full.height * 0.15f))
            drawCircle(Color(0x44566B8F), full.minDimension * 0.35f, Offset(full.width * 0.05f, full.height * 0.8f))
        }
        LauncherStyle.MUSHOKU -> {
            drawRect(
                Brush.verticalGradient(
                    listOf(Color(0xFFF6EBCB), Color(0xFFE9D5A5), Color(0xFFCFAF72)),
                    endY = full.height,
                ),
                size = full,
            )
            drawCircle(Color(0x554B82D6), full.minDimension * 0.4f, Offset(full.width * 0.85f, full.height * 0.2f))
            drawMagicCircle(Offset(full.width / 2f, full.height * 0.45f), min(full.width, full.height) * 0.42f)
        }
    }
}

/** Círculo mágico original: anillos y una estrella de siete puntas. */
private fun DrawScope.drawMagicCircle(center: Offset, radius: Float) {
    val gold = Color(0x66956D24)
    val blue = Color(0x552A5CA8)
    val line = Stroke(width = 2.dp.toPx())
    drawCircle(gold, radius, center, style = line)
    drawCircle(blue, radius * 0.9f, center, style = line)
    drawCircle(gold, radius * 0.38f, center, style = line)
    val star = Path()
    for (i in 0..7) {
        val angle = Math.toRadians(i * 3 * 360.0 / 7 - 90)
        val x = center.x + radius * 0.9f * cos(angle).toFloat()
        val y = center.y + radius * 0.9f * sin(angle).toFloat()
        if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
    }
    drawPath(star, blue, style = line)
}
