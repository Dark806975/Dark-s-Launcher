package com.dark.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.dark.launcher.ui.theme.LocalVisuals
import com.dark.launcher.ui.theme.drawWallpaper

val LocalRootSize = staticCompositionLocalOf { Size.Zero }

/**
 * ON + Android 12+: copia desenfocada del fondo, alineada detrás de la superficie.
 * ON sin blur: translúcida con borde fino.  OFF: sólida de alto contraste.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val visuals = LocalVisuals.current
    val colors = MaterialTheme.colorScheme
    val shape = visuals.panelShape
    val rootSize = LocalRootSize.current
    var origin by remember { mutableStateOf(Offset.Zero) }

    val tint = when {
        !visuals.liquidGlass -> colors.surface
        visuals.realBlur -> colors.surface.copy(alpha = 0.55f)
        else -> colors.surface.copy(alpha = 0.78f)
    }
    val edge = when {
        !visuals.liquidGlass -> colors.outline
        visuals.style.isLight -> colors.outline.copy(alpha = 0.6f)
        else -> Color.White.copy(alpha = 0.22f)
    }

    Box(
        modifier
            .onGloballyPositioned { origin = it.positionInRoot() }
            .clip(shape)
    ) {
        if (visuals.realBlur) {
            Canvas(Modifier.matchParentSize().blur(24.dp)) {
                translate(-origin.x, -origin.y) { drawWallpaper(visuals.style, rootSize) }
            }
        }
        Box(Modifier.matchParentSize().background(tint).border(1.dp, edge, shape))
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            content()
        }
    }
}

fun Modifier.liquidGlass(
cornerRadius: androidx.compose.ui.unit.Dp = 20.dp,
alpha: Float = 0.20f,
borderAlpha: Float = 0.25f,
): Modifier {
val shape = androidx.compose.foundation.shape.RoundedCornerShape(cornerRadius)
return this
    .clip(shape)
    .background(Color.White.copy(alpha = alpha.coerceIn(0.04f, 0.85f)))
    .border(1.dp, Color.White.copy(alpha = borderAlpha.coerceIn(0.05f, 0.90f)), shape)
}
