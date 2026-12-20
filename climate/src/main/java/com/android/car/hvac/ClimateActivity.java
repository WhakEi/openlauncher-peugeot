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
 *
 * Replaces the AOSP HvacUiService (a system overlay that needs platform signing)
 * with a normal full-screen Activity hosting the same panel, always fully open.
 */
package com.android.car.hvac;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;

import com.android.car.hvac.controllers.ClimatePanelController;
import com.android.car.hvac.ui.TemperatureBarOverlay;

/**
 * Full-screen, driver-first climate panel: every control on one screen, no menus.
 */
public class ClimateActivity extends Activity {
    private HvacController mHvacController;
    private ClimatePanelController mPanelController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_climate);

        TemperatureBarOverlay driver = findViewById(R.id.driver_temperature);
        TemperatureBarOverlay passenger = findViewById(R.id.passenger_temperature);
        driver.setAlwaysExpanded();
        passenger.setAlwaysExpanded();

        findViewById(R.id.close_climate).setOnClickListener(v -> finish());

        mHvacController = new HvacController(this);
        mPanelController = new ClimatePanelController(findViewById(R.id.hvac_panel_root),
                driver, passenger, findViewById(R.id.status_text), mHvacController);
    }

    @Override
    protected void onStart() {
        super.onStart();
        mHvacController.start();
    }

    @Override
    protected void onStop() {
        mHvacController.stop();
        super.onStop();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // Hide the status bar for the most room; leave the unit's nav bar alone.
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        }
    }
}
