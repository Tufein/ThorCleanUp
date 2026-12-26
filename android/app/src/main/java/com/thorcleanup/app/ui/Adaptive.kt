package com.thorcleanup.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Gemeten windowbreedte in dp via LocalConfiguration (geen toestelmodel-check). */
@Composable
fun windowWidthDp(): Int = LocalConfiguration.current.screenWidthDp

@Composable
fun windowHeightDp(): Int = LocalConfiguration.current.screenHeightDp

/**
 * Zichtbare focusring voor D-pad/gamepad: 3dp-outline + lichte schaal (spring),
 * zonder schaal-animatie bij reduce-motion. Op gele CTA ([darkOutline]) donkere rand.
 */
@Composable
fun Modifier.thorFocusRing(onHero: Boolean = false, darkOutline: Boolean = false): Modifier {
    var focused by remember { mutableStateOf(false) }
    val reduce = rememberReduceMotion()
    val borderColor = when {
        darkOutline -> Color(0xFF17233B)
        onHero -> AccentYellow
        else -> MaterialTheme.colorScheme.primary
    }
    val scale by animateFloatAsState(
        targetValue = if (focused && !reduce) 1.02f else 1f,
        animationSpec = if (reduce) androidx.compose.animation.core.tween(0) else ThorMotion.spring,
        label = "thorFocusScale",
    )
    return this
        .onFocusChanged { focused = it.hasFocus }
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .border(if (focused) 3.dp else 0.dp, borderColor, MaterialTheme.shapes.medium)
}

/**
 * Activeer-wrapper voor CUSTOM klikbare kaarten/rijen (Surface+clickable zonder
 * eigen Button-semantiek). Native Button/Checkbox/Switch/radio NIET hiermee wrappen:
 * die verwerken Enter al zelf en zouden dubbel activeren.
 */
@Composable
fun Modifier.thorGamepadActivate(onActivate: () -> Unit): Modifier {
    var lastActMs by remember { mutableStateOf(0L) }
    return onPreviewKeyEvent { ev ->
        val k = ev.key
        val code = k.nativeKeyCode
        val now = System.currentTimeMillis()
        if (ev.type == KeyEventType.KeyDown &&
            (k == Key.Enter || k == Key.NumPadEnter || k == Key.DirectionCenter || code == KEY_BUTTON_A)
        ) {
            // Repeat-onderdrukking (Compose-KeyEvent meldt repeatCount niet overal): zelfde toets <300ms negeren.
            if (now - lastActMs < 300L) true else { lastActMs = now; onActivate(); true }
        } else false
    }
}

/** Focus-change helper: rapporteert hasFocus (zelf of kind) aan [cb]. */
fun Modifier.onFocusChangedCompat(cb: (Boolean) -> Unit): Modifier =
    onFocusChanged { cb(it.hasFocus) }

@Composable
fun Modifier.focusGroupCompat(): Modifier = focusGroup()

/** TalkBack/touch-exploration aan? Dan gamepad-capturing + initiële focus uit (systeem-a11y neemt over). */
@Composable
fun touchExplorationEnabled(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching {
            val mgr = ctx.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as? android.view.accessibility.AccessibilityManager
            mgr?.isTouchExplorationEnabled == true
        }.getOrDefault(false)
    }
}
