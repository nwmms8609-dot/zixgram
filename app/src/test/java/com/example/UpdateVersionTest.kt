package com.example

import com.example.data.firebase.AppUpdateDoc
import com.example.data.firebase.ZixFirebaseRulesHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    private fun upd(code: Long, mandatory: Boolean = true) =
        AppUpdateDoc(versionCode = code, versionName = "x", mandatory = mandatory)

    @Test fun newerMandatoryBlocks() {
        // Installed 4.4 (440), published mandatory 4.5 (450): prompt.
        assertTrue(ZixFirebaseRulesHelper.isNewerUpdateAvailable(upd(450), 440))
        assertTrue(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(upd(450), 440))
    }

    @Test fun afterInstallingSameVersionNoPrompt() {
        // User installed 4.5 (450); the doc still says 450: no prompt.
        assertFalse(ZixFirebaseRulesHelper.isNewerUpdateAvailable(upd(450), 450))
        assertFalse(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(upd(450), 450))
    }

    @Test fun olderOrEqualNeverPrompts() {
        assertFalse(ZixFirebaseRulesHelper.isNewerUpdateAvailable(upd(440), 450))
        assertFalse(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(upd(440), 440))
        assertFalse(ZixFirebaseRulesHelper.isNewerUpdateAvailable(null, 440))
        assertFalse(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(null, 440))
    }

    @Test fun optionalNewerDoesNotBlock() {
        assertTrue(ZixFirebaseRulesHelper.isNewerUpdateAvailable(upd(450, mandatory = false), 440))
        assertFalse(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(upd(450, mandatory = false), 440))
    }

    @Test fun optionalNewerPromptsAtStartUntilDismissedForThatVersion() {
        // Installed 4.8 (480), published optional 4.9 (490): prompt.
        assertTrue(
            ZixFirebaseRulesHelper.isOptionalUpdatePromptVisible(
                upd(490, mandatory = false), 480, dismissedVersionCode = 0L
            )
        )
        // "Later" for 490: no prompt again for 490...
        assertFalse(
            ZixFirebaseRulesHelper.isOptionalUpdatePromptVisible(
                upd(490, mandatory = false), 480, dismissedVersionCode = 490L
            )
        )
        // ...but the next optional release prompts again.
        assertTrue(
            ZixFirebaseRulesHelper.isOptionalUpdatePromptVisible(
                upd(500, mandatory = false), 480, dismissedVersionCode = 490L
            )
        )
    }

    @Test fun optionalPromptNeverForMandatoryEqualOrOlder() {
        // Mandatory stays with the blocking overlay, never the dialog.
        assertFalse(
            ZixFirebaseRulesHelper.isOptionalUpdatePromptVisible(
                upd(490, mandatory = true), 480, dismissedVersionCode = 0L
            )
        )
        assertFalse(
            ZixFirebaseRulesHelper.isOptionalUpdatePromptVisible(
                upd(490, mandatory = false), 490, dismissedVersionCode = 0L
            )
        )
        assertFalse(
            ZixFirebaseRulesHelper.isOptionalUpdatePromptVisible(
                upd(480, mandatory = false), 490, dismissedVersionCode = 0L
            )
        )
        assertFalse(
            ZixFirebaseRulesHelper.isOptionalUpdatePromptVisible(
                null, 480, dismissedVersionCode = 0L
            )
        )
    }

    @Test fun publishingCurrentVersionForOthersIsAllowed() {
        // Admin on 4.4 (440) publishes 440: users below get mandatory,
        // users already on 440 (admin included) see no prompt.
        assertEquals(
            ZixFirebaseRulesHelper.PublishUpdateCheck.OK,
            ZixFirebaseRulesHelper.checkPublishUpdate(440, 440, 440)
        )
        assertTrue(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(upd(440), 430))
        assertFalse(ZixFirebaseRulesHelper.isMandatoryUpdateBlocked(upd(440), 440))
    }

    @Test fun publishingOlderThanInstalledIsBlocked() {
        assertEquals(
            ZixFirebaseRulesHelper.PublishUpdateCheck.OLDER_THAN_INSTALLED,
            ZixFirebaseRulesHelper.checkPublishUpdate(430, 440, 430)
        )
    }

    @Test fun publishMismatchWithReadApkStaysBlocked() {
        assertEquals(
            ZixFirebaseRulesHelper.PublishUpdateCheck.APK_MISMATCH,
            ZixFirebaseRulesHelper.checkPublishUpdate(441, 440, 440)
        )
        assertEquals(
            ZixFirebaseRulesHelper.PublishUpdateCheck.INVALID_CODE,
            ZixFirebaseRulesHelper.checkPublishUpdate(0, 440, null)
        )
        assertEquals(
            ZixFirebaseRulesHelper.PublishUpdateCheck.OK,
            ZixFirebaseRulesHelper.checkPublishUpdate(450, 440, null)
        )
    }

    @Test fun latestIsHighestVersionCode() {
        val latest = ZixFirebaseRulesHelper.selectLatestUpdate(
            listOf(upd(440), upd(450), upd(445))
        )
        assertEquals(450L, latest?.versionCode)
    }
}
