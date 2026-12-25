package com.thorcleanup.app.update
import org.junit.Assert.*
import org.junit.Test
class VersionCompareTest2 {
    @Test fun cases() {
        assertFalse(vergelijkVersies("1.2.0", "1.2.0"))
        assertTrue(vergelijkVersies("v1.2.1", "1.2.0"))
        assertTrue(vergelijkVersies("v2.0.0", "1.9.9"))
        assertFalse(vergelijkVersies("v1.2", "1.2.0"))
        assertFalse(vergelijkVersies("garbage", "1.2.0"))
    }
}
