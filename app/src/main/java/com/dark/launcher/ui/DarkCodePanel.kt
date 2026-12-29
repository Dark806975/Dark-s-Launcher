package com.dark.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dark.launcher.R

@Composable
fun DarkCodePanel(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    command: String,
    onCommandChange: (String) -> Unit,
    statusText: String,
    onSendCommand: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = 26.dp, alpha = 0.28f, borderAlpha = 0.28f)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_dark_logo),
                contentDescription = "DarkCode IA",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column {
                Text(
                    text = "DarkCode IA",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = statusText,
                    color = Color(0xFF2EE59D),
                    fontSize = 11.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cornerRadius = 14.dp, alpha = 0.16f, borderAlpha = 0.18f)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (apiKey.isEmpty()) {
                Text(
                    text = "Pega tu API Key (Claude, OpenAI, etc.)...",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 13.sp
                )
            }
            BasicTextField(
                value = apiKey,
                onValueChange = onApiKeyChange,
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                cursorBrush = SolidColor(Color(0xFF2EE59D)),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .liquidGlass(cornerRadius = 14.dp, alpha = 0.16f, borderAlpha = 0.18f)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                if (command.isEmpty()) {
                    Text(
                        text = "Orden: ej. \"Crea un add-on de Bedrock\"",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = command,
                    onValueChange = onCommandChange,
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = SolidColor(Color(0xFF7B61FF)),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(
                modifier = Modifier
                    .liquidGlass(cornerRadius = 14.dp, alpha = 0.36f, borderAlpha = 0.35f)
                    .clickable { onSendCommand() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Enviar",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun TutorialOverlay(
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val steps = listOf(
        "Bienvenido a Darks Launcher" to "Tu pantalla de inicio con estilo cristal oscuro, cajón de apps y dos fondos predeterminados: Anime y Casual.",
        "DarkCode IA (BYOK)" to "Conecta cualquier API Key (como Claude) para enviar órdenes en lenguaje natural directamente desde tu launcher.",
        "Aviso de responsabilidad" to "Todas las acciones, archivos y permisos que ejecute la IA sobre tu teléfono se realizan bajo tu propio riesgo y responsabilidad.",
        "¡Todo listo!" to "Toca en 'Comenzar' para entrar a tu nuevo launcher."
    )
    val (title, body) = steps[step]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cornerRadius = 28.dp, alpha = 0.45f, borderAlpha = 0.35f)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_dark_logo),
                contentDescription = "Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = body,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp
            )
            Text(
                text = "Paso ${step + 1} de ${steps.size}",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 16.dp, alpha = 0.35f, borderAlpha = 0.40f)
                    .clickable {
                        if (step < steps.lastIndex) step++ else onFinish()
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (step < steps.lastIndex) "Siguiente" else "Comenzar",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
