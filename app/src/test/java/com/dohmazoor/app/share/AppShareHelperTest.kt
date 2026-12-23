package com.dohmazoor.app.share

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppShareHelperTest {

    @Test
    fun englishInviteIncludesDownloadUrlAndTrades() {
        val msg = AppShareHelper.buildInviteMessage(hindi = false, workerCount = 0)
        assertTrue(msg.contains(AppShareHelper.APP_DOWNLOAD_URL))
        assertTrue(msg.contains("DOH MAZOOR"))
        assertTrue(msg.contains("masons", ignoreCase = true))
    }

    @Test
    fun englishInviteIncludesWorkerCountWhenPositive() {
        val msg = AppShareHelper.buildInviteMessage(hindi = false, workerCount = 24)
        assertTrue(msg.contains("24"))
        assertTrue(msg.contains(AppShareHelper.APP_DOWNLOAD_URL))
    }

    @Test
    fun hindiInviteIncludesHindiTextAndUrl() {
        val msg = AppShareHelper.buildInviteMessage(hindi = true, workerCount = 12)
        assertTrue(msg.contains("12"))
        assertTrue(msg.contains("कारीगर"))
        assertTrue(msg.contains(AppShareHelper.APP_DOWNLOAD_URL))
        assertFalse(msg.contains("Download free for Android"))
    }
}
