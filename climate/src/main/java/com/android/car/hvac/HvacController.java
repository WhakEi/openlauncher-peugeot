/*
 * Copyright (c) 2016, The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Modified for OpenLauncher: the CarHvacManager (Android Automotive) backend was
 * replaced with the Hiworld/HCN head unit's climate system, reached through
 * com.openlauncher.climate.core.ClimateController (stock AutoCan for state; the
 * CAN box directly for commands when available). The class keeps the role and shape
 * of the original so the AOSP UI controllers work unchanged.
 */
package com.android.car.hvac;

import android.content.Context;

import com.openlauncher.climate.core.ClimateController;
import com.openlauncher.climate.core.ClimateState;

import java.util.ArrayList;
import java.util.List;

/**
 * Bridges the AOSP HVAC UI to the car. All calls and callbacks are on the main thread.
 */
public class HvacController implements ClimateController.Listener {

    /** Receives state changes; only fields that changed are reported. */
    public static abstract class Callback {

        public void onPassengerTemperatureChange(String text, Float value, boolean fahrenheit) {
        }

        public void onDriverTemperatureChange(String text, Float value, boolean fahrenheit) {
        }

        /** Fan level 0..{@link #getFanMax()} (0 = off). */
        public void onFanSpeedChange(int level) {
        }

        public void onAcStateChange(boolean isOn) {
        }

        public void onAcMaxChange(boolean isOn) {
        }

        public void onFrontDefrosterChange(boolean isOn) {
        }

        public void onRearDefrosterChange(boolean isOn) {
        }

        public void onPassengerSeatWarmerChange(int level) {
        }

        public void onDriverSeatWarmerChange(int level) {
        }

        /** Open vents as a bitmask: 1 = feet, 2 = face, 4 = windshield. */
        public void onVentChange(int ventMask) {
        }

        public void onAirCirculationChange(boolean isOn) {
        }

        public void onAutoModeChange(boolean isOn) {
        }

        /** 1 = soft, 2 = normal, 3 = fast (0 = not reported). */
        public void onAutoIntensityChange(int level) {
        }

        public void onHvacPowerChange(boolean isOn) {
        }

        public void onDualChange(boolean isOn) {
        }

        /** Connection health, freshness and whether every function can be set. */
        public void onConnectionChange(boolean connected, boolean live, boolean autoCanPresent,
                boolean fullControl) {
        }
    }

    private final Context mContext;
    private final List<Callback> mCallbacks = new ArrayList<>();
    private ClimateState mState;
    private boolean mStarted;

    public HvacController(Context context) {
        mContext = context.getApplicationContext();
        mState = ClimateController.current();
    }

    /** Connects to the car (the connection then stays for the life of the app). */
    public void start() {
        if (mStarted) {
            return;
        }
        mStarted = true;
        ClimateController.acquire(mContext);
        ClimateController.addListener(this);
    }

    /** Stops updating this screen; the app keeps listening to the car. */
    public void stop() {
        if (!mStarted) {
            return;
        }
        mStarted = false;
        ClimateController.removeListener(this);
        ClimateController.release();
    }

    public void registerCallback(Callback callback) {
        mCallbacks.add(callback);
    }

    public void unregisterCallback(Callback callback) {
        mCallbacks.remove(callback);
    }

    public ClimateState getState() {
        return mState;
    }

    @Override
    public void onClimateState(ClimateState s) {
        ClimateState old = mState;
        mState = s;
        List<Callback> callbacks = new ArrayList<>(mCallbacks);
        boolean powerChanged = isPowerOn(old) != isPowerOn(s);
        for (Callback cb : callbacks) {
            if (old.getConnected() != s.getConnected() || old.getLive() != s.getLive()
                    || old.getAutoCanPresent() != s.getAutoCanPresent()
                    || old.getFullControl() != s.getFullControl()) {
                cb.onConnectionChange(s.getConnected(), s.getLive(), s.getAutoCanPresent(),
                        s.getFullControl());
            }
            if (powerChanged) {
                cb.onHvacPowerChange(isPowerOn(s));
            }
            if (!old.getLeftTempRaw().equals(s.getLeftTempRaw())) {
                cb.onDriverTemperatureChange(s.getLeftTemp(), s.getLeftTempValue(),
                        s.getUsesFahrenheit());
            }
            if (!old.getRightTempRaw().equals(s.getRightTempRaw())) {
                cb.onPassengerTemperatureChange(s.getRightTemp(), s.getRightTempValue(),
                        s.getUsesFahrenheit());
            }
            if (old.getFan() != s.getFan() || old.getFanMax() != s.getFanMax()) {
                cb.onFanSpeedChange(s.getFan());
            }
            if (old.getAcOn() != s.getAcOn()) {
                cb.onAcStateChange(s.getAcOn());
            }
            if (old.getAcMax() != s.getAcMax()) {
                cb.onAcMaxChange(s.getAcMax());
            }
            if (old.getFrontDefrost() != s.getFrontDefrost()) {
                cb.onFrontDefrosterChange(s.getFrontDefrost());
            }
            if (old.getRearDefrost() != s.getRearDefrost()) {
                cb.onRearDefrosterChange(s.getRearDefrost());
            }
            if (old.getRecirc() != s.getRecirc()) {
                cb.onAirCirculationChange(s.getRecirc());
            }
            if (old.getAuto() != s.getAuto()) {
                cb.onAutoModeChange(s.getAuto());
            }
            if (old.getAutoIntensity() != s.getAutoIntensity()) {
                cb.onAutoIntensityChange(s.getAutoIntensity());
            }
            if (old.getDual() != s.getDual()) {
                cb.onDualChange(s.getDual());
            }
            if (old.getWindMode() != s.getWindMode()) {
                cb.onVentChange(s.getWindMode());
            }
            if (old.getLeftSeatHeat() != s.getLeftSeatHeat()) {
                cb.onDriverSeatWarmerChange(s.getLeftSeatHeat());
            }
            if (old.getRightSeatHeat() != s.getRightSeatHeat()) {
                cb.onPassengerSeatWarmerChange(s.getRightSeatHeat());
            }
        }
    }

    /**
     * Without a fresh report we don't actually know the power state, so last-known
     * values stay visible instead of a misleading "OFF".
     */
    private static boolean isPowerOn(ClimateState s) {
        return s.getPowerOn() || !s.getLive();
    }

    public boolean hasFullControl() {
        return mState.getFullControl();
    }

    // ── Temperature ────────────────────────────────────────────────────────

    public boolean isDriverTemperatureControlAvailable() {
        return mState.getAutoCanPresent();
    }

    public boolean isPassengerTemperatureControlAvailable() {
        return mState.getAutoCanPresent();
    }

    /** One car step per unit of delta (0.5° on PSA); positive = warmer. */
    public void stepDriverTemperature(int delta) {
        ClimateController.stepLeftTemp(delta);
    }

    public void stepPassengerTemperature(int delta) {
        ClimateController.stepRightTemp(delta);
    }

    // ── Fan ────────────────────────────────────────────────────────────────

    public int getFanSpeed() {
        return mState.getFan();
    }

    public int getFanMax() {
        return mState.getFanMax();
    }

    /** Sets the fan to an absolute level using the car's fan up/down steps. */
    public void setFanSpeed(int level) {
        ClimateController.setFanLevel(level);
    }

    // ── Switches ───────────────────────────────────────────────────────────

    public boolean getAcState() {
        return mState.getAcOn();
    }

    public void setAcState(boolean state) {
        ClimateController.setAc(state);
    }

    public boolean getAcMaxState() {
        return mState.getAcMax();
    }

    /** Needs full control; otherwise opens the stock climate page. */
    public void setAcMax(boolean state) {
        if (!ClimateController.setAcMax(state)) {
            openStockClimatePage();
        }
    }

    public boolean getFrontDefrosterState() {
        return mState.getFrontDefrost();
    }

    public void setFrontDefrosterState(boolean state) {
        ClimateController.setFrontDefrost(state);
    }

    public boolean getRearDefrosterState() {
        return mState.getRearDefrost();
    }

    public void setRearDefrosterState(boolean state) {
        ClimateController.setRearDefrost(state);
    }

    public boolean getAirCirculationState() {
        return mState.getRecirc();
    }

    public void setAirCirculation(boolean state) {
        ClimateController.setRecirc(state);
    }

    public boolean getAutoModeState() {
        return mState.getAuto();
    }

    public void setAutoMode(boolean state) {
        ClimateController.setAuto(state);
    }

    public int getAutoIntensity() {
        return mState.getAutoIntensity();
    }

    /** 1 = soft .. 3 = fast. Needs full control; otherwise opens the stock page. */
    public void setAutoIntensity(int level) {
        if (!ClimateController.setAutoIntensity(level)) {
            openStockClimatePage();
        }
    }

    public boolean getDualState() {
        return mState.getDual();
    }

    public void setDualState(boolean state) {
        ClimateController.setDual(state);
    }

    public boolean getHvacPowerState() {
        return isPowerOn(mState);
    }

    public void setHvacPowerState(boolean state) {
        ClimateController.setPower(state);
    }

    // ── Vents ──────────────────────────────────────────────────────────────

    public int getVentMask() {
        return mState.getWindMode();
    }

    /**
     * Opens or closes one vent ({@link ClimateState#VENT_WINDSHIELD} etc.). Needs full
     * control; otherwise opens the stock climate page and returns false.
     */
    public boolean setVent(int vent, boolean open) {
        if (ClimateController.setVent(vent, open)) {
            return true;
        }
        openStockClimatePage();
        return false;
    }

    /** AutoCan's own climate page, opened directly without its menu. */
    public boolean openStockClimatePage() {
        return ClimateController.openStockClimatePanel(mContext);
    }

    // ── Seat warmers (not present on PSA_W22; kept for other cars) ─────────

    public void setDriverSeatWarmerLevel(int level) {
        if (level != mState.getLeftSeatHeat()) {
            ClimateController.press(ClimateController.CMD_LEFT_SEAT_HEAT);
        }
    }

    public void setPassengerSeatWarmerLevel(int level) {
        if (level != mState.getRightSeatHeat()) {
            ClimateController.press(ClimateController.CMD_RIGHT_SEAT_HEAT);
        }
    }
}
