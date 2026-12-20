package com.example

import com.example.data.firebase.AppUpdateDoc
import com.example.data.firebase.ZixFirebaseRulesHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleGateTest {

    @Test
    fun googleAccountWithEmailSatisfiesGate() {
        assertTrue(
            ZixFirebaseRulesHelper.isGoogleAccountConnected("user@gmail.com", false)
        )
    }

    @Test
    fun anonymousSessionDoesNotSatisfyGate() {
        // The silver layer may create an anonymous Firebase session;
        // it must never count as the mandatory Google connection.
        assertFalse(
            ZixFirebaseRulesHelper.isGoogleAccountConnected(null, true)
        )
        assertFalse(
            ZixFirebaseRulesHelper.isGoogleAccountConnected("user@gmail.com", true)
        )
    }

    @Test
    fun noSessionOrBlankEmailDoesNotSatisfyGate() {
        assertFalse(ZixFirebaseRulesHelper.isGoogleAccountConnected(null, false))
        assertFalse(ZixFirebaseRulesHelper.isGoogleAccountConnected("", false))
        assertFalse(ZixFirebaseRulesHelper.isGoogleAccountConnected("not-an-email", false))
    }

    @Test
    fun editingUpdateKeepsVersionIdentity() {
        // Editing description/mandatory/link must not change the
        // version identity the mandatory-update logic compares.
        val published = AppUpdateDoc(
            id = "v_460_1",
            versionCode = 460L,
            versionName = "4.6",
            releaseNotes = "ישן",
            apkUrl = "https://example.com/old.apk",
            mandatory = false
        )
        val edited = published.copy(
            releaseNotes = "חדש",
            mandatory = true,
            apkUrl = "https://example.com/new.apk"
        )
        assertEquals(460L, edited.versionCode)
        assertEquals("4.6", edited.versionName)
        assertEquals("v_460_1", edited.id)
        // A user already on 460 is never blocked by the edited doc,
        // even after it becomes mandatory.
        assertFalse(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(edited, 460))
        assertTrue(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(edited, 450))
    }
}
