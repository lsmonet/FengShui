package com.fengshui.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LuopanMathTest {

    @Test
    fun normWrapsNegative() {
        assertEquals(10.0, LuopanMath.norm(-350.0))
        assertEquals(0.0, LuopanMath.norm(360.0))
        assertEquals(359.5, LuopanMath.norm(-0.5))
    }

    @Test
    fun angularDiffAcrossZero() {
        assertEquals(20.0, LuopanMath.angularDiff(350.0, 10.0))
        assertEquals(20.0, LuopanMath.angularDiff(10.0, 350.0))
        assertEquals(180.0, LuopanMath.angularDiff(0.0, 180.0))
        assertEquals(15.0, LuopanMath.angularDiff(7.5, 22.5))
    }

    @Test
    fun opposite() {
        assertEquals(180.0, LuopanMath.opposite(0.0))
        assertEquals(0.0, LuopanMath.opposite(180.0))
        assertEquals(90.0, LuopanMath.opposite(270.0))
        assertEquals(355.0, LuopanMath.opposite(175.0))
    }

    @Test
    fun clockwiseSpan() {
        assertEquals(15.0, LuopanMath.clockwiseSpan(352.5, 7.5))
        assertEquals(0.0, LuopanMath.clockwiseSpan(90.0, 90.0))
        assertEquals(90.0, LuopanMath.clockwiseSpan(270.0, 0.0))
        assertTrue(LuopanMath.clockwiseSpan(0.0, 359.9) > 359.0)
    }
}
