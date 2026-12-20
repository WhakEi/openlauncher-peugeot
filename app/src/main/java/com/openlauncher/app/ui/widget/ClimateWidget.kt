package com.openlauncher.app.ui.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.openlauncher.climate.core.ClimateController
import com.openlauncher.climate.core.ClimateState

/**
 * Driver-first climate tile. Only the controls used while driving, sized to the
 * cell: driver temperature and fan always; A/C and "open Climate" from 2 cells
 * wide; passenger temperature from 3 cells wide. Everything else lives in the
 * full-screen Climate app, one tap away (tap a temperature or the open button).
 */
@Composable
fun ClimateWidget(
    accent: Color,
    isDayMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    DisposableEffect(Unit) {
        ClimateController.acquire(ctx)
        onDispose { ClimateController.release() }
    }
    val state by ClimateController.state.collectAsState()
    val openFull = { ClimateController.openClimateApp(ctx); Unit }

    val content = if (isDayMode) Color(0xFF111111) else Color.White
    val sub = content.copy(alpha = if (isDayMode) 0.62f else 0.5f)
    // Last-known values are shown dimmer until the car reports again.
    val valueAlpha = if (state.live) 1f else 0.6f

    BoxWithConstraints(modifier.padding(10.dp)) {
        val tier = when {
            maxHeight < 200.dp -> 0
            maxHeight < 320.dp -> 1
            else -> 2
        }
        val buttonHeight = listOf(56.dp, 72.dp, 88.dp)[tier]
        val valueSize = listOf(32.sp, 42.sp, 54.sp)[tier]
        val showActions = maxWidth >= 420.dp
        val showPassenger = maxWidth >= 700.dp

        Column(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepCluster(
                    label = if (showPassenger) "DRIVER" else "TEMP",
                    content = content, sub = sub, accent = accent,
                    buttonHeight = buttonHeight,
                    onDown = { ClimateController.stepLeftTemp(-1) },
                    onUp = { ClimateController.stepLeftTemp(1) },
                    onValueTap = openFull,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    BigValue(state.leftTemp, valueSize, content, valueAlpha)
                }
                StepCluster(
                    label = "FAN",
                    content = content, sub = sub, accent = accent,
                    buttonHeight = buttonHeight,
                    onDown = { ClimateController.stepFan(-1) },
                    onUp = { ClimateController.stepFan(1) },
                    onValueTap = openFull,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    FanBars(state, accent, content, valueAlpha, tier)
                }
                if (showPassenger) {
                    StepCluster(
                        label = "PASSENGER",
                        content = content, sub = sub, accent = accent,
                        buttonHeight = buttonHeight,
                        onDown = { ClimateController.stepRightTemp(-1) },
                        onUp = { ClimateController.stepRightTemp(1) },
                        onValueTap = openFull,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) {
                        BigValue(state.rightTemp, valueSize, content, valueAlpha)
                    }
                }
                if (showActions) {
                    Column(
                        modifier = Modifier.weight(0.8f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ActionTile(
                            icon = Icons.Filled.AcUnit,
                            label = "A/C",
                            active = state.acOn,
                            accent = accent, content = content,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            onClick = { ClimateController.setAc(!state.acOn) }
                        )
                        ActionTile(
                            icon = Icons.Filled.OpenInFull,
                            label = "CLIMATE",
                            active = false,
                            accent = accent, content = content,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            onClick = openFull
                        )
                    }
                }
            }
            StatusLine(state, sub)
        }

        if (!showActions) {
            // Narrow tile: a corner button still reaches the full Climate app.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = openFull),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.OpenInFull, contentDescription = "Open Climate",
                    tint = sub, modifier = Modifier.size(22.dp))
            }
        }
    }
}

/** Label on top, a tappable value in the middle, big − / + along the bottom. */
@Composable
private fun StepCluster(
    label: String,
    content: Color,
    sub: Color,
    accent: Color,
    buttonHeight: Dp,
    onDown: () -> Unit,
    onUp: () -> Unit,
    onValueTap: () -> Unit,
    modifier: Modifier = Modifier,
    value: @Composable () -> Unit
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = sub, fontSize = 12.sp, letterSpacing = 2.sp,
            fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onValueTap),
            contentAlignment = Alignment.Center
        ) { value() }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StepButton(Icons.Filled.Remove, "Lower $label", content, accent, buttonHeight,
                Modifier.weight(1f), onDown)
            StepButton(Icons.Filled.Add, "Raise $label", content, accent, buttonHeight,
                Modifier.weight(1f), onUp)
        }
    }
}

@Composable
private fun BigValue(text: String, size: TextUnit, content: Color, alpha: Float) {
    Text(
        text = text,
        color = content,
        fontSize = size,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-1).sp,
        maxLines = 1,
        modifier = Modifier.alpha(alpha)
    )
}

@Composable
private fun FanBars(state: ClimateState, accent: Color, content: Color, alpha: Float, tier: Int) {
    val max = state.fanMax.coerceIn(1, 12)
    val barWidth = listOf(7.dp, 9.dp, 11.dp)[tier]
    val step = listOf(3.dp, 4.dp, 5.dp)[tier]
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.alpha(alpha)
    ) {
        for (i in 1..max) {
            Box(
                Modifier
                    .width(barWidth)
                    .height(step * (i + 2))
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (i <= state.fan) accent else content.copy(alpha = 0.18f))
            )
        }
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    content: Color,
    accent: Color,
    height: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(content.copy(alpha = 0.09f))
            .border(1.dp, content.copy(alpha = 0.16f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = content,
            modifier = Modifier.size(height * 0.45f))
    }
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    content: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val fg = if (active) bestTextOn(accent) else content
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (active) accent else content.copy(alpha = 0.09f))
            .border(
                if (active) 2.dp else 1.dp,
                if (active) accent else content.copy(alpha = 0.16f),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(26.dp))
            Text(label, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun StatusLine(state: ClimateState, sub: Color) {
    val text = when {
        !state.autoCanPresent -> "car climate service not found"
        !state.connected -> "connecting to the car…"
        !state.live -> "last known · waiting for the car"
        !state.powerOn -> "climate off"
        else -> null
    } ?: return
    Text(
        text = text,
        color = sub,
        fontSize = 11.sp,
        letterSpacing = 1.sp,
        maxLines = 1,
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
    )
}

/** Black or white text, whichever reads better on the accent fill. */
private fun bestTextOn(bg: Color): Color {
    val luminance = 0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue
    return if (luminance > 0.6f) Color(0xFF111111) else Color.White
}
