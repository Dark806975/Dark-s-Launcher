package com.dark.launcher.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dark.launcher.R

data class NewsItem(
    val tag: String,
    val title: String,
    val status: String = "PRÓXIMAMENTE",
    val description: String,
    val accentColor: Color
)

data class SocialLinkItem(
    val label: String,
    val url: String
)

@Composable
fun NewsFeedPanel(
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val socialLinks = listOf(
        SocialLinkItem("TikTok (@otro_mas98)", "https://www.tiktok.com/@otro_mas98?_r=1&_t=ZS-9CciGONGQFQ"),
        SocialLinkItem("YouTube (@Dark-v4s5q)", "https://youtube.com/@dark-v4s5q?si=HSsnRWEHiWCn7MVx"),
        SocialLinkItem("Facebook", "https://www.facebook.com/share/19eSYoqX9V/"),
        SocialLinkItem("Instagram (@otro.mas98)", "https://www.instagram.com/otro.mas98?evlk=MjNvajk2NnpoNDJ6"),
        SocialLinkItem("Discord", "https://discord.gg/BESzZdxP"),
        SocialLinkItem("WhatsApp Comunidad", "https://chat.whatsapp.com/GBHKjsm50nC3628Ae67LG2"),
        SocialLinkItem("WhatsApp Canal", "https://whatsapp.com/channel/0029VbD6tTTGk1FmxlZJEM3H")
    )

    val newsList = listOf(
        NewsItem(
            tag = "COMUNIDAD • OFICIAL",
            title = "Dark se casó con TB",
            status = "NOVEDAD",
            description = "Gran noticia en el universo de Dark y Darks Launcher: Dark se casó con TB. ¡Gracias a toda la comunidad por acompañar cada etapa, cada proyecto y este nuevo capítulo!",
            accentColor = Color(0xFFC084FC)
        ),
        NewsItem(
            tag = "ECOSISTEMA DARK",
            title = "Complementos Dark",
            status = "PRÓXIMAMENTE",
            description = "Muy pronto se subirán oficialmente los complementos Dark diseñados para ampliar Darks Launcher con herramientas propias, rendimiento optimizado y estética cristal oscuro.",
            accentColor = Color(0xFF7B61FF)
        ),
        NewsItem(
            tag = "MÚSICA",
            title = "DarkMusic",
            status = "PRÓXIMAMENTE",
            description = "Reproductor de música integrado al ecosistema Dark, pensado para escuchar tus pistas locales y proyectos musicales con una interfaz limpia, rápida y acorde al estilo del launcher.",
            accentColor = Color(0xFF2EE59D)
        ),
        NewsItem(
            tag = "VIDEO • OPEN SOURCE",
            title = "DarkTube",
            status = "PRÓXIMAMENTE",
            description = "Reproductor de videos open source que se vincula con YouTube para disfrutar contenido con una experiencia ligera, directa y sin distracciones innecesarias.",
            accentColor = Color(0xFFFF6B6B)
        ),
        NewsItem(
            tag = "GAMING • RENDIMIENTO",
            title = "DarkSpace",
            status = "PRÓXIMAMENTE",
            description = "Game Space estilo RedMagic enfocado en gaming móvil: incluye herramientas como contador de FPS, opción para priorizar el rendimiento del sistema y ajustes pensados para jugar más fluido.",
            accentColor = Color(0xFF38BDF8)
        ),
        NewsItem(
            tag = "TELEVISIÓN MÓVIL",
            title = "DarkTV",
            status = "PRÓXIMAMENTE",
            description = "Aplicación para ver televisión desde el celular (en la línea de propuestas como XuperTV), reuniendo canales y transmisión móvil en un acceso rápido desde el entorno Dark.",
            accentColor = Color(0xFFFBBF24)
        ),
        NewsItem(
            tag = "ANIME",
            title = "OtakuDark +",
            status = "PRÓXIMAMENTE",
            description = "Plataforma/app no oficial dedicada a ver anime (al estilo de propuestas como Otaku Plus), pensada para explorar series, catálogos y reproducción con identidad visual propia.",
            accentColor = Color(0xFFA855F7)
        ),
        NewsItem(
            tag = "SUITE MULTICLIENTE",
            title = "Dark Client (DarkClient MC & DarkTok)",
            status = "PRÓXIMAMENTE",
            description = "Cliente modular que reúne distintas funciones y apps independientes en un mismo ecosistema: DarkClient MC enfocado en Minecraft Bedrock y DarkClientTok (DarkTok), un cliente de TikTok con la personalización de Dark Studio.",
            accentColor = Color(0xFF22D3EE)
        ),
        NewsItem(
            tag = "MENSAJERÍA UNIFICADA",
            title = "DarkMesenger",
            status = "PRÓXIMAMENTE",
            description = "Aplicación de mensajería diseñada para conectar Discord, WhatsApp y Messenger y centralizar tus chats y notificaciones en una sola app.",
            accentColor = Color(0xFF4ADE80)
        )
    )

    LazyColumn(
        modifier = modifier.padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 24.dp, alpha = 0.28f, borderAlpha = 0.28f)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_dark_logo),
                    contentDescription = "Dark News",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Noticias & Redes Dark",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Desliza o toca Cerrar para volver • Todo lo nuevo llega próximamente",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .liquidGlass(cornerRadius = 12.dp, alpha = 0.25f, borderAlpha = 0.25f)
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

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 22.dp, alpha = 0.22f, borderAlpha = 0.24f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Redes Oficiales, Comunidad y Canal",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    socialLinks.forEach { link ->
                        Box(
                            modifier = Modifier
                                .liquidGlass(cornerRadius = 14.dp, alpha = 0.24f, borderAlpha = 0.28f)
                                .clickable {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = link.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        items(newsList) { item ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 22.dp, alpha = 0.24f, borderAlpha = 0.24f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.tag,
                        color = item.accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.status,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.description,
                    color = Color.White.copy(alpha = 0.84f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
