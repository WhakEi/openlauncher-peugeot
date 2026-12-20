/*
 * Copyright (C) 2026 OpenLauncher contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.car.hvac;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.app.Application;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Binder;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.android.car.hvac.ui.FanSpeedBarSegment;
import com.android.car.hvac.ui.TemperatureBarOverlay;
import com.hcn.autocan.hiworld.gm.air.AIR;
import com.openlauncher.climate.core.ClimateController;
import com.openlauncher.climate.core.PsaCanBox;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs the Climate app on the real Android 9 (API 28) framework at a 1024x600
 * head-unit resolution, against a fake AutoCan service that speaks the OEM Binder
 * protocol byte-for-byte (IAirCtrlServices / IAirCallBack with the OEM AIR parcel).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, qualifiers = "w1024dp-h600dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ClimateActivityTest {

    private static final String DESC_CTRL = "com.hcn.autocan.aidl.IAirCtrlServices";
    private static final String DESC_CB = "com.hcn.autocan.aidl.IAirCallBack";

    /** Mimics AutoCan's CanService binder (IAirCtrlServices.Stub). */
    static final class FakeAutoCan extends Binder {
        final List<int[]> commands = new ArrayList<>();
        volatile IBinder callback;

        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) {
            switch (code) {
                case 1: // airCtrl(int ctrl_id, int action)
                    data.enforceInterface(DESC_CTRL);
                    int id = data.readInt();
                    int action = data.readInt();
                    synchronized (commands) {
                        commands.add(new int[]{id, action});
                    }
                    reply.writeNoException();
                    return true;
                case 2: // registerCallBack(IAirCallBack)
                    data.enforceInterface(DESC_CTRL);
                    callback = data.readStrongBinder();
                    reply.writeNoException();
                    return true;
                case 3: // unRegisterCallBack(IAirCallBack)
                    data.enforceInterface(DESC_CTRL);
                    data.readStrongBinder();
                    callback = null;
                    reply.writeNoException();
                    return true;
                default:
                    return false;
            }
        }

        /** Pushes state the way AutoCan's IAirCallBack.Proxy.CallBackEvent does. */
        void push(AIR air) throws Exception {
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            try {
                data.writeInterfaceToken(DESC_CB);
                data.writeInt(1);
                air.writeToParcel(data, 0);
                callback.transact(1, data, reply, 0);
                reply.readException();
            } finally {
                reply.recycle();
                data.recycle();
            }
        }

        List<int[]> drain() {
            synchronized (commands) {
                List<int[]> copy = new ArrayList<>(commands);
                commands.clear();
                return copy;
            }
        }
    }

    /** What the Hiworld Peugeot decoder fills in for a typical PSA_W22 frame. */
    private static AIR psaFrame() {
        AIR air = new AIR();
        air.airPower(1);
        air.AC(1);
        air.ACMax(0);
        air.autoMode(0);
        air.setWindIntensity(2);          // AUTO normal
        air.dual(1);
        air.cycleMode(2);                 // fresh air
        air.windMode(3);                  // feet + face
        air.windLevelMax(8);
        air.windLevel(4);
        air.setLeftTemp("21.5℃");
        air.setRightTemp("23.0℃");
        air.frontDisFog(0);
        air.rearDisFog(0);
        return air;
    }

    /** Frames written to the CAN box (full-control mode). */
    private final List<byte[]> mFrames = new ArrayList<>();

    @Before
    public void setUp() {
        ClimateController.resetForTest();
        PsaCanBox.setTestSink(null, false);
    }

    @After
    public void tearDown() {
        PsaCanBox.setTestSink(null, null);
        ClimateController.resetForTest();
    }

    private FakeAutoCan installAutoCan() {
        Application app = ApplicationProvider.getApplicationContext();
        FakeAutoCan autoCan = new FakeAutoCan();
        shadowOf(app).setComponentNameAndServiceForBindService(
                new ComponentName("com.hcn.autocan", "com.hcn.autocan.service.CanService"),
                autoCan);
        return autoCan;
    }

    private void enableFullControl() {
        PsaCanBox.setTestSink(frame -> {
            synchronized (mFrames) {
                mFrames.add(frame);
            }
        }, true);
    }

    private ClimateActivity startWithCar(FakeAutoCan autoCan, AIR frame) throws Exception {
        ClimateActivity activity = Robolectric.buildActivity(ClimateActivity.class).setup().get();
        settle();
        waitFor(() -> autoCan.callback != null);
        autoCan.push(frame);
        settle();
        return activity;
    }

    /** Without system privileges: AutoCan's remote buttons, stock page for the rest. */
    @Test
    public void basicModeUsesAutoCanButtonsAndStockPageForTheRest() throws Exception {
        Application app = ApplicationProvider.getApplicationContext();
        FakeAutoCan autoCan = installAutoCan();
        ClimateActivity activity = startWithCar(autoCan, psaFrame());

        // ── State shown on screen ──────────────────────────────────────────
        TemperatureBarOverlay driver = activity.findViewById(R.id.driver_temperature);
        TemperatureBarOverlay passenger = activity.findViewById(R.id.passenger_temperature);
        assertEquals("21.5°", text(driver, R.id.temperature_text));
        assertEquals("23.0°", text(passenger, R.id.temperature_text));
        assertEquals(4, litSegments(activity));
        assertTrue(on(activity, R.id.ac_button));
        assertFalse(on(activity, R.id.ac_max_button));
        assertFalse(on(activity, R.id.recycle_air_button));
        assertTrue(on(activity, R.id.dual_button));
        assertTrue(on(activity, R.id.hvac_master_switch));
        assertTrue("face open", on(activity, R.id.vent_face));
        assertTrue("feet open", on(activity, R.id.vent_feet));
        assertFalse("windshield closed", on(activity, R.id.vent_windshield));
        assertEquals(View.GONE, activity.findViewById(R.id.left_seat_heater).getVisibility());
        assertEquals(View.GONE, activity.findViewById(R.id.right_seat_heater).getVisibility());
        assertEquals(activity.getString(R.string.status_live_basic), status(activity));

        // ── Commands sent to AutoCan ───────────────────────────────────────
        View up = driver.findViewById(R.id.increase_button);
        touch(up, MotionEvent.ACTION_DOWN);
        touch(up, MotionEvent.ACTION_UP);
        assertPresses(autoCan, 4, 1);

        View down = passenger.findViewById(R.id.decrease_button);
        touch(down, MotionEvent.ACTION_DOWN);
        touch(down, MotionEvent.ACTION_UP);
        assertPresses(autoCan, 7, 1);

        segment(activity, 6).performClick();
        assertPresses(autoCan, 2, 2);

        activity.findViewById(R.id.ac_button).performClick();
        assertPresses(autoCan, 16, 1);
        activity.findViewById(R.id.recycle_air_button).performClick();
        assertPresses(autoCan, 8, 1);

        activity.findViewById(R.id.fan_off).performClick();
        assertPresses(autoCan, 3, 4);

        // A vent can't be set this way: AutoCan's own climate page opens instead.
        activity.findViewById(R.id.vent_windshield).performClick();
        settle();
        Intent started = shadowOf(app).getNextStartedActivity();
        assertNotNull(started);
        assertEquals(new ComponentName("com.hcn.autocan",
                "com.hcn.autocan.activity.CanActivity"), started.getComponent());
        assertEquals("com.hcn.autocan.hiworld.ford.Fragment_AirSetMondeo",
                started.getStringExtra("ToFragment"));
        assertFalse("button shows the car's real vent again", on(activity, R.id.vent_windshield));
        assertTrue(autoCan.drain().isEmpty());
    }

    /** Signed with the platform key: every function is a direct, explicit CAN frame. */
    @Test
    public void fullControlSendsExactPsaFramesForEveryFunction() throws Exception {
        enableFullControl();
        FakeAutoCan autoCan = installAutoCan();
        ClimateActivity activity = startWithCar(autoCan, psaFrame());
        assertEquals(activity.getString(R.string.status_live), status(activity));

        TemperatureBarOverlay driver = activity.findViewById(R.id.driver_temperature);
        TemperatureBarOverlay passenger = activity.findViewById(R.id.passenger_temperature);

        View up = driver.findViewById(R.id.increase_button);
        touch(up, MotionEvent.ACTION_DOWN);
        touch(up, MotionEvent.ACTION_UP);
        assertFrames(cmd(12, 1));                     // driver warmer

        View down = passenger.findViewById(R.id.decrease_button);
        touch(down, MotionEvent.ACTION_DOWN);
        touch(down, MotionEvent.ACTION_UP);
        assertFrames(cmd(13, 2));                     // passenger cooler

        segment(activity, 6).performClick();
        assertFrames(cmd(11, 1), cmd(11, 1));         // fan 4 -> 6

        tap(activity, R.id.ac_button);
        assertFrames(cmd(2, 0));                      // A/C off
        tap(activity, R.id.ac_max_button);
        assertFrames(cmd(3, 1));                      // A/C MAX on
        tap(activity, R.id.recycle_air_button);
        assertFrames(cmd(7, 0), cmd(16, 1));          // recirculation (AutoCan's sequence)

        tap(activity, R.id.vent_windshield);
        assertFrames(cmd(8, 1));                      // windshield vent open
        assertTrue(on(activity, R.id.vent_windshield));
        tap(activity, R.id.vent_face);
        assertFrames(cmd(9, 0));                      // face vent closed
        assertFalse(on(activity, R.id.vent_face));
        tap(activity, R.id.vent_feet);
        assertFrames(cmd(10, 0));                     // feet vent closed

        tap(activity, R.id.auto_button);
        assertFrames(cmd(4, 1));                      // AUTO on
        tap(activity, R.id.auto_intensity_button);
        assertFrames(cmd(14, 2));                     // AUTO normal -> fast
        tap(activity, R.id.auto_intensity_button);
        assertFrames(cmd(14, 0));                     // fast -> soft

        tap(activity, R.id.front_defroster);
        assertFrames(cmd(5, 1));
        tap(activity, R.id.rear_defroster);
        assertFrames(cmd(6, 1));
        tap(activity, R.id.dual_button);
        assertFrames(cmd(15, 0));
        tap(activity, R.id.hvac_master_switch);
        assertFrames(cmd(1, 0));                      // system off

        assertTrue("nothing went through AutoCan's remote buttons", autoCan.drain().isEmpty());

        // Byte-exact against a frame computed by hand: 5A A5 02 3B 08 01 45.
        assertArrayEquals(new byte[]{0x5A, (byte) 0xA5, 0x02, 0x3B, 0x08, 0x01, 0x45},
                cmd(8, 1));
    }

    /** Changes made with the car's own buttons appear without touching the screen. */
    @Test
    public void hardwareButtonChangesShowUpLiveAndWhileClosed() throws Exception {
        enableFullControl();
        FakeAutoCan autoCan = installAutoCan();
        ActivityController<ClimateActivity> controller =
                Robolectric.buildActivity(ClimateActivity.class).setup();
        ClimateActivity activity = controller.get();
        settle();
        waitFor(() -> autoCan.callback != null);
        autoCan.push(psaFrame());
        settle();
        screenshot(activity, "climate_1024x600.png");

        // Driver uses the dashboard: windshield only, A/C MAX, AUTO fast, recirc, 24°, fan 7.
        AIR changed = psaFrame();
        changed.windMode(4);
        changed.ACMax(2);
        changed.autoMode(1);
        changed.setWindIntensity(3);
        changed.cycleMode(1);
        changed.setLeftTemp("24.0℃");
        changed.windLevel(7);
        autoCan.push(changed);
        settle();

        TemperatureBarOverlay driver = activity.findViewById(R.id.driver_temperature);
        assertEquals("24.0°", text(driver, R.id.temperature_text));
        assertEquals(7, litSegments(activity));
        assertTrue(on(activity, R.id.vent_windshield));
        assertFalse(on(activity, R.id.vent_face));
        assertFalse(on(activity, R.id.vent_feet));
        assertTrue(on(activity, R.id.ac_max_button));
        assertTrue(on(activity, R.id.recycle_air_button));
        assertTrue(activity.findViewById(R.id.auto_button).isActivated());
        assertEquals(1f, activity.findViewById(R.id.auto_intensity_button).getAlpha(), 0.001f);
        screenshot(activity, "climate_after_hardware_change.png");

        // Screen closed (app in background): the connection stays and keeps listening.
        controller.pause().stop();
        AIR whileClosed = psaFrame();
        whileClosed.setLeftTemp("19.5℃");
        whileClosed.windMode(1);
        autoCan.push(whileClosed);
        settle();
        controller.restart().resume();
        settle();
        assertEquals("19.5°", text(driver, R.id.temperature_text));
        assertTrue(on(activity, R.id.vent_feet));
        assertFalse(on(activity, R.id.vent_windshield));
        assertTrue(mFrames.isEmpty());
    }

    /** {@link PsaCanBox#pack} must equal AutoCan's PacketManager.packHead_5AA5 exactly. */
    @Test
    public void framingMatchesAutoCanForEveryCommand() {
        for (int f = 1; f <= 16; f++) {
            for (int v = 0; v <= 2; v++) {
                byte[] payload = {2, 59, (byte) f, (byte) v};
                assertArrayEquals("F" + f + " V" + v, autoCanPackHead5AA5(payload, payload.length),
                        PsaCanBox.command(f, v));
            }
        }
        byte[] handshake = {2, 0x24, 20, 0};
        assertArrayEquals(autoCanPackHead5AA5(handshake, 4), PsaCanBox.pack(handshake));
    }

    /** Verbatim logic of com.auto.serialport.PacketManager.packHead_5AA5 (AutoCan). */
    private static byte[] autoCanPackHead5AA5(byte[] data, int len) {
        byte[] realData = new byte[len + 3];
        short checksum = 0;
        realData[0] = 90;
        realData[1] = -91;
        System.arraycopy(data, 0, realData, 2, len);
        for (int i = 2; i <= len + 1; i++) {
            checksum = (short) (realData[i] + checksum);
        }
        realData[len + 2] = (byte) ((checksum & 255) - 1);
        return realData;
    }

    // ── helpers ─────────────────────────────────────────────────────────────

    private static void settle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
    }

    private interface Check {
        boolean ok();
    }

    private static void waitFor(Check check) throws InterruptedException {
        for (int i = 0; i < 100 && !check.ok(); i++) {
            Thread.sleep(20);
            settle();
        }
        assertTrue("timed out", check.ok());
    }

    /** Each tap must arrive as press (0) then release (1); nothing else is sent. */
    private static void assertPresses(FakeAutoCan autoCan, int command, int presses)
            throws InterruptedException {
        Thread.sleep(220L * presses + 400);
        settle();
        List<int[]> got = autoCan.drain();
        StringBuilder seen = new StringBuilder();
        for (int[] c : got) {
            seen.append(c[0]).append('/').append(c[1]).append(' ');
        }
        assertEquals("commands: " + seen, presses * 2, got.size());
        for (int i = 0; i < got.size(); i++) {
            assertEquals("command id: " + seen, command, got.get(i)[0]);
            assertEquals("press/release order: " + seen, i % 2, got.get(i)[1]);
        }
    }

    private static byte[] cmd(int function, int value) {
        return PsaCanBox.command(function, value);
    }

    private static void tap(ClimateActivity a, int id) {
        a.findViewById(id).performClick();
        settle();
    }

    private static boolean on(ClimateActivity a, int id) {
        return a.findViewById(id).isActivated();
    }

    private static String status(ClimateActivity a) {
        return ((TextView) a.findViewById(R.id.status_text)).getText().toString();
    }

    /** Exactly these frames, in this order, reach the CAN box. */
    private void assertFrames(byte[]... expected) throws InterruptedException {
        // Real time: Robolectric's SystemClock only moves when the looper is idled.
        long deadline = System.nanoTime() / 1_000_000 + 220L * expected.length + 1500;
        while (System.nanoTime() / 1_000_000 < deadline) {
            synchronized (mFrames) {
                if (mFrames.size() >= expected.length) {
                    break;
                }
            }
            Thread.sleep(20);
        }
        Thread.sleep(100);
        settle();
        List<byte[]> got;
        synchronized (mFrames) {
            got = new ArrayList<>(mFrames);
            mFrames.clear();
        }
        StringBuilder seen = new StringBuilder();
        for (byte[] f : got) {
            seen.append(hex(f)).append(" | ");
        }
        assertEquals("frames: " + seen, expected.length, got.size());
        for (int i = 0; i < expected.length; i++) {
            assertArrayEquals("frames: " + seen, expected[i], got.get(i));
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim();
    }

    private static void touch(View v, int action) {
        long now = SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(now, now, action, 5f, 5f, 0);
        v.dispatchTouchEvent(e);
        e.recycle();
    }

    private static String text(View parent, int id) {
        return ((TextView) parent.findViewById(id)).getText().toString();
    }

    private static List<FanSpeedBarSegment> segments(ClimateActivity a) {
        ViewGroup container = a.findViewById(R.id.segment_container);
        List<FanSpeedBarSegment> out = new ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            if (container.getChildAt(i) instanceof FanSpeedBarSegment) {
                out.add((FanSpeedBarSegment) container.getChildAt(i));
            }
        }
        return out;
    }

    private static int litSegments(ClimateActivity a) {
        int lit = 0;
        for (FanSpeedBarSegment s : segments(a)) {
            if (s.isTurnedOn()) {
                lit++;
            }
        }
        return lit;
    }

    private static FanSpeedBarSegment segment(ClimateActivity a, int level) {
        return segments(a).get(level - 1);
    }

    private static void screenshot(ClimateActivity a, String name) throws Exception {
        View root = a.getWindow().getDecorView();
        int w = 1024;
        int h = 600;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        File dir = new File(System.getProperty("user.dir"), "build/screens");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }
}
