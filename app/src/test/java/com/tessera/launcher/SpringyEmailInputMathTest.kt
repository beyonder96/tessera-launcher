package com.tessera.launcher

import com.tessera.launcher.ui.components.SpringyInputMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SpringyEmailInputMathTest {

    @Test
    fun `computeTextDiff tracks single insert, mid paste, backspace, and replacement`() {
        val append = SpringyInputMath.computeTextDiff("abc", "abcd")
        assertEquals(3, append.removedStart)
        assertEquals(3, append.removedEndExclusive)
        assertEquals("d", append.insertedText)

        val midPaste = SpringyInputMath.computeTextDiff("ac", "axyzc")
        assertEquals(1, midPaste.removedStart)
        assertEquals(1, midPaste.removedEndExclusive)
        assertEquals("xyz", midPaste.insertedText)

        val backspace = SpringyInputMath.computeTextDiff("hello", "helo")
        assertEquals(3, backspace.removedStart)
        assertEquals(4, backspace.removedEndExclusive)
        assertEquals("", backspace.insertedText)

        val replace = SpringyInputMath.computeTextDiff("user@old.com", "user@new.com")
        assertEquals(5, replace.removedStart)
        assertEquals(8, replace.removedEndExclusive)
        assertEquals("new", replace.insertedText)

        val identical = SpringyInputMath.computeTextDiff("same@tessera.app", "same@tessera.app")
        assertEquals(16, identical.removedStart)
        assertEquals(16, identical.removedEndExclusive)
        assertEquals("", identical.insertedText)
    }

    @Test
    fun `isValidEmailInput enforces strict email format and optional 6-digit OTP suffix`() {
        assertTrue(SpringyInputMath.isValidEmailInput("kenned@tessera.app"))
        assertTrue(SpringyInputMath.isValidEmailInput("  alice+pro@sub.domain.com.br  "))

        assertFalse(SpringyInputMath.isValidEmailInput(""))
        assertFalse(SpringyInputMath.isValidEmailInput("   "))
        assertFalse(SpringyInputMath.isValidEmailInput("not-an-email"))
        assertFalse(SpringyInputMath.isValidEmailInput("a@b.c")) // 1-char TLD rejected
        assertFalse(SpringyInputMath.isValidEmailInput("user name@domain.com"))

        // Strict mode rejects OTP suffix; OTP mode accepts email + 6 digits
        assertFalse(SpringyInputMath.isValidEmailInput("user@domain.com 123456", allowOtpSuffix = false))
        assertTrue(SpringyInputMath.isValidEmailInput("user@domain.com 123456", allowOtpSuffix = true))
        assertTrue(SpringyInputMath.isValidEmailInput("user@domain.com:654321", allowOtpSuffix = true))
        assertFalse(SpringyInputMath.isValidEmailInput("user@domain.com 12345", allowOtpSuffix = true))
        assertFalse(SpringyInputMath.isValidEmailInput("user@domain.com abcdef", allowOtpSuffix = true))
    }

    @Test
    fun `Spring1D converges to target, shakes on impulse, and avoids overshoot when critically damped`() {
        val spring = SpringyInputMath.Spring1D(x = 0f, k = 300f, c = 20f)
        spring.t = 232f
        repeat(180) {
            spring.stepSubdivided(1f / 60f)
        }
        assertEquals(232f, spring.x, 0.25f)
        assertTrue(spring.isAtRest())

        // Shake impulse (error wave) displaces noticeably and returns near zero
        val shake = SpringyInputMath.Spring1D(x = 0f, k = 700f, c = 10f)
        shake.v += 420f
        var maxDisplacement = 0f
        repeat(240) {
            shake.stepSubdivided(1f / 60f)
            maxDisplacement = maxOf(maxDisplacement, abs(shake.x))
        }
        assertTrue("Expected noticeable shake displacement > 5dp, got $maxDisplacement", maxDisplacement > 5f)
        assertEquals(0f, shake.x, 0.25f)

        // Reduced motion critical damping: no overshoot past target
        val reduced = SpringyInputMath.Spring1D(x = 0f, k = 700f, c = 32f).apply {
            tune(700f, 32f, reduceMotion = true)
            t = 100f
        }
        var maxPos = 0f
        repeat(180) {
            reduced.stepSubdivided(1f / 60f)
            maxPos = maxOf(maxPos, reduced.x)
        }
        assertTrue("Expected critically damped spring not to overshoot 100f, got $maxPos", maxPos <= 100.1f)
        assertEquals(100f, reduced.x, 0.2f)
    }

    @Test
    fun `glyph keyframes and caret stretch behave accurately`() {
        // Drop starts hidden before delay
        val beforeDelay = SpringyInputMath.evaluateDropPose(elapsedSec = 0.02f, delaySec = 0.05f)
        assertEquals(0f, beforeDelay.alpha, 0.001f)
        assertEquals(0.5f, beforeDelay.scale, 0.001f)

        // Drop reaches peak overshoot mid-animation and settles to identity at completion
        val midDrop = SpringyInputMath.evaluateDropPose(elapsedSec = 0.22f, delaySec = 0f)
        assertTrue(midDrop.alpha > 0.9f)
        assertTrue(midDrop.scale > 1.0f)

        val endDrop = SpringyInputMath.evaluateDropPose(
            elapsedSec = SpringyInputMath.DROP_DURATION_SEC + 0.05f,
            delaySec = 0.05f
        )
        assertEquals(0f, endDrop.tyDp, 0.001f)
        assertEquals(0f, endDrop.rotateDeg, 0.001f)
        assertEquals(1f, endDrop.scale, 0.001f)
        assertEquals(1f, endDrop.alpha, 0.001f)

        // Out fades and lifts up
        val endOut = SpringyInputMath.evaluateOutPose(SpringyInputMath.OUT_DURATION_SEC)
        assertEquals(-18f, endOut.tyDp, 0.01f)
        assertEquals(20f, endOut.rotateDeg, 0.01f)
        assertEquals(0.5f, endOut.scale, 0.01f)
        assertEquals(0f, endOut.alpha, 0.01f)

        // Nope shakes horizontally and returns to rest
        val midNope = SpringyInputMath.evaluateNopePose(elapsedSec = 0.09f, delaySec = 0f)
        assertTrue(abs(midNope.txDp) > 0.1f)
        val endNope = SpringyInputMath.evaluateNopePose(
            elapsedSec = SpringyInputMath.NOPE_DURATION_SEC + 0.02f,
            delaySec = 0.02f
        )
        assertEquals(0f, endNope.txDp, 0.001f)

        // Fly rises -28dp and disappears
        val endFly = SpringyInputMath.evaluateFlyPose(
            elapsedSec = SpringyInputMath.FLY_DURATION_SEC,
            delaySec = 0f
        )
        assertEquals(-28f, endFly.tyDp, 0.01f)
        assertEquals(0.6f, endFly.scale, 0.01f)
        assertEquals(0f, endFly.alpha, 0.01f)

        // Caret stretch scales with velocity and clamps at 7dp
        assertEquals(0f, SpringyInputMath.computeCaretStretchDp(0f), 0.001f)
        assertEquals(4f, SpringyInputMath.computeCaretStretchDp(320f), 0.001f)
        assertEquals(7f, SpringyInputMath.computeCaretStretchDp(1200f), 0.001f)
        assertEquals(7f, SpringyInputMath.computeCaretStretchDp(-900f), 0.001f)
    }
}
