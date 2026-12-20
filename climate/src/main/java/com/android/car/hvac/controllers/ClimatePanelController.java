/*
 * Copyright (C) 2016 The Android Open Source Project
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
 *
 * Derived for OpenLauncher from the AOSP HvacPanelController: the overlay's
 * collapse/expand state machine and window handling are gone; the panel is always
 * fully open inside a normal Activity. Adds the PSA functions (three independent
 * vents, A/C MAX, AUTO intensity, DUAL). Button wiring follows the original.
 */
package com.android.car.hvac.controllers;

import android.content.res.Resources;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.android.car.hvac.HvacController;
import com.android.car.hvac.R;
import com.android.car.hvac.ui.FanSpeedBar;
import com.android.car.hvac.ui.TemperatureBarOverlay;
import com.android.car.hvac.ui.ToggleButton;
import com.openlauncher.climate.core.ClimateState;

/**
 * Wires every control of the full-screen climate panel to the {@link HvacController}.
 */
public class ClimatePanelController {
    private static final float DIMMED_ALPHA = 0.55f;
    private static final float UNAVAILABLE_ALPHA = 0.4f;

    private final HvacController mHvacController;
    private final ToggleButton mAcButton;
    private final ToggleButton mAcMaxButton;
    private final ToggleButton mRecycleAirButton;
    private final ToggleButton mFrontDefrosterButton;
    private final ToggleButton mRearDefrosterButton;
    private final ToggleButton mHvacPowerSwitch;
    private final ToggleButton mDualButton;
    private final ToggleButton mVentWindshield;
    private final ToggleButton mVentFace;
    private final ToggleButton mVentFeet;
    private final ImageView mAutoButton;
    private final ImageView mAutoIntensityButton;
    private final View mTopRow;
    private final TextView mStatus;

    // Kept as fields so their callbacks stay registered for the panel's lifetime.
    private final FanSpeedBarController mFanSpeedBarController;
    private final TemperatureController mTemperatureController;

    public ClimatePanelController(View root, TemperatureBarOverlay driverTemperatureBar,
            TemperatureBarOverlay passengerTemperatureBar, TextView status,
            HvacController controller) {
        mHvacController = controller;
        mStatus = status;
        Resources res = root.getResources();

        // Always fully open: show what the old overlay faded in.
        mTopRow = root.findViewById(R.id.top_row);
        View bottomRow = root.findViewById(R.id.bottom_row);
        mTopRow.setAlpha(1f);
        bottomRow.setAlpha(1f);
        bottomRow.setTranslationY(0f);
        root.findViewById(R.id.fan_control_bg).setAlpha(1f);

        // Not reported by the PSA_W22 decoder.
        root.findViewById(R.id.left_seat_heater).setVisibility(View.GONE);
        root.findViewById(R.id.right_seat_heater).setVisibility(View.GONE);

        mAcButton = toggle(root, R.id.ac_button, res, R.drawable.ic_ac_on, R.drawable.ic_ac_off);
        mAcMaxButton = toggle(root, R.id.ac_max_button, res,
                R.drawable.ic_ac_max_on, R.drawable.ic_ac_max_off);
        mRecycleAirButton = toggle(root, R.id.recycle_air_button, res,
                R.drawable.ic_recycle_air_on, R.drawable.ic_recycle_air_off);
        mFrontDefrosterButton = toggle(root, R.id.front_defroster, res,
                R.drawable.ic_front_defroster_on, R.drawable.ic_front_defroster_off);
        mRearDefrosterButton = toggle(root, R.id.rear_defroster, res,
                R.drawable.ic_rear_defroster_on, R.drawable.ic_rear_defroster_off);
        mHvacPowerSwitch = toggle(root, R.id.hvac_master_switch, res,
                R.drawable.ic_power_on, R.drawable.ic_power_off);
        mDualButton = toggle(root, R.id.dual_button, res, R.drawable.ic_dual_on,
                R.drawable.ic_dual_off);
        mVentWindshield = toggle(root, R.id.vent_windshield, res,
                R.drawable.ic_vent_windshield_on, R.drawable.ic_vent_windshield_off);
        mVentFace = toggle(root, R.id.vent_face, res,
                R.drawable.ic_fan_direction_1_on, R.drawable.ic_fan_direction_1_off);
        mVentFeet = toggle(root, R.id.vent_feet, res,
                R.drawable.ic_fan_direction_3_on, R.drawable.ic_fan_direction_3_off);
        mAutoButton = root.findViewById(R.id.auto_button);
        mAutoIntensityButton = root.findViewById(R.id.auto_intensity_button);

        mAcButton.setToggleListener(mHvacController::setAcState);
        mAcMaxButton.setToggleListener(on -> {
            mHvacController.setAcMax(on);
            if (!hasFull()) {
                // The stock page opened instead; put the button back to the car's state.
                resyncLater();
            }
        });
        mRecycleAirButton.setToggleListener(mHvacController::setAirCirculation);
        mFrontDefrosterButton.setToggleListener(mHvacController::setFrontDefrosterState);
        mRearDefrosterButton.setToggleListener(mHvacController::setRearDefrosterState);
        mHvacPowerSwitch.setToggleListener(mHvacController::setHvacPowerState);
        mDualButton.setToggleListener(mHvacController::setDualState);
        mVentWindshield.setToggleListener(on -> setVent(ClimateState.VENT_WINDSHIELD, on));
        mVentFace.setToggleListener(on -> setVent(ClimateState.VENT_FACE, on));
        mVentFeet.setToggleListener(on -> setVent(ClimateState.VENT_FEET, on));
        mAutoButton.setOnClickListener(v -> {
            boolean wanted = !mHvacController.getAutoModeState();
            showAuto(wanted);
            mHvacController.setAutoMode(wanted);
        });
        mAutoIntensityButton.setOnClickListener(v -> {
            int level = mHvacController.getAutoIntensity();
            int next = level >= ClimateState.AUTO_FAST || level < ClimateState.AUTO_SOFT
                    ? ClimateState.AUTO_SOFT : level + 1;
            mHvacController.setAutoIntensity(next);
        });

        mFanSpeedBarController = new FanSpeedBarController(
                (FanSpeedBar) root.findViewById(R.id.fan_speed_bar), mHvacController);
        mTemperatureController = new TemperatureController(driverTemperatureBar,
                passengerTemperatureBar, mHvacController);

        mHvacController.registerCallback(mCallbacks);
        syncAll();
    }

    private static ToggleButton toggle(View root, int id, Resources res, int on, int off) {
        ToggleButton button = root.findViewById(id);
        button.setToggleIcons(res.getDrawable(on), res.getDrawable(off));
        return button;
    }

    private boolean hasFull() {
        return mHvacController.hasFullControl();
    }

    /** Re-shows the car's state after the toggle that was just tapped updates itself. */
    private void resyncLater() {
        mTopRow.post(this::syncAll);
    }

    private void setVent(int vent, boolean open) {
        if (!mHvacController.setVent(vent, open)) {
            // Stock page opened instead; show the car's real vents again.
            resyncLater();
        }
    }

    /** Pushes the current state into every control. */
    private void syncAll() {
        mAcButton.setIsOn(mHvacController.getAcState());
        mAcMaxButton.setIsOn(mHvacController.getAcMaxState());
        mRecycleAirButton.setIsOn(mHvacController.getAirCirculationState());
        mFrontDefrosterButton.setIsOn(mHvacController.getFrontDefrosterState());
        mRearDefrosterButton.setIsOn(mHvacController.getRearDefrosterState());
        mDualButton.setIsOn(mHvacController.getDualState());
        showVents(mHvacController.getVentMask());
        showAuto(mHvacController.getAutoModeState());
        showPower(mHvacController.getHvacPowerState());
        ClimateState s = mHvacController.getState();
        showStatus(s.getConnected(), s.getLive(), s.getAutoCanPresent(), s.getFullControl());
    }

    private void showVents(int mask) {
        mVentWindshield.setIsOn((mask & ClimateState.VENT_WINDSHIELD) != 0);
        mVentFace.setIsOn((mask & ClimateState.VENT_FACE) != 0);
        mVentFeet.setIsOn((mask & ClimateState.VENT_FEET) != 0);
    }

    private void showAuto(boolean on) {
        mAutoButton.setImageResource(on ? R.drawable.ic_auto_on : R.drawable.ic_auto_off);
        mAutoButton.setActivated(on);
        showAutoIntensity(mHvacController.getAutoIntensity(), on);
    }

    private void showAutoIntensity(int level, boolean autoOn) {
        int icon;
        switch (level) {
            case ClimateState.AUTO_SOFT:
                icon = R.drawable.ic_auto_intensity_1;
                break;
            case ClimateState.AUTO_FAST:
                icon = R.drawable.ic_auto_intensity_3;
                break;
            default:
                icon = R.drawable.ic_auto_intensity_2;
                break;
        }
        mAutoIntensityButton.setImageResource(icon);
        // Only meaningful in AUTO; stays tappable either way.
        mAutoIntensityButton.setAlpha(autoOn ? 1f : UNAVAILABLE_ALPHA);
    }

    private void showPower(boolean on) {
        mHvacPowerSwitch.setIsOn(on);
        // Everything stays tappable (the car may switch itself back on); just dim.
        mTopRow.setAlpha(on ? 1f : DIMMED_ALPHA);
    }

    private void showStatus(boolean connected, boolean live, boolean autoCanPresent,
            boolean fullControl) {
        if (mStatus == null) {
            return;
        }
        int text;
        if (!autoCanPresent) {
            text = R.string.status_no_autocan;
        } else if (!connected) {
            text = R.string.status_connecting;
        } else if (!live) {
            text = R.string.status_last_known;
        } else {
            text = fullControl ? R.string.status_live : R.string.status_live_basic;
        }
        mStatus.setText(text);
    }

    private final HvacController.Callback mCallbacks = new HvacController.Callback() {
        @Override
        public void onAirCirculationChange(boolean isOn) {
            mRecycleAirButton.setIsOn(isOn);
        }

        @Override
        public void onFrontDefrosterChange(boolean isOn) {
            mFrontDefrosterButton.setIsOn(isOn);
        }

        @Override
        public void onRearDefrosterChange(boolean isOn) {
            mRearDefrosterButton.setIsOn(isOn);
        }

        @Override
        public void onAcStateChange(boolean isOn) {
            mAcButton.setIsOn(isOn);
        }

        @Override
        public void onAcMaxChange(boolean isOn) {
            mAcMaxButton.setIsOn(isOn);
        }

        @Override
        public void onAutoModeChange(boolean isOn) {
            showAuto(isOn);
        }

        @Override
        public void onAutoIntensityChange(int level) {
            showAutoIntensity(level, mHvacController.getAutoModeState());
        }

        @Override
        public void onDualChange(boolean isOn) {
            mDualButton.setIsOn(isOn);
        }

        @Override
        public void onVentChange(int ventMask) {
            showVents(ventMask);
        }

        @Override
        public void onHvacPowerChange(boolean isOn) {
            showPower(isOn);
        }

        @Override
        public void onConnectionChange(boolean connected, boolean live, boolean autoCanPresent,
                boolean fullControl) {
            showStatus(connected, live, autoCanPresent, fullControl);
        }
    };
}
