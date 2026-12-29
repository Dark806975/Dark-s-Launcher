package com.dark.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dark.launcher.LauncherViewModel

@Composable
fun UtilityPanel(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier,
    topSlot: (@Composable () -> Unit)? = null
) {
    val ramUsedGb = 2.3f
    val ramTotalGb = 3.7f
    val batteryPercent = 27
    val isCharging = false
    var notes by remember { mutableStateOf("") }

    val ramProgress = if (ramTotalGb > 0f) (ramUsedGb / ramTotalGb).coerceIn(0f, 1f) else 0f
    val batteryProgress = (batteryPercent / 100f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .liquidGlass(cornerRadius = 28.dp, alpha = 0.28f, borderAlpha = 0.28f)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Utilidades",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (topSlot != null) {
            topSlot()
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricGlassCard(
                title = "RAM",
                value = "${(ramProgress * 100).toInt()}%",
                subtitle = String.format("%.1f / %.1f GB", ramUsedGb, ramTotalGb),
                progress = ramProgress,
                accentColor = Color(0xFF7B61FF),
                modifier = Modifier.weight(1f)
            )
            MetricGlassCard(
                title = "Batería",
                value = "$batteryPercent%",
                subtitle = if (isCharging) "Cargando" else "En uso",
                progress = batteryProgress,
                accentColor = if (batteryPercent <= 20) Color(0xFFFF5252) else Color(0xFF2EE59D),
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cornerRadius = 18.dp, alpha = 0.16f, borderAlpha = 0.20f)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Notas rápidas",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp, max = 120.dp)
            ) {
                if (notes.isEmpty()) {
                    Text(
                        text = "Escribe algo...",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 14.sp
                    )
                }
                BasicTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(Color(0xFF7B61FF)),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MetricGlassCard(
    title: String,
    value: String,
    subtitle: String,
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .liquidGlass(cornerRadius = 22.dp, alpha = 0.18f, borderAlpha = 0.22f)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = value,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp
            )
        }
    }
}
