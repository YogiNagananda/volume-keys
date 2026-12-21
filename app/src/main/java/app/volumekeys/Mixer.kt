package app.volumekeys

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt

private val light = lightColorScheme(
    primary = Color(0xFF00664F), onPrimary = Color.White,
    primaryContainer = Color(0xFFCDF3E2), onPrimaryContainer = Color(0xFF083D32),
    background = Color(0xFFF3F6F3), surface = Color(0xFFF3F6F3), onSurface = Color(0xFF112824),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFE5ECE8),
    surfaceContainerHighest = Color(0xFFDCE6E0), onSurfaceVariant = Color(0xFF445D55),
    outline = Color(0xFF61766F), outlineVariant = Color(0xFFCDDCD5),
    secondaryContainer = Color(0xFFD6EEE3), onSecondaryContainer = Color(0xFF124638))
private val dark = darkColorScheme(
    primary = Color(0xFF91EBCA), onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF174D40), onPrimaryContainer = Color(0xFFE0FFF0),
    background = Color(0xFF0F1917), surface = Color(0xFF0F1917), onSurface = Color(0xFFEDF6F1),
    surfaceContainer = Color(0xFF1A2825), surfaceContainerHigh = Color(0xFF253731),
    surfaceContainerHighest = Color(0xFF354942), onSurfaceVariant = Color(0xFFBDD1C8),
    outline = Color(0xFF8BA59A), outlineVariant = Color(0xFF354942),
    secondaryContainer = Color(0xFF285745), onSecondaryContainer = Color(0xFFD0F8E6))
private val colors @Composable get() = MaterialTheme.colorScheme
private val shape = RoundedCornerShape(22.dp)
private val LocalRevision = compositionLocalOf { 0 }
@Composable fun VolumeTheme(mode: Int, version: Int, content: @Composable () -> Unit) {
    val night = mode == 2 || mode == 0 && isSystemInDarkTheme()
    CompositionLocalProvider(LocalRevision provides version) {
        MaterialTheme(colorScheme = if (night) dark else light, content = content)
    }
}
@Composable private fun Symbol(id: Int, label: String? = null) {
    Icon(painterResource(id), label, Modifier.size(24.dp))
}
@Composable private fun Tool(id: Int, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(48.dp), enabled = enabled) { Symbol(id, label) }
}
@Composable private fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, lineHeight = 17.sp)
}
@Composable private fun Heading(text: String) {
    Text(text, Modifier.padding(top = 12.dp, bottom = 6.dp, start = 4.dp),
        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
}
@Composable private fun Block(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainer).padding(16.dp, 8.dp), content = content)
}
@Composable fun ExplainAccess(cancel: () -> Unit, proceed: () -> Unit) {
    AlertDialog(onDismissRequest = cancel, title = { Text("Use keys over other apps?") },
        text = { Text("Allow “Display over other apps” so the two buttons stay within reach in apps like YouTube. Choose Volume Keys in Android settings, then return here.\n\nNotifications are optional. They give you a Stop shortcut. You can always stop from the mixer.") },
        confirmButton = { Button(proceed) { Text("Open Android settings") } },
        dismissButton = { TextButton(cancel) { Text("Use without floating buttons") } })
}

@Composable fun Mixer(prefs: Prefs, snapshot: Snapshot, running: Boolean, canNotify: Boolean,
    screen: Int, issue: String?, audioIssue: Boolean, navigate: (Int) -> Unit, change: (Audio.() -> String?) -> Unit,
    update: () -> Unit, toggle: () -> Unit, dismiss: () -> Unit, sound: () -> Unit, notify: () -> Unit) {
    LocalRevision.current
    BackHandler(screen != 0) { navigate(screen - 1) }
    Box(Modifier.fillMaxSize().background(Color(0x7606110E))) {
        Box(Modifier.matchParentSize().clickable(onClickLabel = "Close mixer", indication = null,
            interactionSource = null) { navigate(-1) })
        Surface(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding().widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            shape = RoundedCornerShape(30.dp), color = colors.surface) {
            Column(Modifier.padding(horizontal = 12.dp).padding(top = 5.dp, bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (screen != 0) Tool(R.drawable.ic_back, "Back") { navigate(screen - 1) }
                    Text(listOf("Volume Keys", "Settings", "Privacy")[screen],
                        Modifier.weight(1f).padding(start = if (screen == 0) 8.dp else 0.dp),
                        fontSize = 22.sp, letterSpacing = (-.6).sp, fontWeight = FontWeight.SemiBold)
                    if (screen == 0) Tool(R.drawable.ic_settings, "Settings") { navigate(1) }
                    Tool(R.drawable.ic_close, "Close") { navigate(-1) }
                }
                val scroll = key(screen) { rememberScrollState() }
                Column(Modifier.weight(1f, fill = false).verticalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (issue != null && screen == 0) {
                        LaunchedEffect(issue) { scroll.scrollTo(0) }
                        Column(Modifier.fillMaxWidth().clip(shape).background(colors.errorContainer).padding(14.dp, 6.dp)) {
                            Text(issue, color = colors.onErrorContainer, style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            Row {
                                if (audioIssue) TextButton(sound) { Text("Sound settings", color = colors.onErrorContainer) }
                                TextButton(dismiss) { Text("Dismiss", color = colors.onErrorContainer) }
                            }
                        }
                    }
                    when (screen) {
                        0 -> {
                            Media(snapshot.levels.getValue(Channel.MEDIA), change)
                            Row(Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainer)
                                .padding(start = 14.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("Floating keys", fontWeight = FontWeight.Medium)
                                    Hint(if (running) "Close mixer to use · ${prefs.channel.title}" else "Off · ${prefs.channel.title}")
                                }
                                Tool(R.drawable.ic_edit, "Customize floating keys") { navigate(1) }
                                if (running) FilledTonalButton(toggle) { Text("Stop") }
                                else Button(toggle) { Text("Enable") }
                            }
                            if (running && !canNotify) {
                                Hint("Notifications are off. Use Stop here to remove the keys.")
                                TextButton(notify) { Text("Notification settings") }
                            }
                            Block {
                                Channel.entries.drop(1).forEach { c ->
                                    Stream(c, snapshot.levels.getValue(c), change)
                                }
                                Hint(when (snapshot.link) {
                                    Link.LINKED -> "Ringtone and notifications are linked."
                                    Link.SEPARATE -> "Android may link system sounds to the ringer."
                                    Link.UNKNOWN -> "Android may link ringtone, notifications and system sounds."
                                }, Modifier.padding(bottom = 4.dp))
                            }
                            Block {
                                Heading("Ringer mode")
                                Choices(listOf("Normal", "Vibrate", "Silent"), 2 - snapshot.mode,
                                    enabled = !snapshot.fixed && snapshot.mode in 0..2) { n ->
                                    change { mode(2 - n) }
                                }
                            }
                            Presets(prefs, update, change)
                            TextButton(sound, Modifier.fillMaxWidth()) { Text("Android Sound settings") }
                        }
                        1 -> Options(prefs, update, navigate, notify, sound)
                        else -> Privacy()
                    }
                }
            }
        }
    }
}

@Composable private fun VolumeSlider(c: Channel, level: Level, modifier: Modifier, set: (Int) -> Unit) {
    var drag by remember(c) { mutableStateOf<Float?>(null) }
    val min = level.min.toFloat()
    val max = level.max.coerceAtLeast(level.min + 1).toFloat()
    val value = drag ?: level.value.toFloat().coerceIn(min, max)
    Slider(value, onValueChange = {
        drag = it
    }, onValueChangeFinished = {
        val next = drag?.roundToInt()
        drag = null
        if (next != null) set(next)
    }, enabled = level.active, valueRange = min..max,
        modifier = modifier.heightIn(min = 48.dp).semantics {
            contentDescription = "${c.title} volume"
            stateDescription = "${value.roundToInt()} of ${level.max}"
        }, colors = SliderDefaults.colors(inactiveTrackColor = colors.onSurface.copy(alpha = .16f)))
}
@Composable private fun Media(level: Level, change: (Audio.() -> String?) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(shape).background(colors.primaryContainer).padding(horizontal = 8.dp, vertical = 4.dp)) {
        CompositionLocalProvider(LocalContentColor provides colors.onPrimaryContainer) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { Symbol(R.drawable.ic_media) }
                Column(Modifier.weight(1f)) {
                    Text("Media", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Text(level.reason ?: if (level.muted) "Muted" else "Current output",
                        style = MaterialTheme.typography.bodySmall)
                }
                Text("${level.value}", fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
                Text(" / ${level.max}", style = MaterialTheme.typography.labelMedium)
                Tool(if (level.muted) R.drawable.ic_system else R.drawable.ic_mute,
                    if (level.muted) "Unmute media" else "Mute media", level.active) { change { toggleMedia() } }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Tool(R.drawable.ic_minus, "Media down", level.active && level.value > level.min) { change { step(Channel.MEDIA, -1) } }
                VolumeSlider(Channel.MEDIA, level, Modifier.weight(1f)) { change { change(Channel.MEDIA, it) } }
                Tool(R.drawable.ic_plus, "Media up", level.active && level.value < level.max) { change { step(Channel.MEDIA, 1) } }
            }
        }
    }
}
@Composable private fun Stream(c: Channel, level: Level, change: (Audio.() -> String?) -> Unit) {
    val icon = when (c) {
        Channel.RING -> R.drawable.ic_ring
        Channel.NOTICE -> R.drawable.ic_notice
        Channel.ALARM -> R.drawable.ic_alarm
        Channel.CALL -> R.drawable.ic_call
        else -> R.drawable.ic_system
    }
    if (LocalDensity.current.fontScale > 1.15f) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Symbol(icon)
                Spacer(Modifier.width(8.dp))
                Text(c.title, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                if (level.active) Text(if (level.muted) "Off" else level.value.toString())
            }
            if (level.active) VolumeSlider(c, level, Modifier.fillMaxWidth()) { change { change(c, it) } }
            else Hint(level.reason ?: "Unavailable")
        }
        return
    }
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Symbol(icon)
        Spacer(Modifier.width(8.dp))
        Text(c.title, Modifier.weight(1.15f), style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium)
        if (!level.active) Hint(level.reason ?: "Unavailable", Modifier.weight(1.35f))
        else {
            VolumeSlider(c, level, Modifier.weight(1f)) { change { change(c, it) } }
            Text(if (level.muted) "Off" else level.value.toString(), Modifier.widthIn(min = 32.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.End, style = MaterialTheme.typography.labelLarge)
        }
    }
}
@Composable private fun Choices(items: List<String>, selected: Int, enabled: Boolean = true, choose: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp))
        .background(colors.surfaceContainerHigh)) {
        items.forEachIndexed { i, text ->
            val active = i == selected && enabled
            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
                .background(if (active) colors.primary else Color.Transparent)
                .clickable(enabled, role = Role.RadioButton) { choose(i) }
                .semantics { this.selected = active }.padding(3.dp),
                contentAlignment = Alignment.Center) {
                Text(text, color = if (active) colors.onPrimary else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

@Composable private fun Presets(prefs: Prefs, update: () -> Unit, change: (Audio.() -> String?) -> Unit) {
    LocalRevision.current
    var edit by rememberSaveable { mutableIntStateOf(-1) }
    if (edit < 0) Block {
        Heading("Presets")
        repeat(3) { i ->
            val scene = prefs.scene(i)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).heightIn(min = 52.dp)
                    .clickable(onClickLabel = "Apply ${scene.name}") { change { apply(scene) } },
                    verticalArrangement = Arrangement.Center) {
                    Text(scene.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                    Hint("Media ${scene.media}%" + (scene.ring?.let { " · Ringtone $it%" } ?: ""))
                }
                Tool(R.drawable.ic_edit, "Edit ${scene.name}") { edit = i }
            }
        }
    }
    if (edit >= 0) {
        val original = prefs.scene(edit)
        var name by rememberSaveable { mutableStateOf(original.name) }
        var media by rememberSaveable { mutableIntStateOf(original.media) }
        var withRing by rememberSaveable { mutableStateOf(original.ring != null) }
        var ring by rememberSaveable { mutableIntStateOf(original.ring ?: 50) }
        BackHandler { edit = -1 }
        Block {
            Heading("Edit preset")
            Column {
                OutlinedTextField(name, { name = it.take(28) }, Modifier.fillMaxWidth(), label = { Text("Name") }, singleLine = true)
                Heading("Media · $media%")
                Slider(media.toFloat(), { media = it.roundToInt() }, Modifier.semantics { contentDescription = "Media percent" }, valueRange = 0f..100f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Include ringtone", Modifier.weight(1f))
                    Switch(withRing, { withRing = it })
                }
                if (withRing) {
                    Heading("Ringtone · $ring%")
                    Slider(ring.toFloat(), { ring = it.roundToInt() }, Modifier.semantics { contentDescription = "Ringtone percent" }, valueRange = 1f..100f)
                    Hint("At least one step. Linked alerts may also change.")
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton({ edit = -1 }) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button({
                    prefs.save(edit, Scene(name.trim(), media, ring.takeIf { withRing }))
                    edit = -1
                    update()
                }, enabled = name.isNotBlank()) { Text("Save") }
            }
        }
    }
}

@Composable private fun Options(prefs: Prefs, update: () -> Unit, navigate: (Int) -> Unit,
                                notify: () -> Unit, sound: () -> Unit) {
    LocalRevision.current
    var menu by remember { mutableStateOf(false) }
    Block {
        Heading("Floating buttons")
        Choices(listOf("Mint", "iOS", "Material", "Noir"), prefs.style) { prefs.style = it; update() }
        val keyShape = prefs.shapeIndex
        Heading("Button shape")
        Choices(listOf("Auto", "Round", "Soft", "Square"), keyShape) { prefs.shapeIndex = it; update() }
        val side = prefs.size
        val touch = side.coerceAtLeast(48)
        val opacity = prefs.opacity
        val style = prefs.style
        val dark = prefs.mode == 2 || (prefs.mode == 0 && isSystemInDarkTheme())
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(76.dp).height(220.dp).clip(RoundedCornerShape(20.dp))
                .background(colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                AndroidView(factory = { ctx ->
                    LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        clipToOutline = true
                        importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        repeat(3) { addView(ImageButton(ctx).apply { isClickable = false; isFocusable = false }) }
                    }
                }, modifier = Modifier.size(touch.dp, (touch * 3).dp), update = { root ->
                    val px = (touch * root.resources.displayMetrics.density).roundToInt()
                    val visual = (side * root.resources.displayMetrics.density).roundToInt()
                    val finish = KeyFinish(style, dark, keyShape)
                    root.background = finish.rail(px, visual)
                    root.setPadding(0, 0, 0, 0)
                    root.alpha = opacity / 100f
                    listOf(R.drawable.ic_plus, R.drawable.ic_grip, R.drawable.ic_minus).forEachIndexed { index, icon ->
                        val key = root.getChildAt(index) as ImageButton
                        key.layoutParams = LinearLayout.LayoutParams(px, px)
                        finish.decorate(key, icon, px, visual)
                    }
                })
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Heading("Size · $side dp")
                Slider(side.toFloat(), { prefs.size = it.roundToInt(); update() },
                    Modifier.semantics { contentDescription = "Button size" }, valueRange = 10f..72f)
                Heading("Transparency · ${100-opacity}%")
                Slider((100-opacity).toFloat(), { prefs.opacity = 100-it.roundToInt(); update() },
                    Modifier.semantics { contentDescription = "Button transparency" }, valueRange = 0f..80f)
            }
        }
        Hint(if (side < 48) "Small buttons keep a 48 dp touch area. Close the mixer to apply." else "Preview at actual size. Changes save automatically and apply when you close the mixer.")
        Box {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable { menu = true },
                verticalAlignment = Alignment.CenterVertically) {
                Text("Sound channel", Modifier.weight(1f))
                Text(prefs.channel.title + "  ▾", color = colors.primary, fontWeight = FontWeight.SemiBold)
            }
            DropdownMenu(menu, { menu = false }) {
                Channel.entries.forEach { c ->
                    DropdownMenuItem(text = { Text(c.title) }, onClick = { prefs.channel = c; menu = false; update() })
                }
            }
        }
        Heading("Screen edge")
        Choices(listOf("Left", "Right"), if (prefs.right) 1 else 0) { prefs.right = it == 1; update() }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Collapsed", Modifier.weight(1f))
            Switch(prefs.collapsed, { prefs.collapsed = it; update() })
        }
        Hint("Tap the grip for the mixer. Drag it to move, or hold it to collapse. Tap a collapsed key to expand.", Modifier.padding(bottom = 6.dp))
    }
    Block {
        Heading("Appearance")
        Choices(listOf("Device", "Light", "Dark"), prefs.mode) { prefs.mode = it; update() }
    }
    Block {
        Heading("Quick access")
        Hint("Edit Android Quick Settings and add Volume Keys. The tile opens this mixer even when floating keys are off.")
        TextButton(notify) { Text("Notification settings") }
        TextButton(sound) { Text("Android Sound settings") }
        TextButton({ navigate(2) }) { Text("Privacy") }
    }
}
@Composable private fun Privacy() {
    Block {
        Heading("Your controls stay on this phone")
        Text("Volume Keys works offline. It reads sound levels and ringer mode to display and change your controls. It never records audio or reads the content of other apps.")
        Heading("Permissions")
        Text("Overlay access draws the keys above other apps. A foreground service keeps them available until you stop. Optional notifications provide a Stop shortcut.")
        Heading("Local storage")
        Text("Preferences, position and presets stay in private app storage. Clear app storage or uninstall to erase them. Android retains your system sound settings.")
        Heading("No tracking")
        Text("No account, ads, purchases, analytics, collection or sharing. For help, use the developer contact on the store listing.", Modifier.padding(bottom = 10.dp))
    }
}
