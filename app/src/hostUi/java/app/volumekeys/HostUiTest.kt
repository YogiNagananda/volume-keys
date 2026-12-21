package app.volumekeys

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.AudioManager
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class HostUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    @Before fun reset() {
        ui.runOnIdle {
            KeysService.failure.value = null
            ShadowSettings.setCanDrawOverlays(false)
        }
    }
    private fun draw(name: String, view: View) {
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bmp))
        val dir = File("build/review").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    private fun capture(name: String) {
        ui.waitForIdle()
        ui.runOnIdle { draw(name, ui.activity.window.decorView) }
    }
    @Test fun lightDarkMixerAndSettings() {
        val audio = ui.activity.getSystemService(AudioManager::class.java)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, 6, 0)
        audio.setStreamVolume(AudioManager.STREAM_RING, 4, 0)
        audio.setStreamVolume(AudioManager.STREAM_NOTIFICATION, 3, 0)
        audio.setStreamVolume(AudioManager.STREAM_ALARM, 5, 0)
        audio.setStreamVolume(AudioManager.STREAM_SYSTEM, 2, 0)
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Media").assertIsDisplayed()
        capture("mixer-light")
        ui.onNodeWithContentDescription("Settings").performClick()
        capture("settings-light")
        ui.onNodeWithText("Dark").performScrollTo().performClick()
        ui.onNodeWithText("Floating buttons").performScrollTo()
        capture("settings-dark")
        ui.onNodeWithContentDescription("Back").performClick()
        capture("mixer-dark")
    }
    @Test fun permissionExplanationAndOfflineFallback() {
        ui.onNodeWithText("Enable").performScrollTo().performClick()
        ui.onNodeWithText("Use without floating buttons").performClick()
        ui.onNodeWithText("Media").assertIsDisplayed()
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Privacy").performScrollTo().performClick()
        ui.onNodeWithText("No tracking").performScrollTo().assertIsDisplayed()
        assertFalse(KeysService.running.value)
    }
    @Test fun changedOutsideAppIsReadAndMediaStepLeavesAlarmAlone() {
        val context = ui.activity
        val manager = context.getSystemService(AudioManager::class.java)
        val audio = Audio(context)
        manager.setStreamVolume(AudioManager.STREAM_MUSIC, 4, 0)
        assertEquals(4, audio.read().levels.getValue(Channel.MEDIA).value)
        manager.setStreamVolume(AudioManager.STREAM_MUSIC, 7, 0)
        val before = audio.read()
        assertEquals(7, before.levels.getValue(Channel.MEDIA).value)
        assertNull(audio.step(Channel.MEDIA, 1))
        val after = audio.read()
        assertEquals(8, after.levels.getValue(Channel.MEDIA).value)
        assertEquals(before.levels[Channel.ALARM], after.levels[Channel.ALARM])
        assertEquals(before.levels[Channel.CALL], after.levels[Channel.CALL])
    }
    @Test fun minimumSizePersistsAndRenders() {
        ui.onNodeWithContentDescription("Customize floating keys").performClick()
        ui.onNodeWithContentDescription("Button size").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(10f) }
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Size · 10 dp").assertIsDisplayed()
        assertEquals(10, Prefs(ui.activity).size)
        capture("small")
    }

    @Test fun customizeKeysAndPersistAppearance() {
        ui.onNodeWithContentDescription("Customize floating keys").performClick()
        ui.onNodeWithText("Material").performClick()
        ui.onNodeWithText("Square").performClick()
        ui.onNodeWithContentDescription("Button size").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(64f) }
        ui.onNodeWithContentDescription("Button transparency").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(45f) }
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Size · 64 dp").assertExists()
        ui.onNodeWithText("Transparency · 45%").assertExists()
        assertEquals(2, Prefs(ui.activity).style)
        assertEquals(3, Prefs(ui.activity).shapeIndex)
        capture("material")
        ui.onNodeWithText("Soft").performClick()
        ui.onNodeWithText("iOS").performClick()
        capture("ios")
        ui.onNodeWithText("Noir").performClick()
        ui.onNodeWithText("Round").performClick()
        capture("noir")
    }

    @Test fun overlayThemesAndRevocation() {
        ui.runOnIdle {
            ShadowSettings.setCanDrawOverlays(true)
            KeysService.mixerVisible(false)
            val ctl = Robolectric.buildService(KeysService::class.java).create()
            val service = ctl.get()
            val field = service.javaClass.getDeclaredField("panel").apply { isAccessible = true }
            try {
                for (i in 1..2) {
                    KeysService.mixerVisible(true)
                    Prefs(service).mode = i
                    service.onStartCommand(Intent(service, KeysService::class.java), 0, i)
                    KeysService.mixerVisible(false)
                    val v = field.get(service) as ViewGroup
                    assertEquals(3, v.childCount)
                    val s = (service.resources.displayMetrics.density * 52).toInt()
                    v.measure(View.MeasureSpec.makeMeasureSpec(s, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(s*3, View.MeasureSpec.EXACTLY))
                    v.layout(0, 0, s, s*3)
                    draw(if (i == 1) "keys-light" else "keys-dark", v)
                    val am = service.getSystemService(AudioManager::class.java)
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, 3, 0)
                    fun press(index: Int) {
                        val time = android.os.SystemClock.uptimeMillis()
                        for (action in 0..1) {
                            val event = android.view.MotionEvent.obtain(time, time, action, s/2f, s/2f, 0)
                            v.getChildAt(index).dispatchTouchEvent(event)
                            event.recycle()
                        }
                    }
                    press(0)
                    assertEquals(4, am.getStreamVolume(AudioManager.STREAM_MUSIC))
                    press(2)
                    assertEquals(3, am.getStreamVolume(AudioManager.STREAM_MUSIC))
                }
                ShadowSettings.setCanDrawOverlays(false)
                KeysService.mixerVisible(false)
                assertFalse(KeysService.running.value)
                assertNull(field.get(service))
            } finally {
                ctl.destroy()
                KeysService.mixerVisible(true)
                KeysService.failure.value = null
            }
        }
    }
    @Test fun widgetOpensMixerWithoutPermission() {
        ui.runOnIdle {
            val app = ui.activity.application
            val manager = org.robolectric.Shadows.shadowOf(android.appwidget.AppWidgetManager.getInstance(app))
            val id = manager.createWidget(MixerWidget::class.java, R.layout.mixer_widget)
            assertTrue(manager.getViewFor(id).findViewById<View>(R.id.open_mixer).performClick())
            val intent = org.robolectric.Shadows.shadowOf(app).nextStartedActivity
            assertEquals(MainActivity::class.java.name, intent.component?.className)
            assertFalse(KeysService.running.value)
        }
    }
    @Test fun stopAndReopenWithoutNotifications() {
        org.robolectric.Shadows.shadowOf(ui.activity.application).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        assertEquals(android.content.pm.PackageManager.PERMISSION_DENIED,
            ui.activity.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS))
        ui.runOnIdle {
            ShadowSettings.setCanDrawOverlays(true)
            KeysService.mixerVisible(false)
            repeat(2) {
                val ctl = Robolectric.buildService(KeysService::class.java).create()
                val service = ctl.get()
                service.onStartCommand(Intent(service, KeysService::class.java), 0, 1)
                assertTrue(KeysService.running.value)
                KeysService.stop(service)
                assertFalse(KeysService.running.value)
                ctl.destroy()
            }
            KeysService.mixerVisible(true)
            ShadowSettings.setCanDrawOverlays(false)
        }
    }
    @Test fun settingsPersistenceAndPresets() {
        ui.onNodeWithContentDescription("Settings").performClick()
        ui.onNodeWithText("Left").performScrollTo().performClick()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Screen edge").performScrollTo().assertIsDisplayed()
        assertFalse(Prefs(ui.activity).right)
        ui.onNodeWithContentDescription("Back").performClick()
        ui.onNodeWithContentDescription("Edit Quiet").performScrollTo().performClick()
        ui.onNodeWithText("Edit preset").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Save").performScrollTo().performClick()
        ui.onNodeWithText("Quiet").assertExists()
        assertNull(Prefs(ui.activity).scene(0).ring)
        assertFalse(KeysService.running.value)
    }
}
