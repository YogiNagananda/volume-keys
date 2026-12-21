package app.volumekeys

import android.Manifest
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import androidx.core.content.edit
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val audio by lazy { Audio(this) }
    private val prefs by lazy { Prefs(this) }
    private var snapshot by mutableStateOf<Snapshot?>(null)
    private var screen by mutableIntStateOf(0)
    private var explain by mutableStateOf(false)
    private var issue by mutableStateOf<String?>(null)
    private var canNotify by mutableStateOf(true)
    private var audioIssue by mutableStateOf(false)
    private var awaiting = false
    private var revision by mutableIntStateOf(0)
    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refreshNotifications()
        startKeys()
    }
    private val askOverlay = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (!awaiting) return@registerForActivityResult
        awaiting = false
        if (Settings.canDrawOverlays(this)) enable()
        else issue = "Floating buttons are off. The mixer works here. Tap Enable to try again."
    }
    private fun refreshNotifications() {
        val nm = getSystemService(NotificationManager::class.java)
        canNotify = nm.areNotificationsEnabled() &&
            nm.getNotificationChannel(KeysService.CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }
    private fun enable() {
        issue = null
        audioIssue = false
        KeysService.failure.value = null
        if (!Settings.canDrawOverlays(this)) { explain = true; return }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED && !prefs.raw.getBoolean("asked", false)) {
            prefs.raw.edit { putBoolean("asked", true) }
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else startKeys()
    }
    private fun startKeys() {
        if (!Settings.canDrawOverlays(this)) {
            issue = "Allow Display over other apps to use floating buttons."
            return
        }
        runCatching { startForegroundService(Intent(this, KeysService::class.java)) }.onFailure {
            issue = "Android blocked floating buttons. Reopen Volume Keys and try again."
        }
    }
    private fun launchSettings(intent: Intent) {
        runCatching { startActivity(intent) }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }.onFailure {
                issue = "Open Android settings manually on this device."
            }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        awaiting = savedInstanceState?.getBoolean("waiting") == true
        screen = savedInstanceState?.getInt("screen") ?: 0
        snapshot = audio.read()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                // Public Android APIs lack a reliable all-stream volume broadcast.
                // Only refresh while the mixer is on screen and interactive.
                while (true) {
                    if (screen == 0) snapshot = audio.read()
                    delay(1100)
                }
            }
        }
        setContent {
            val version = revision
            val running by KeysService.running
            val failure by KeysService.failure
            VolumeTheme(prefs.mode, version) {
                Mixer(prefs, snapshot!!, running, canNotify, screen, issue ?: failure, audioIssue && issue != null,
                    navigate = { if (it < 0) finish() else screen = it },
                    change = { block ->
                        KeysService.failure.value = null
                        issue = audio.block()
                        audioIssue = issue != null
                        snapshot = audio.read()
                    },
                    update = { revision++ },
                    toggle = {
                        if (running) { KeysService.stop(this); issue = null } else enable()
                    },
                    dismiss = { issue = null; KeysService.failure.value = null },
                    sound = { launchSettings(Intent(Settings.ACTION_SOUND_SETTINGS)) },
                    notify = { launchSettings(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)) })
                if (explain) ExplainAccess({ explain = false }) {
                    explain = false
                    awaiting = true
                    val request = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:$packageName".toUri())
                    runCatching { askOverlay.launch(request) }.onFailure {
                        runCatching { askOverlay.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) }
                            .onFailure { awaiting = false; issue = "Find Display over other apps in Android settings." }
                    }
                }
            }
        }
    }
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("waiting", awaiting)
        outState.putInt("screen", screen)
        super.onSaveInstanceState(outState)
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        screen = 0
        snapshot = audio.read()
    }
    override fun onResume() {
        super.onResume()
        KeysService.mixerVisible(true)
        refreshNotifications()
        revision++
        snapshot = audio.read()
        if (KeysService.running.value && !Settings.canDrawOverlays(this)) KeysService.stop(this)
    }
    override fun onPause() {
        KeysService.mixerVisible(false)
        super.onPause()
    }
}
