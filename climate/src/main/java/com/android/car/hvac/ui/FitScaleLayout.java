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
package com.android.car.hvac.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

/**
 * Lays its child out at the child's natural (designed) size, then scales it
 * uniformly to fit and centres it. The AOSP climate panel is designed in fixed dp;
 * this keeps its proportions on any head-unit resolution or density. Touch events
 * are mapped through the scale by the framework, so targets stay where they draw.
 */
public class FitScaleLayout extends FrameLayout {
    /** Don't blow the panel up past this on very large screens. */
    private static final float MAX_SCALE = 1.4f;

    public FitScaleLayout(Context context) {
        super(context);
    }

    public FitScaleLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public FitScaleLayout(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int natural = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() != GONE) {
                child.measure(natural, natural);
            }
        }
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec),
                MeasureSpec.getSize(heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int width = right - left;
        int height = bottom - top;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) {
                continue;
            }
            int cw = child.getMeasuredWidth();
            int ch = child.getMeasuredHeight();
            child.layout(0, 0, cw, ch);
            if (cw == 0 || ch == 0) {
                continue;
            }
            float scale = Math.min(MAX_SCALE, Math.min((float) width / cw, (float) height / ch));
            child.setPivotX(0f);
            child.setPivotY(0f);
            child.setScaleX(scale);
            child.setScaleY(scale);
            child.setTranslationX((width - cw * scale) / 2f);
            child.setTranslationY((height - ch * scale) / 2f);
        }
    }
}
