package com.example.data.silver

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SilverLogicTest {

    // ---------------------------------------------------------------- phone

    @Test fun normalizePhoneLocalMobile() {
        assertEquals("0501234567", SilverLogic.normalizePhone("0501234567"))
        assertEquals("0501234567", SilverLogic.normalizePhone("050-123-4567"))
        assertEquals("0501234567", SilverLogic.normalizePhone(" 050 123 4567 "))
    }

    @Test fun normalizePhoneInternational() {
        assertEquals("0501234567", SilverLogic.normalizePhone("+972-50-123-4567"))
        assertEquals("0501234567", SilverLogic.normalizePhone("972501234567"))
        assertEquals("0501234567", SilverLogic.normalizePhone("00972501234567"))
        assertEquals("021234567", SilverLogic.normalizePhone("+972-2-123-4567"))
    }

    @Test fun normalizePhoneLandline() {
        assertEquals("021234567", SilverLogic.normalizePhone("02-1234567"))
        assertTrue(SilverLogic.isValidPhone("031234567"))
        assertTrue(SilverLogic.isValidPhone("0501234567"))
    }

    @Test fun normalizePhoneInvalidIsEmpty() {
        assertEquals("", SilverLogic.normalizePhone(""))
        assertEquals("", SilverLogic.normalizePhone("123"))
        assertEquals("", SilverLogic.normalizePhone("050123"))
        assertEquals("", SilverLogic.normalizePhone("05012345678"))
        assertEquals("", SilverLogic.normalizePhone("+1-202-555-0123"))
        assertEquals("", SilverLogic.normalizePhone("לא מספר"))
        assertFalse(SilverLogic.isValidPhone("501234567"))
        assertFalse(SilverLogic.isValidPhone("050123456"))
    }

    @Test fun maskPhoneShowsEdgesOnly() {
        assertEquals("050-***-4567", SilverLogic.maskPhone("0501234567"))
        assertEquals("021-***-4567", SilverLogic.maskPhone("021234567"))
        assertEquals("", SilverLogic.maskPhone(""))
        assertEquals("", SilverLogic.maskPhone("123"))
    }

    @Test fun phoneHashIsStableSaltedHex() {
        val hash = SilverLogic.phoneHash("0501234567")
        assertEquals(64, hash.length)
        assertTrue(hash.all { it in '0'..'9' || it in 'a'..'f' })
        assertEquals(hash, SilverLogic.phoneHash("0501234567"))
        assertNotEquals(hash, SilverLogic.phoneHash("0501234568"))
        // Not the unsalted hash of the bare number.
        assertNotEquals(SilverLogic.sha256Hex("0501234567"), hash)
        assertEquals("", SilverLogic.phoneHash("123"))
    }

    // ----------------------------------------------------------------- code

    @Test fun generateCodeShape() {
        val random = Random(42)
        repeat(50) {
            val code = SilverLogic.generateCode(random)
            assertEquals(8, code.length)
            assertTrue(code.all { it in SilverLogic.CODE_ALPHABET })
            assertTrue(SilverLogic.isValidCode(code))
        }
    }

    @Test fun normalizeAndValidateCode() {
        assertEquals("ABCD2345", SilverLogic.normalizeCode(" abcd-2345 "))
        assertTrue(SilverLogic.isValidCode("ABCD2345"))
        assertTrue(SilverLogic.isValidCode("abcd-2345"))
        assertFalse(SilverLogic.isValidCode("ABCD234"))
        assertFalse(SilverLogic.isValidCode("ABCD23456"))
        // Ambiguous characters are not in the alphabet.
        assertFalse(SilverLogic.isValidCode("ABCD2340"))
        assertFalse(SilverLogic.isValidCode("ABCD2341"))
        assertFalse(SilverLogic.isValidCode("ABID2345"))
        assertFalse(SilverLogic.isValidCode("ABOD2345"))
        assertFalse(SilverLogic.isValidCode(""))
    }

    // ----------------------------------------------------------------- link

    @Test fun referralLinkWithAndWithoutName() {
        assertEquals(
            "https://nwmms8609-dot.github.io/zixgram/?ref=ABCD2345",
            SilverLogic.referralLink("ABCD2345", "")
        )
        assertEquals(
            "https://nwmms8609-dot.github.io/zixgram/?ref=ABCD2345&from=Noam+Levi",
            SilverLogic.referralLink("abcd-2345", "Noam Levi")
        )
        val hebrew = SilverLogic.referralLink("ABCD2345", "נועם לוי")
        assertTrue(hebrew.startsWith(SilverLogic.SITE_URL + "?ref=ABCD2345&from="))
        assertFalse(hebrew.contains(" "))
        assertFalse(hebrew.contains("נועם"))
    }

    @Test fun parseRefCodeFromLinkDeepLinkAndRaw() {
        assertEquals(
            "ABCD2345",
            SilverLogic.parseRefCode(
                "https://nwmms8609-dot.github.io/zixgram/?ref=ABCD2345&from=Noam"
            )
        )
        assertEquals(
            "ABCD2345",
            SilverLogic.parseRefCode(
                "https://nwmms8609-dot.github.io/zixgram/?from=Noam&ref=abcd2345"
            )
        )
        assertEquals(
            "ABCD2345",
            SilverLogic.parseRefCode("zixgram://ref/ABCD2345")
        )
        assertEquals("ABCD2345", SilverLogic.parseRefCode(" abcd-2345 "))
        // Round trip through our own link.
        assertEquals(
            "WXYZ6789",
            SilverLogic.parseRefCode(SilverLogic.referralLink("WXYZ6789", "נועם"))
        )
    }

    @Test fun parseRefCodeRejectsGarbage() {
        assertEquals("", SilverLogic.parseRefCode(""))
        assertEquals("", SilverLogic.parseRefCode("שלום"))
        assertEquals(
            "",
            SilverLogic.parseRefCode("https://nwmms8609-dot.github.io/zixgram/")
        )
        assertEquals(
            "",
            SilverLogic.parseRefCode(
                "https://nwmms8609-dot.github.io/zixgram/?ref=NOPE"
            )
        )
        assertEquals("", SilverLogic.parseRefCode("zixgram://ref/123"))
    }

    // --------------------------------------------------------------- access

    @Test fun accessGrantedRules() {
        assertTrue(SilverLogic.isAccessGranted(SilverAccess.ADMIN, 0))
        assertTrue(SilverLogic.isAccessGranted(SilverAccess.PAID, 0))
        assertTrue(SilverLogic.isAccessGranted(SilverAccess.GRANDFATHERED, 0))
        assertTrue(SilverLogic.isAccessGranted(SilverAccess.REFERRALS, 3))
        assertTrue(SilverLogic.isAccessGranted(SilverAccess.REFERRALS, 5))
        assertFalse(SilverLogic.isAccessGranted(SilverAccess.REFERRALS, 2))
        // Count reached the bar even though access was never flipped.
        assertTrue(SilverLogic.isAccessGranted(SilverAccess.NONE, 3))
        assertFalse(SilverLogic.isAccessGranted(SilverAccess.NONE, 0))
        assertFalse(SilverLogic.isAccessGranted(SilverAccess.NONE, 2))
    }

    @Test fun accessWireRoundTrip() {
        for (access in SilverAccess.entries) {
            assertEquals(access, SilverAccess.fromWire(access.wire))
        }
        assertEquals(SilverAccess.PAID, SilverAccess.fromWire(" Paid "))
        assertEquals(SilverAccess.NONE, SilverAccess.fromWire(null))
        assertEquals(SilverAccess.NONE, SilverAccess.fromWire("bogus"))
    }

    @Test fun grandfatherOnlyFirstTime() {
        assertTrue(SilverLogic.shouldGrandfather(true, alreadyDecided = false))
        assertFalse(SilverLogic.shouldGrandfather(true, alreadyDecided = true))
        assertFalse(SilverLogic.shouldGrandfather(false, alreadyDecided = false))
        assertFalse(SilverLogic.shouldGrandfather(false, alreadyDecided = true))
    }

    @Test fun canCountReferralRules() {
        assertTrue(SilverLogic.canCountReferral(1L, 2L, false, false))
        assertFalse(SilverLogic.canCountReferral(1L, 1L, false, false))
        assertFalse(SilverLogic.canCountReferral(1L, 2L, true, false))
        assertFalse(SilverLogic.canCountReferral(1L, 2L, false, true))
        assertFalse(SilverLogic.canCountReferral(0L, 2L, false, false))
        assertFalse(SilverLogic.canCountReferral(1L, 0L, false, false))
    }

    @Test fun progressLabelCaps() {
        assertEquals("0/3", SilverLogic.progressLabel(0, 3))
        assertEquals("2/3", SilverLogic.progressLabel(2, 3))
        assertEquals("3/3", SilverLogic.progressLabel(3, 3))
        assertEquals("3/3", SilverLogic.progressLabel(9, 3))
        assertEquals("0/3", SilverLogic.progressLabel(-1, 3))
    }

    @Test fun paymentPackageByMethod() {
        assertEquals("com.bnhp.payments.paymentsapp", SilverLogic.paymentPackage("bit"))
        assertEquals("com.payboxapp", SilverLogic.paymentPackage("paybox"))
        assertEquals("com.bnhp.payments.paymentsapp", SilverLogic.paymentPackage(""))
    }

    @Test fun constantsMatchContract() {
        assertEquals(3, SilverLogic.NEEDED_REFERRALS)
        assertEquals(4, SilverLogic.PRICE_SHEKELS)
        assertEquals(
            "https://nwmms8609-dot.github.io/zixgram/",
            SilverLogic.SITE_URL
        )
    }
}
