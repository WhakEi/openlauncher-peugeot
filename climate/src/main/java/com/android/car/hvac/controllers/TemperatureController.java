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
 * Modified for OpenLauncher: shows the set-point exactly as the car reports it and
 * sends one car step per tap instead of an absolute temperature.
 */
package com.android.car.hvac.controllers;

import com.android.car.hvac.HvacController;
import com.android.car.hvac.ui.TemperatureBarOverlay;
import com.openlauncher.climate.core.ClimateState;

/**
 * Wires the driver and passenger temperature bars to the {@link HvacController}.
 */
public class TemperatureController {
    private final TemperatureBarOverlay mDriverTempBar;
    private final TemperatureBarOverlay mPassengerTempBar;
    private final HvacController mHvacController;

    public TemperatureController(TemperatureBarOverlay driverTemperatureBar,
            TemperatureBarOverlay passengerTemperatureBar, HvacController controller) {
        mDriverTempBar = driverTemperatureBar;
        mPassengerTempBar = passengerTemperatureBar;
        mHvacController = controller;
        mHvacController.registerCallback(mCallback);

        mDriverTempBar.setTemperatureChangeListener(mHvacController::stepDriverTemperature);
        mPassengerTempBar.setTemperatureChangeListener(mHvacController::stepPassengerTemperature);

        ClimateState s = mHvacController.getState();
        mDriverTempBar.setTemperatureDisplay(s.getLeftTemp(), s.getLeftTempValue(),
                s.getUsesFahrenheit());
        mPassengerTempBar.setTemperatureDisplay(s.getRightTemp(), s.getRightTempValue(),
                s.getUsesFahrenheit());
        boolean on = mHvacController.getHvacPowerState();
        mDriverTempBar.setAvailable(on);
        mPassengerTempBar.setAvailable(on);
    }

    private final HvacController.Callback mCallback = new HvacController.Callback() {
        @Override
        public void onDriverTemperatureChange(String text, Float value, boolean fahrenheit) {
            mDriverTempBar.setTemperatureDisplay(text, value, fahrenheit);
        }

        @Override
        public void onPassengerTemperatureChange(String text, Float value, boolean fahrenheit) {
            mPassengerTempBar.setTemperatureDisplay(text, value, fahrenheit);
        }

        @Override
        public void onHvacPowerChange(boolean isOn) {
            mDriverTempBar.setAvailable(isOn);
            mPassengerTempBar.setAvailable(isOn);
        }
    };
}
