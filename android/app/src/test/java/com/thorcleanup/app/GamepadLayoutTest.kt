package com.thorcleanup.app

import com.thorcleanup.app.ui.BreedteKlasse
import com.thorcleanup.app.ui.GamepadActie
import com.thorcleanup.app.ui.KEY_BUTTON_A
import com.thorcleanup.app.ui.KEY_BUTTON_B
import com.thorcleanup.app.ui.KEY_BUTTON_L1
import com.thorcleanup.app.ui.KEY_BUTTON_R1
import com.thorcleanup.app.ui.KEY_BUTTON_X
import com.thorcleanup.app.ui.KEY_BUTTON_Y
import com.thorcleanup.app.ui.KEY_DPAD_CENTER
import com.thorcleanup.app.ui.KEY_ENTER
import com.thorcleanup.app.ui.KEY_ESCAPE
import com.thorcleanup.app.ui.Richting
import com.thorcleanup.app.ui.SchermContext
import com.thorcleanup.app.ui.breedteKlasse
import com.thorcleanup.app.ui.contentBreedteDp
import com.thorcleanup.app.ui.gamepadActie
import com.thorcleanup.app.ui.stickRichting
import com.thorcleanup.app.ui.tweePanelen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamepadLayoutTest {

    @Test fun breedteKlassen() {
        assertEquals(BreedteKlasse.COMPACT, breedteKlasse(360))
        assertEquals(BreedteKlasse.COMPACT, breedteKlasse(538)) // Thor-onder
        assertEquals(BreedteKlasse.MEDIUM, breedteKlasse(600))
        assertEquals(BreedteKlasse.MEDIUM, breedteKlasse(833)) // Thor-boven
        assertEquals(BreedteKlasse.EXPANDED, breedteKlasse(840))
        assertEquals(BreedteKlasse.EXPANDED, breedteKlasse(900))
    }

    @Test fun contentBreedteNaRail() {
        assertEquals(360, contentBreedteDp(360))
        assertEquals(753, contentBreedteDp(833))
        assertEquals(538, contentBreedteDp(538))
    }

    @Test fun tweePanelenRegel() {
        assertTrue(tweePanelen(833, 1f))
        assertTrue(tweePanelen(900, 1.2f))
        assertFalse(tweePanelen(538, 1f))
        assertFalse(tweePanelen(360, 1f))
        assertFalse(tweePanelen(833, 1.5f))
        assertFalse(tweePanelen(833, 1.6f))
        assertTrue(tweePanelen(640, 1f)) // content 560 -> precies grens wel true
        assertFalse(tweePanelen(639, 1f)) // content 559
    }

    @Test fun buttonABasis() {
        assertEquals(GamepadActie.ACTIVATE, gamepadActie(KEY_BUTTON_A, SchermContext.DASHBOARD))
        assertEquals(GamepadActie.ACTIVATE, gamepadActie(KEY_ENTER, SchermContext.RESULTS))
        assertEquals(GamepadActie.ACTIVATE, gamepadActie(KEY_DPAD_CENTER, SchermContext.TRASH))
        assertEquals(GamepadActie.BACK, gamepadActie(KEY_BUTTON_B, SchermContext.DETAIL))
        assertEquals(GamepadActie.BACK, gamepadActie(KEY_ESCAPE, SchermContext.RESULTS))
    }

    @Test fun lRtabsBehalveConfirmOnboarding() {
        assertEquals(GamepadActie.TAB_PREV, gamepadActie(KEY_BUTTON_L1, SchermContext.DASHBOARD))
        assertEquals(GamepadActie.TAB_NEXT, gamepadActie(KEY_BUTTON_R1, SchermContext.RESULTS))
        assertEquals(GamepadActie.NONE, gamepadActie(KEY_BUTTON_L1, SchermContext.CONFIRM))
        assertEquals(GamepadActie.NONE, gamepadActie(KEY_BUTTON_R1, SchermContext.CONFIRM))
        assertEquals(GamepadActie.NONE, gamepadActie(KEY_BUTTON_L1, SchermContext.ONBOARDING))
        assertEquals(GamepadActie.NONE, gamepadActie(KEY_BUTTON_R1, SchermContext.ONBOARDING))
    }

    @Test fun xyPerScherm() {
        for (ctx in listOf(SchermContext.DASHBOARD, SchermContext.RESULTS, SchermContext.DETAIL, SchermContext.ANALYZER, SchermContext.TRASH)) {
            assertEquals(GamepadActie.CONTEXT_X, gamepadActie(KEY_BUTTON_X, ctx))
            assertEquals(GamepadActie.CONTEXT_Y, gamepadActie(KEY_BUTTON_Y, ctx))
        }
        for (ctx in listOf(SchermContext.CONFIRM, SchermContext.ONBOARDING, SchermContext.RESULT, SchermContext.SETTINGS, SchermContext.MORE)) {
            assertEquals(GamepadActie.NONE, gamepadActie(KEY_BUTTON_X, ctx))
            assertEquals(GamepadActie.NONE, gamepadActie(KEY_BUTTON_Y, ctx))
        }
    }

    @Test fun onbekendeCodeIsNone() {
        assertEquals(GamepadActie.NONE, gamepadActie(9999, SchermContext.DASHBOARD))
    }

    @Test fun stickDeadzone() {
        assertNull(stickRichting(0f, 0f))
        assertNull(stickRichting(0.3f, 0.2f))
        assertNull(stickRichting(0.54f, 0f))
        assertEquals(Richting.RIGHT, stickRichting(0.8f, 0.1f))
        assertEquals(Richting.LEFT, stickRichting(-0.9f, 0f))
        assertEquals(Richting.DOWN, stickRichting(0.1f, 0.7f))
        assertEquals(Richting.UP, stickRichting(0f, -0.8f))
        assertEquals(Richting.RIGHT, stickRichting(0.56f, 0f))
        // dominante as wint
        assertEquals(Richting.UP, stickRichting(0.6f, -0.9f))
        // eigen deadzone
        assertEquals(Richting.RIGHT, stickRichting(0.3f, 0f, deadzone = 0.25f))
    }
}
