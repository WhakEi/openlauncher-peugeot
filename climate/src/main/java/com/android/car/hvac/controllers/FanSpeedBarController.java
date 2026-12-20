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
 * Modified for OpenLauncher: fan levels come from the car (0 = off, 1..max-1 =
 * segments, max = MAX; PSA reports max 8) instead of fixed constants.
 */
package com.android.car.hvac.controllers;

import android.util.Log;

import com.android.car.hvac.HvacController;
import com.android.car.hvac.ui.FanSpeedBar;

/**
 * Controller for the fan speed bar to adjust fan speed.
 */
public class FanSpeedBarController {
    private final static String TAG = "FanSpeedBarCtrl";

    private final FanSpeedBar mFanSpeedBar;
    private final HvacController mHvacController;

    public FanSpeedBarController(FanSpeedBar speedBar, HvacController controller) {
        mFanSpeedBar = speedBar;
        mHvacController = controller;
        mFanSpeedBar.setFanspeedButtonClickListener(mClickListener);
        mHvacController.registerCallback(mCallback);
        handleFanSpeedUpdate(mHvacController.getFanSpeed(), false /* animateUpdate */);
    }

    private void handleFanSpeedUpdate(int level, boolean animateUpdate) {
        if (Log.isLoggable(TAG, Log.DEBUG)) {
            Log.d(TAG, "Fan speed bar being set to level: " + level);
        }
        int max = mHvacController.getFanMax();
        if (level <= 0) {
            mFanSpeedBar.setOff();
        } else if (level >= max) {
            mFanSpeedBar.setMax();
        } else if (animateUpdate) {
            mFanSpeedBar.animateToSpeedSegment(level);
        } else {
            mFanSpeedBar.setSpeedSegment(level);
        }
    }

    private final FanSpeedBar.FanSpeedButtonClickListener mClickListener
            = new FanSpeedBar.FanSpeedButtonClickListener() {
        @Override
        public void onMaxButtonClicked() {
            mHvacController.setFanSpeed(mHvacController.getFanMax());
        }

        @Override
        public void onOffButtonClicked() {
            mHvacController.setFanSpeed(0);
        }

        @Override
        public void onFanSpeedSegmentClicked(int level) {
            mHvacController.setFanSpeed(level);
        }
    };

    private final HvacController.Callback mCallback = new HvacController.Callback() {
        @Override
        public void onFanSpeedChange(int level) {
            handleFanSpeedUpdate(level, true /* animateUpdate */);
        }
    };
}
