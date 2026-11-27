package com.example

import com.example.domain.AppUpdateChecker
import com.example.domain.AppUpdateInfo
import com.example.domain.AppUpdateUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateCheckerTest {

    @Test
    fun parseVersionJsonParsesValidManifest() {
        val json = """
            {
              "versionCode": 3,
              "versionName": "1.2",
              "downloadUrl": "https://raw.githubusercontent.com/divendplay123-ui/Hsk/main/apk/Hanzi-HSK.apk",
              "changelog": "Новые слова урока 15"
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseVersionJson(json)
        assertNotNull(parsed)
        assertEquals(3, parsed!!.versionCode)
        assertEquals("1.2", parsed.versionName)
        assertEquals(
            "https://raw.githubusercontent.com/divendplay123-ui/Hsk/main/apk/Hanzi-HSK.apk",
            parsed.downloadUrl
        )
        assertEquals("Новые слова урока 15", parsed.changelog)
    }

    @Test
    fun parseVersionJsonRejectsUntrustedDownloadUrl() {
        val json = """
            {
              "versionCode": 4,
              "versionName": "1.3",
              "downloadUrl": "http://evil.example.com/app.apk",
              "changelog": "test"
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseVersionJson(json)
        assertNotNull(parsed)
        assertEquals(AppUpdateChecker.DEFAULT_DOWNLOAD_URL, parsed!!.downloadUrl)
    }

    @Test
    fun parseGithubReleaseJsonExtractsApkAsset() {
        val json = """
            {
              "tag_name": "v1.4.0",
              "html_url": "https://github.com/divendplay123-ui/Hsk/releases/tag/v1.4.0",
              "body": "Добавлен 15 урок\nМелкие улучшения",
              "assets": [
                {
                  "name": "Hanzi-HSK.apk",
                  "browser_download_url": "https://github.com/divendplay123-ui/Hsk/releases/download/v1.4.0/Hanzi-HSK.apk"
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateChecker.parseGithubReleaseJson(json)
        assertNotNull(parsed)
        assertEquals("1.4.0", parsed!!.versionName)
        assertEquals(
            "https://github.com/divendplay123-ui/Hsk/releases/download/v1.4.0/Hanzi-HSK.apk",
            parsed.downloadUrl
        )
        assertEquals("Добавлен 15 урок", parsed.changelog)
    }

    @Test
    fun versionComparisonHandlesCodesAndSemver() {
        assertTrue(AppUpdateChecker.isNewerVersion(3, "1.2", 2, "1.1"))
        assertFalse(AppUpdateChecker.isNewerVersion(2, "1.1", 2, "1.1"))
        assertFalse(AppUpdateChecker.isNewerVersion(1, "1.0", 2, "1.1"))
        assertTrue(AppUpdateChecker.isNewerVersion(0, "1.2.0", 2, "1.1"))
        assertTrue(AppUpdateChecker.isNewerVersion(0, "v1.10", 2, "1.2"))
        assertFalse(AppUpdateChecker.isNewerVersion(0, "1.1", 2, "1.1"))
    }

    @Test
    fun updateBannerDismissalHidesBanner() {
        val update = AppUpdateInfo(3, "1.2", AppUpdateChecker.DEFAULT_DOWNLOAD_URL, "Урок 15")
        val shown = AppUpdateUiState(currentVersionName = "1.1", availableUpdate = update)
        assertTrue(shown.showBanner)

        val dismissed = shown.copy(isBannerDismissed = true)
        assertFalse(dismissed.showBanner)
    }
}
