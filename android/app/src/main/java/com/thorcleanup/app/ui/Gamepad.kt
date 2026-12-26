package com.thorcleanup.app.ui

/**
 * Pure gamepad-mapping (geen Android-framework) zodat deze unit-testbaar is op de JVM.
 * Keycodes zijn de waarden van android.view.KeyEvent (hier hardcoded om de test
 * framework-vrij te houden): DPAD_CENTER=23, ENTER=66, ESCAPE=111,
 * BUTTON_A=96, BUTTON_B=97, BUTTON_X=99, BUTTON_Y=100, BUTTON_L1=102, BUTTON_R1=103.
 */
const val KEY_DPAD_CENTER = 23
const val KEY_ENTER = 66
const val KEY_ESCAPE = 111
const val KEY_BUTTON_A = 96
const val KEY_BUTTON_B = 97
const val KEY_BUTTON_X = 99
const val KEY_BUTTON_Y = 100
const val KEY_BUTTON_L1 = 102
const val KEY_BUTTON_R1 = 103

enum class SchermContext { DASHBOARD, RESULTS, DETAIL, ANALYZER, TRASH, CONFIRM, ONBOARDING, RESULT, SETTINGS, MORE }

enum class GamepadActie { ACTIVATE, BACK, TAB_PREV, TAB_NEXT, CONTEXT_X, CONTEXT_Y, NONE }

fun gamepadActie(keyCode: Int, scherm: SchermContext): GamepadActie = when (keyCode) {
    KEY_BUTTON_A, KEY_ENTER, KEY_DPAD_CENTER -> GamepadActie.ACTIVATE
    KEY_BUTTON_B, KEY_ESCAPE -> GamepadActie.BACK
    KEY_BUTTON_L1 -> if (scherm == SchermContext.CONFIRM || scherm == SchermContext.ONBOARDING) GamepadActie.NONE else GamepadActie.TAB_PREV
    KEY_BUTTON_R1 -> if (scherm == SchermContext.CONFIRM || scherm == SchermContext.ONBOARDING) GamepadActie.NONE else GamepadActie.TAB_NEXT
    KEY_BUTTON_X -> when (scherm) {
        SchermContext.DASHBOARD, SchermContext.RESULTS, SchermContext.DETAIL,
        SchermContext.ANALYZER, SchermContext.TRASH -> GamepadActie.CONTEXT_X
        else -> GamepadActie.NONE
    }
    KEY_BUTTON_Y -> when (scherm) {
        SchermContext.DASHBOARD, SchermContext.RESULTS, SchermContext.DETAIL,
        SchermContext.ANALYZER, SchermContext.TRASH -> GamepadActie.CONTEXT_Y
        else -> GamepadActie.NONE
    }
    else -> GamepadActie.NONE
}

enum class Richting { UP, DOWN, LEFT, RIGHT }

/** Stick → richting met dode zone. Dominante as wint; onder deadzone is null. */
fun stickRichting(x: Float, y: Float, deadzone: Float = 0.55f): Richting? {
    val ax = kotlin.math.abs(x); val ay = kotlin.math.abs(y)
    if (maxOf(ax, ay) < deadzone) return null
    return if (ax >= ay) { if (x > 0f) Richting.RIGHT else Richting.LEFT }
    else { if (y > 0f) Richting.DOWN else Richting.UP }
}
