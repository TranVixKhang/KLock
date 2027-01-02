package com.xiaomicalendar.lock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdaterTest {

    @Test
    fun isNewerVersion_handlesPrefixAndSemverComparisons() {
        assertTrue(AppUpdater.isNewerVersion("v1.6.0", "1.5.0"))
        assertTrue(AppUpdater.isNewerVersion("1.5.1", "1.5.0"))
        assertTrue(AppUpdater.isNewerVersion("v2.0", "1.9.9"))
        assertTrue(AppUpdater.isNewerVersion("1.6.0-rc1", "1.5.0"))
        assertFalse(AppUpdater.isNewerVersion("1.6.0", "1.6.0"))
        assertFalse(AppUpdater.isNewerVersion("v1.6.0", "v1.6"))
        assertFalse(AppUpdater.isNewerVersion("v1.4.1", "1.5.0"))
    }

    @Test
    fun isNewerVersion_rejectsMalformedStrings() {
        assertFalse(AppUpdater.isNewerVersion("", "1.5.0"))
        assertFalse(AppUpdater.isNewerVersion("abc", "1.5.0"))
        assertFalse(AppUpdater.isNewerVersion("v", "1.5.0"))
        assertFalse(AppUpdater.isNewerVersion("1.5.0", "abc"))
    }

    @Test
    fun parseLatestReleaseJson_extractsApkAssetAndVietnameseChangelog() {
        val json = """
            {
              "tag_name": "v1.6.0",
              "html_url": "https://github.com/TranVixKhang/KLock/releases/tag/v1.6.0",
              "body": "B\u1ea3n c\u1eadp nh\u1eadt \"Knowns UI\"\n- Th\u00eam n\u1ec1n OP-1 & FB-02\n- T\u1ef1 \u0111\u1ed9ng update",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://github.com/TranVixKhang/KLock/releases/download/v1.6.0/checksums.txt"
                },
                {
                  "name": "KLock-v1.6.apk",
                  "browser_download_url": "https://github.com/TranVixKhang/KLock/releases/download/v1.6.0/KLock-v1.6.apk"
                }
              ]
            }
        """.trimIndent()

        val info = AppUpdater.parseLatestReleaseJson(json)
        assertNotNull(info)
        assertEquals("1.6.0", info!!.versionName)
        assertEquals("v1.6.0", info.tagName)
        assertEquals(
            "https://github.com/TranVixKhang/KLock/releases/download/v1.6.0/KLock-v1.6.apk",
            info.apkDownloadUrl
        )
        assertEquals(
            "https://github.com/TranVixKhang/KLock/releases/tag/v1.6.0",
            info.releaseHtmlUrl
        )
        assertTrue(info.changelog.contains("Bản cập nhật \"Knowns UI\""))
        assertTrue(info.changelog.contains("OP-1 & FB-02"))
        assertTrue(info.changelog.contains("\n- Tự động update"))
    }

    @Test
    fun parseLatestReleaseJson_handlesMissingApkAssetGracefully() {
        val json = """
            {
              "tag_name": "v1.6.0",
              "html_url": "https://github.com/TranVixKhang/KLock/releases/tag/v1.6.0",
              "body": "Source only release",
              "assets": [
                { "name": "notes.md", "browser_download_url": "https://example.com/notes.md" }
              ]
            }
        """.trimIndent()

        val info = AppUpdater.parseLatestReleaseJson(json)
        assertNotNull(info)
        assertEquals("", info!!.apkDownloadUrl)
        assertEquals("https://github.com/TranVixKhang/KLock/releases/tag/v1.6.0", info.releaseHtmlUrl)
    }

    @Test
    fun parseLatestReleaseJson_fallsBackToTrustedRepoApkUrlInBody() {
        val trustedJson = """
            {
              "tag_name": "v1.6.0",
              "html_url": "https://github.com/TranVixKhang/KLock/releases/tag/v1.6.0",
              "body": "## Download\n- Direct APK: [KLock-v1.6.apk](https://github.com/TranVixKhang/KLock/raw/v1.6.0/releases/KLock-v1.6.apk)",
              "assets": []
            }
        """.trimIndent()

        val trustedInfo = AppUpdater.parseLatestReleaseJson(trustedJson)
        assertNotNull(trustedInfo)
        assertEquals(
            "https://github.com/TranVixKhang/KLock/raw/v1.6.0/releases/KLock-v1.6.apk",
            trustedInfo!!.apkDownloadUrl
        )

        val untrustedJson = """
            {
              "tag_name": "v1.6.0",
              "html_url": "https://github.com/TranVixKhang/KLock/releases/tag/v1.6.0",
              "body": "Download: https://evil.example.com/fake.apk",
              "assets": []
            }
        """.trimIndent()

        val untrustedInfo = AppUpdater.parseLatestReleaseJson(untrustedJson)
        assertNotNull(untrustedInfo)
        assertEquals("", untrustedInfo!!.apkDownloadUrl)
    }

    @Test
    fun parseLatestReleaseJson_returnsNullOnMalformedOrMissingTag() {
        assertNull(AppUpdater.parseLatestReleaseJson(""))
        assertNull(AppUpdater.parseLatestReleaseJson("not json"))
        assertNull(AppUpdater.parseLatestReleaseJson("""{"html_url":"https://example.com"}"""))
    }
}
