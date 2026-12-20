package com.openlauncher.app.ui.widget

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Binder
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.hcn.autocan.hiworld.gm.air.AIR
import com.openlauncher.climate.core.ClimateController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

/**
 * Renders the climate tile at the launcher's 1x1, 2x1 and 3x1 cell sizes on the
 * real Android 9 framework, fed by a fake AutoCan speaking the OEM Binder protocol,
 * and checks the buttons send the right AutoCan commands.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w1024dp-h600dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ClimateWidgetTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private class FakeAutoCan : Binder() {
        val commands = mutableListOf<Pair<Int, Int>>()
        @Volatile var callback: IBinder? = null

        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            when (code) {
                1 -> {
                    data.enforceInterface(CTRL)
                    val id = data.readInt()
                    val action = data.readInt()
                    synchronized(commands) { commands += id to action }
                }
                2 -> {
                    data.enforceInterface(CTRL); callback = data.readStrongBinder()
                }
                3 -> {
                    data.enforceInterface(CTRL); data.readStrongBinder(); callback = null
                }
                else -> return false
            }
            reply?.writeNoException()
            return true
        }

        fun push(air: AIR) {
            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            try {
                data.writeInterfaceToken(CB)
                data.writeInt(1)
                air.writeToParcel(data, 0)
                callback!!.transact(1, data, reply, 0)
                reply.readException()
            } finally {
                reply.recycle(); data.recycle()
            }
        }

        fun drain(): List<Pair<Int, Int>> = synchronized(commands) {
            commands.toList().also { commands.clear() }
        }

        companion object {
            const val CTRL = "com.hcn.autocan.aidl.IAirCtrlServices"
            const val CB = "com.hcn.autocan.aidl.IAirCallBack"
        }
    }

    private fun psaFrame() = AIR().apply {
        airPower(1); AC(1); ACMax(0); autoMode(0); dual(1); cycleMode(2)
        windMode(3); windLevelMax(8); windLevel(4)
        setLeftTemp("21.5℃"); setRightTemp("23.0℃")
        frontDisFog(0); rearDisFog(0)
    }

    private fun settle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        compose.waitForIdle()
    }

    @Before
    fun resetController() = ClimateController.resetForTest()

    @Test
    fun rendersAtEachTileSizeAndSendsCommands() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val autoCan = FakeAutoCan()
        shadowOf(app).setComponentNameAndServiceForBindService(
            ComponentName("com.hcn.autocan", "com.hcn.autocan.service.CanService"), autoCan
        )

        var tile by mutableStateOf(DpSize(300.dp, 270.dp))
        compose.setContent {
            Box(Modifier.testTag("tile").size(tile).background(Color(0xFF0B0B0B))) {
                ClimateWidget(accent = Color.White, isDayMode = false, modifier = Modifier.fillMaxSize())
            }
        }
        repeat(100) { if (autoCan.callback == null) { Thread.sleep(20); settle() } }
        assertTrue("widget registered with AutoCan", autoCan.callback != null)
        autoCan.push(psaFrame())
        settle()

        val sizes = listOf(
            "widget_1x1.png" to DpSize(300.dp, 270.dp),
            "widget_2x1.png" to DpSize(610.dp, 270.dp),
            "widget_3x1.png" to DpSize(920.dp, 270.dp),
        )
        for ((name, size) in sizes) {
            tile = size
            settle()
            capture(name)
        }

        // At 3x1 every control is present: check what each one sends.
        fun tapAndExpect(description: String, command: Int) {
            compose.onNodeWithContentDescription(description).performClick()
            Thread.sleep(500); settle()
            assertEquals(description, listOf(command to 0, command to 1), autoCan.drain())
        }
        tapAndExpect("Raise DRIVER", 4)
        tapAndExpect("Lower DRIVER", 5)
        tapAndExpect("Raise FAN", 2)
        tapAndExpect("Lower FAN", 3)
        tapAndExpect("Raise PASSENGER", 6)
        tapAndExpect("Lower PASSENGER", 7)
        tapAndExpect("A/C", 16)

        // The driver changes the climate with the car's own buttons: the tile follows
        // without being touched.
        autoCan.push(psaFrame().apply { setLeftTemp("25.0℃"); windLevel(7); AC(0) })
        settle()
        compose.onNodeWithText("25.0°", substring = true).assertExists()
        compose.onNodeWithText("21.5°", substring = true).assertDoesNotExist()
        capture("widget_after_hardware_change.png")
        assertTrue("no command sent for a car-side change", autoCan.drain().isEmpty())
    }

    /** Draws the window like the screen would and crops to the tile. */
    private fun capture(name: String) {
        val bounds = compose.onNodeWithTag("tile").fetchSemanticsNode().boundsInWindow
        val root = compose.activity.window.decorView
        val full = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(full))
        val left = bounds.left.toInt().coerceIn(0, full.width - 1)
        val top = bounds.top.toInt().coerceIn(0, full.height - 1)
        val width = bounds.width.toInt().coerceAtMost(full.width - left)
        val height = bounds.height.toInt().coerceAtMost(full.height - top)
        save(Bitmap.createBitmap(full, left, top, width, height), name)
    }

    private fun save(bitmap: Bitmap, name: String) {
        val dir = File(System.getProperty("user.dir"), "build/screens").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
