package com.dark.launcher.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dark.launcher.R
import com.dark.launcher.ai.DarkCodeAction
import com.dark.launcher.ai.DarkCodeClient
import com.dark.launcher.ai.DeviceActionExecutor
import com.dark.launcher.update.ReleaseInfo
import com.dark.launcher.update.ReleaseUpdater
import kotlinx.coroutines.launch

@Composable
fun DarkCodePanel(
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var apiKey by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf("claude-sonnet-4-20250514") }
    var command by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("BYOK listo • Pega tu API Key de Claude") }
    var responseText by remember {
        mutableStateOf("Prueba pedir: \"Crea un add-on para Minecraft Bedrock llamado Espada Dark\" o \"Crea un archivo notas/test.txt\".")
    }
    var pendingAction by remember { mutableStateOf<DarkCodeAction?>(null) }
    var latestRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var isUpdating by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .liquidGlass(cornerRadius = 26.dp, alpha = 0.30f, borderAlpha = 0.28f)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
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
                        .size(36.dp)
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
                        text = if (isLoading) "Consultando API..." else statusText,
                        color = if (isLoading) Color(0xFFFBBF24) else Color(0xFF2EE59D),
                        fontSize = 11.sp
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .liquidGlass(cornerRadius = 12.dp, alpha = 0.24f, borderAlpha = 0.26f)
                        .clickable {
                            statusText = "Buscando en GitHub Releases..."
                            scope.launch {
                                val check = ReleaseUpdater.checkLatestRelease(context)
                                check.fold(
                                    onSuccess = { info ->
                                        latestRelease = info
                                        statusText = if (info.isNewer) {
                                            "Nueva versión ${info.tagName} disponible"
                                        } else {
                                            "Al día (${info.tagName})"
                                        }
                                        responseText = "Versión actual: ${ReleaseUpdater.currentVersionName(context)} • Último Release: ${info.tagName}\n${info.releaseNotes}"
                                    },
                                    onFailure = { err ->
                                        statusText = "Sin actualización o sin Release"
                                        responseText = err.message ?: "No se pudo consultar Releases."
                                    }
                                )
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Updates",
                        color = Color(0xFF7B61FF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .liquidGlass(cornerRadius = 12.dp, alpha = 0.22f, borderAlpha = 0.24f)
                        .clickable { onClose() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Cerrar",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        latestRelease?.let { rel ->
            if (rel.isNewer) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = 14.dp, alpha = 0.36f, borderAlpha = 0.40f)
                        .clickable(enabled = !isUpdating) {
                            isUpdating = true
                            statusText = "Descargando ${rel.tagName}..."
                            scope.launch {
                                val dl = ReleaseUpdater.downloadAndInstallApk(context, rel.apkDownloadUrl)
                                isUpdating = false
                                dl.fold(
                                    onSuccess = { msg ->
                                        statusText = "Instalador listo"
                                        responseText = msg
                                    },
                                    onFailure = { err ->
                                        statusText = "Error al descargar"
                                        responseText = err.message ?: "No se pudo descargar el APK."
                                    }
                                )
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isUpdating) "Descargando APK..." else "Instalar actualización ${rel.tagName}",
                        color = Color(0xFF2EE59D),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cornerRadius = 14.dp, alpha = 0.16f, borderAlpha = 0.18f)
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            if (apiKey.isEmpty()) {
                Text(
                    text = "API Key (ej. sk-ant-...) — BYOK",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 12.sp
                )
            }
            BasicTextField(
                value = apiKey,
                onValueChange = {
                    apiKey = it
                    statusText = if (it.isBlank()) {
                        "BYOK listo • Pega tu API Key de Claude"
                    } else {
                        "API Key lista • Modelo: $modelName"
                    }
                },
                textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                cursorBrush = SolidColor(Color(0xFF2EE59D)),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cornerRadius = 14.dp, alpha = 0.14f, borderAlpha = 0.16f)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = modelName,
                onValueChange = { modelName = it },
                textStyle = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp),
                cursorBrush = SolidColor(Color(0xFF7B61FF)),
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
                        text = "Escribe una orden para el celular...",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = command,
                    onValueChange = { command = it },
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = SolidColor(Color(0xFF7B61FF)),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Box(
                modifier = Modifier
                    .liquidGlass(cornerRadius = 14.dp, alpha = 0.36f, borderAlpha = 0.35f)
                    .clickable(enabled = !isLoading) {
                        val userPrompt = command.trim()
                        command = ""
                        isLoading = true
                        pendingAction = null
                        scope.launch {
                            val res = DarkCodeClient.askClaude(
                                apiKey = apiKey,
                                prompt = userPrompt,
                                model = modelName
                            )
                            isLoading = false
                            res.fold(
                                onSuccess = { out ->
                                    statusText = if (out.action != null) "Acción lista para ejecutar" else "Respuesta recibida"
                                    responseText = out.replyText
                                    pendingAction = out.action
                                },
                                onFailure = { err ->
                                    statusText = "Error al consultar"
                                    responseText = err.message ?: "No se pudo completar la petición."
                                }
                            )
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isLoading) "..." else "Enviar",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        pendingAction?.let { act ->
            val label = when (act) {
                is DarkCodeAction.CreateBedrockAddon -> "Ejecutar: Crear Add-on Bedrock (${act.packName})"
                is DarkCodeAction.WriteFile -> "Ejecutar: Guardar archivo (${act.relativePath})"
                is DarkCodeAction.OpenApp -> "Ejecutar: Abrir app (${act.packageName})"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 14.dp, alpha = 0.32f, borderAlpha = 0.35f)
                    .clickable {
                        val exec = DeviceActionExecutor.execute(context, act)
                        exec.fold(
                            onSuccess = { msg ->
                                statusText = "Acción ejecutada"
                                responseText = msg
                                pendingAction = null
                            },
                            onFailure = { err ->
                                statusText = "Error en acción"
                                responseText = err.message ?: "No se pudo ejecutar la acción."
                            }
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = Color(0xFF2EE59D),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(cornerRadius = 14.dp, alpha = 0.14f, borderAlpha = 0.16f)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Aviso: Toda acción, archivo, apertura de apps o instalación se realiza bajo tu propio riesgo y responsabilidad.",
                color = Color(0xFFFBBF24),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = responseText,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
fun TutorialOverlay(
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val steps = listOf(
        "Bienvenido a Darks Launcher" to "Pantalla principal con estilo cristal oscuro, cajón de apps, utilidades (desliza a la izquierda) y noticias/redes (desliza a la derecha).",
        "Fondos Anime y Casual" to "Alterna entre los fondos predeterminados Anime y Casual desde la barra superior del launcher.",
        "DarkCode IA + Releases" to "Conecta tu API Key de Claude (BYOK) para crear add-ons de Bedrock, escribir archivos o abrir apps, y revisa nuevas versiones desde GitHub Releases. Todo bajo tu propio riesgo y responsabilidad.",
        "¡Todo listo!" to "Toca 'Comenzar' para entrar a Darks Launcher."
    )
    val (title, body) = steps[step]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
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
                contentDescription = "Logo Darks Launcher",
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
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 14.sp,
                lineHeight = 20.sp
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
