package com.dark.launcher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dark.launcher.audio.SoundHelper

data class SocialAccountItem(
    val label: String,
    val handleOrTag: String,
    val url: String,
    val preferredPackages: List<String> = emptyList(),
)

val DARK_SOCIAL_ACCOUNTS = listOf(
    SocialAccountItem("WhatsApp", "Mensajería", "https://whatsapp.com", listOf("com.whatsapp", "com.whatsapp.w4b")),
    SocialAccountItem("TikTok", "@otro_mas98", "https://www.tiktok.com/@otro_mas98", listOf("com.zhiliaoapp.musically")),
    SocialAccountItem("Facebook", "Perfil Dark", "https://www.facebook.com", listOf("com.facebook.katana", "com.facebook.lite")),
    SocialAccountItem("Instagram", "Perfil Dark", "https://www.instagram.com", listOf("com.instagram.android")),
    SocialAccountItem("Discord", "DarkComunity", "https://discord.com", listOf("com.discord")),
    SocialAccountItem("YouTube", "@Dark-v4s5q", "https://youtube.com/@Dark-v4s5q", listOf("com.google.android.youtube")),
    SocialAccountItem("BandLab", "@otromas98", "https://www.bandlab.com/otromas98", listOf("com.bandlab.bandlab")),
)

fun openSocialAccount(context: Context, item: SocialAccountItem) {
    SoundHelper.playTap()
    val pm = context.packageManager
    for (pkg in item.preferredPackages) {
        val launchIntent = pm.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            return
        }
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountsFirstSection(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Cuentas y Redes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DARK_SOCIAL_ACCOUNTS.forEach { account ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { openSocialAccount(context, account) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(
                                text = account.label,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = account.handleOrTag,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
