package app.volumekeys

import android.annotation.SuppressLint
import android.app.*
import androidx.core.graphics.toColorInt
import android.content.*
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.os.*
import android.provider.Settings
import android.service.quicksettings.TileService
import android.view.*
import android.view.WindowManager.LayoutParams
import android.widget.*
import java.lang.ref.WeakReference
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import androidx.compose.runtime.mutableStateOf
import kotlin.math.*

fun Context.mixerIntent() = Intent(this, MainActivity::class.java)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
fun Context.mixerPending(): PendingIntent = PendingIntent.getActivity(this, 1, mixerIntent(),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

class MixerTile : TileService() {
    override fun onClick() {
        fun launch() {
            val target = PendingIntentActivityWrapper(this, 1, mixerIntent(), PendingIntent.FLAG_UPDATE_CURRENT, false)
            TileServiceCompat.startActivityAndCollapse(this, target)
        }
        if (isLocked) unlockAndRun { launch() } else launch()
    }
}

class KeysService : Service() {
    companion object {
        const val CHANNEL = "floating"
        private const val STOP = "app.volumekeys.STOP"
        private var current = WeakReference<KeysService>(null)
        private var visible = false
        val running = mutableStateOf(false)
        val failure = mutableStateOf<String?>(null)
        fun mixerVisible(show: Boolean) {
            visible = show
            current.get()?.sync()
        }
        fun stop(context: Context) {
            current.get()?.quit() ?: context.stopService(Intent(context, KeysService::class.java))
        }
    }

    private val prefs by lazy { Prefs(this) }
    private val audio by lazy { Audio(this) }
    private val wm by lazy { getSystemService(WindowManager::class.java) }
    private val guard by lazy { getSystemService(KeyguardManager::class.java) }
    private val ops by lazy { getSystemService(AppOpsManager::class.java) }
    private val main = Handler(Looper.getMainLooper())
    private var panel: LinearLayout? = null
    private val repeats = mutableListOf<Hold>()
    private var lastPress = 0L
    private var quitting = false
    private var asleep = false
    private var watching = false
    private var toast: Toast? = null
    private val watcher = AppOpsManager.OnOpChangedListener { _, pkg ->
        if (pkg == packageName) main.post { sync() }
    }
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            asleep = intent.action == Intent.ACTION_SCREEN_OFF
            sync()
        }
    }
    private fun Int.dp() = (this * resources.displayMetrics.density).roundToInt()
    override fun onBind(intent: Intent?) = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == STOP) { quit(); return START_NOT_STICKY }
        try {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.channel), NotificationManager.IMPORTANCE_LOW))
            val stop = PendingIntent.getService(this, 2, Intent(this, KeysService::class.java).setAction(STOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val note = Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_keys).setContentTitle("Volume Keys is on")
                .setContentText("Tap to open the mixer").setOngoing(true).setOnlyAlertOnce(true)
                .setContentIntent(mixerPending()).setCategory(Notification.CATEGORY_SERVICE)
                .addAction(Notification.Action.Builder(null, getString(R.string.stop), stop).build()).build()
            if (Build.VERSION.SDK_INT >= 34) startForeground(17, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(17, note)
            if (!watching) {
                val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply {
                    addAction(Intent.ACTION_USER_PRESENT); addAction(Intent.ACTION_SCREEN_ON)
                }
                if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, filter, RECEIVER_NOT_EXPORTED)
                else @Suppress("UnspecifiedRegisterReceiverFlag") registerReceiver(screen, filter)
                watching = true
                ops.startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, packageName, watcher)
            }
            current = WeakReference(this)
            running.value = true
            sync()
        } catch (_: RuntimeException) {
            quit("Android could not start floating keys. Check overlay access and try again.")
        }
        return START_NOT_STICKY
    }
    private fun quit(reason: String? = null) {
        quitting = true
        if (reason != null) failure.value = reason
        detach()
        running.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
    private fun sync() {
        if (quitting) return
        val granted = Settings.canDrawOverlays(this)
        if (!granted) { quit("Overlay access is off. Tap Enable to restore floating keys."); return }
        if (!canShow(granted, asleep || guard.isKeyguardLocked, visible)) { detach(); return }
        if (panel == null) try { attach() } catch (_: RuntimeException) {
            quit("Cannot display floating keys. Check Display over other apps.")
        }
    }
    private fun detach() {
        repeats.forEach { it.stop() }
        repeats.clear()
        panel?.let { runCatching { wm.removeViewImmediate(it) } }
        panel = null
    }
    override fun onDestroy() {
        quitting = true
        main.removeCallbacksAndMessages(null)
        if (watching) {
            runCatching { unregisterReceiver(screen) }
            runCatching { ops.stopWatchingMode(watcher) }
        }
        detach()
        toast?.cancel()
        if (current.get() === this) { current.clear(); running.value = false }
        super.onDestroy()
    }
    override fun onConfigurationChanged(config: Configuration) {
        super.onConfigurationChanged(config)
        detach()
        sync()
    }
    private fun message(text: String) {
        toast?.cancel()
        toast = Toast.makeText(this, text, Toast.LENGTH_SHORT).also { it.show() }
    }
    private fun step(amount: Int): Boolean {
        if (panel == null || quitting || guard.isKeyguardLocked || !Settings.canDrawOverlays(this)) {
            sync(); return false
        }
        val channel = prefs.channel
        val old = audio.level(channel)
        val owner = panel
        val ticket = ++lastPress
        val result = audio.step(channel, amount, overlay = true, old = old)
        if (result == null) main.postDelayed({
            if (panel === owner && ticket == lastPress && !quitting) {
                audio.verifyStep(channel, old)?.let {
                    repeats.forEach { hold -> hold.stop() }
                    message(it)
                }
            }
        }, 155)
        if (result != null) message(if (result.startsWith("Minimum") || result.startsWith("Maximum")) result else "$result Tap the grip for settings.")
        return result == null
    }
    private fun showMixer() {
        if (guard.isKeyguardLocked) return
        runCatching { startActivity(mixerIntent()) }.onFailure { message("Open Volume Keys from the launcher.") }
    }
    // Physical left/right edges are intentional, including for RTL locales.
    @SuppressLint("ClickableViewAccessibility", "RtlHardcoded")
    private fun attach() {
        val dark = prefs.mode == 2 || (prefs.mode == 0 &&
            (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)
        val finish = KeyFinish(prefs.style, dark, prefs.shapeIndex)
        val visual = prefs.size.dp()
        val side = max(48.dp(), visual)
        val compact = prefs.collapsed
        val height = side * (if (compact) 1 else 3)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = finish.rail(side, visual)
            setPadding(0, 0, 0, 0)
            clipToOutline = true
        }
        val lp = LayoutParams(side, height, LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            alpha = prefs.opacity / 100f
            if (Build.VERSION.SDK_INT >= 30) {
                setFitInsetsTypes(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                isFitInsetsIgnoringVisibility = true
            }
        }
        // The window manager measures x and y relative to the inset-fitted frame.
        fun area(): Pair<Int, Int> {
            if (Build.VERSION.SDK_INT >= 30) {
                val metrics = wm.currentWindowMetrics
                val cut = metrics.windowInsets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                return (metrics.bounds.width() - cut.left - cut.right - side).coerceAtLeast(0) to
                    (metrics.bounds.height() - cut.top - cut.bottom - height).coerceAtLeast(0)
            }
            val size = Point()
            @Suppress("DEPRECATION") wm.defaultDisplay.getSize(size)
            val frame = Rect()
            root.getWindowVisibleDisplayFrame(frame)
            return (size.x - side).coerceAtLeast(0) to
                ((if (root.isAttachedToWindow && frame.height() > 0) min(size.y, frame.height()) else size.y) - height).coerceAtLeast(0)
        }
        fun place(x: Int, y: Int) {
            if (lp.x == x && lp.y == y) return
            lp.x = x; lp.y = y
            if (root.isAttachedToWindow && panel === root) runCatching { wm.updateViewLayout(root, lp) }
        }
        fun snap() {
            val (x, y) = area()
            val inset = min(x / 2, 6.dp())
            place(if (prefs.right) x - inset else inset, edgeY(prefs.height, y))
        }
        fun button(icon: Int, label: String, action: () -> Unit): ImageButton {
            return ImageButton(this).apply {
                contentDescription = label
                finish.decorate(this, icon, side, visual)
                setOnClickListener { action() }
                root.addView(this, side, side)
            }
        }
        fun key(amount: Int) {
            val up = amount > 0
            val view = button(if (up) R.drawable.ic_plus else R.drawable.ic_minus,
                prefs.channel.title + if (up) " volume up" else " volume down") { step(amount) }
            val hold = Hold({ ms, task -> main.postDelayed(task, ms) }, { main.removeCallbacks(it) }) { step(amount) }
            repeats.add(hold)
            view.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { v.isPressed = true; hold.start() }
                    MotionEvent.ACTION_MOVE -> if (event.x !in 0f..v.width.toFloat() || event.y !in 0f..v.height.toFloat()) {
                        v.isPressed = false; hold.stop()
                    }
                    else -> { v.isPressed = false; hold.stop() }
                }
                true
            }
        }
        if (!compact) key(1)
        val grip = button(if (compact) R.drawable.ic_expand else R.drawable.ic_grip,
            if (compact) "Expand volume keys" else "Open mixer. Drag to move. Hold to collapse.") {
            if (compact) { prefs.collapsed = false; detach(); sync() } else showMixer()
        }
        if (!compact) key(-1)
        var x0 = 0f; var y0 = 0f; var startX = 0; var startY = 0
        var dragging = false
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        grip.setOnLongClickListener {
            if (compact) showMixer() else { prefs.collapsed = true; detach(); sync() }
            true
        }
        grip.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    x0 = event.rawX; y0 = event.rawY; startX = lp.x; startY = lp.y; dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - x0; val dy = event.rawY - y0
                    if (hypot(dx, dy) > slop) dragging = true
                    if (dragging) {
                        v.cancelLongPress(); v.isPressed = false
                        val (w, h) = area()
                        place((startX + dx).roundToInt().coerceIn(0, w), (startY + dy).roundToInt().coerceIn(0, h))
                    }
                }
                MotionEvent.ACTION_UP -> if (dragging) {
                    val (w, h) = area()
                    prefs.right = lp.x >= w / 2
                    prefs.height = lp.y.toFloat() / max(1, h)
                    snap()
                    dragging = false
                    v.cancelLongPress()
                    v.isPressed = false
                    return@setOnTouchListener true
                }
                MotionEvent.ACTION_CANCEL -> { dragging = false; snap() }
            }
            dragging
        }
        root.setOnApplyWindowInsetsListener { _, insets ->
            root.post { if (panel === root && !dragging) snap() }
            insets
        }
        panel = root
        snap()
        wm.addView(root, lp)
    }
}
