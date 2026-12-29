

@Composable
private fun if (!viewModel.potatoMode) IPadMultitaskStrip(apps: List<com.dark.launcher.data.AppInfo>, onOpenApp: (com.dark.launcher.data.AppInfo) -> Unit, onOpenDarkCode: () -> Unit) {
    Column(Modifier.fillMaxWidth().liquidGlass(cornerRadius = 20.dp, alpha = 0.25f, borderAlpha = 0.28f, potato = viewModel.potatoMode).padding(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.ViewAgenda, contentDescription = null, tint = Color(0xFF8AB4F8))
                Text("Multitarea iPadOS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF7B61FF).copy(alpha = 0.42f)).clickable { onOpenDarkCode() }.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White)
                Text("Panel", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            apps.forEach { app ->
                Row(modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.26f)).clickable { onOpenApp(app) }.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppIcon(app = app, size = 26.dp)
                    Text(app.label, color = Color.White, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}
