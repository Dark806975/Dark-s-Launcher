package com.dark.launcher

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dark.launcher.data.AppInfo
import com.dark.launcher.ui.LauncherActions
import com.dark.launcher.ui.LauncherScreen
import com.dark.launcher.ui.SettingsDialog
import com.dark.launcher.ui.theme.DarksTheme
import com.dark.launcher.ui.theme.LauncherStyle

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    private val homeRoleRequest =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.dark.launcher.audio.SoundHelper.init(this)
        enableEdgeToEdge()

        val actions = LauncherActions(
            open = ::openApp,
            info = ::openAppInfo,
            openAdjacent = ::openAdjacent,
            togglePinned = viewModel::togglePinned,
        )

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            val apps by viewModel.apps.collectAsStateWithLifecycle()
            val current = prefs ?: return@setContent // evita parpadeo con el tema equivocado
            val style = LauncherStyle.from(current.style)

            SideEffect {
                val bars = WindowCompat.getInsetsController(window, window.decorView)
                bars.isAppearanceLightStatusBars = style.isLight
                bars.isAppearanceLightNavigationBars = style.isLight
            }

            DarksTheme(
                style = style,
                liquidGlass = current.liquidGlass,
                allowBlur = !viewModel.powerSave,
            ) {
                LauncherScreen(viewModel, apps, current, actions)

                if (viewModel.settingsOpen) {
                    SettingsDialog(
                        liquidGlass = current.liquidGlass,
                        style = style,
                        onLiquidGlass = viewModel::setLiquidGlass,
                        onStyle = viewModel::setStyle,
                        onSetDefault = ::requestDefaultLauncher,
                        onDismiss = { viewModel.settingsOpen = false },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) viewModel.resetUi()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) viewModel.powerSave = getSystemService(PowerManager::class.java).isPowerSaveMode
    }

    override fun onStop() {
        viewModel.flushNotes()
        super.onStop()
    }

    private fun launchIntent(app: AppInfo) = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(app.component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

    private fun openApp(app: AppInfo) {
        if (safeStart(launchIntent(app))) {
            viewModel.addRecent(app)
            viewModel.query = ""
        }
    }

    /**
     * Android no permite a una app normal forzar la pantalla dividida.
     * LAUNCH_ADJACENT la usa si el sistema ya está (o admite entrar) en multiventana;
     * si no, la app se abre normal y el usuario sigue la guía.
     */
    private fun openAdjacent(app: AppInfo) {
        val intent = launchIntent(app).addFlags(
            Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        if (safeStart(intent)) viewModel.addRecent(app)
    }

    private fun openAppInfo(app: AppInfo) {
        safeStart(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", app.packageName, null),
            )
        )
    }

    private fun requestDefaultLauncher() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roles = getSystemService(RoleManager::class.java)
            if (roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                homeRoleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        safeStart(Intent(Settings.ACTION_HOME_SETTINGS))
    }

    private fun safeStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        showOpenError()
    } catch (e: SecurityException) {
        showOpenError()
    }

    private fun showOpenError(): Boolean {
        Toast.makeText(this, "No se pudo abrir", Toast.LENGTH_SHORT).show()
        return false
    }

    override fun onDestroy() {
        com.dark.launcher.audio.SoundHelper.release()
        super.onDestroy()
    }
}
