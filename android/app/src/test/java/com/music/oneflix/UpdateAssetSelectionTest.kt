package com.music.ONEFLIX

import com.music.ONEFLIX.data.AppUpdateChecker
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

class UpdateAssetSelectionTest {

    private val release = Json.parseToJsonElement(
        """
        {"assets":[
          {"name":"ONEFLIX-v1.9.1.apk","browser_download_url":"https://x/universal","state":"uploaded","digest":"sha256:${"a".repeat(64)}","size":100},
          {"name":"ONEFLIX-v1.9.1_arm64-v8a.apk","browser_download_url":"https://x/arm64","state":"uploaded","digest":"sha256:${"b".repeat(64)}","size":70},
          {"name":"ONEFLIX-v1.9.1_armeabi-v7a.apk","browser_download_url":"https://x/arm","state":"uploaded","digest":"sha256:${"c".repeat(64)}","size":60},
          {"name":"ONEFLIXTV-v1.9.1.apk","browser_download_url":"https://x/tv","state":"uploaded","digest":"sha256:${"d".repeat(64)}","size":90},
          {"name":"SHA256SUMS.txt","browser_download_url":"https://x/sums","state":"uploaded"}
        ]}
        """.trimIndent(),
    ).jsonObject

    @Test
    fun `the device ABI split wins over the universal APK`() {
        val asset = AppUpdateChecker.selectUpdateApk(release, listOf("arm64-v8a", "armeabi-v7a"), "ONEFLIX-")
        assertEquals("ONEFLIX-v1.9.1_arm64-v8a.apk", asset?.name)
        assertEquals("https://x/arm64", asset?.url)
        assertEquals("b".repeat(64), asset?.sha256)
        assertEquals(70L, asset?.size)
    }

    @Test
    fun `the universal APK is the fallback when no ABI matches`() {
        val asset = AppUpdateChecker.selectUpdateApk(release, listOf("x86_64"), "ONEFLIX-")
        assertEquals("ONEFLIX-v1.9.1.apk", asset?.name)
    }

    @Test
    fun `the TV APK is never selected by the phone prefix`() {
        val asset = AppUpdateChecker.selectUpdateApk(release, listOf("arm64-v8a"), "ONEFLIX-")
        assertEquals("ONEFLIX-v1.9.1_arm64-v8a.apk", asset?.name)
        assertNull(AppUpdateChecker.selectUpdateApk(release, emptyList(), "NoSuchPrefix-"))
    }

    @Test
    fun `a different or unreadable package is refused, never thrown`() {
        assertEquals(true, AppUpdateChecker.isExpectedPackage("com.music.ONEFLIX", "com.music.ONEFLIX"))
        // A dev build offered the release APK.
        assertEquals(false, AppUpdateChecker.isExpectedPackage("com.music.ONEFLIX", "com.dev.ONEFLIX"))
        assertEquals(false, AppUpdateChecker.isExpectedPackage(null, "com.music.ONEFLIX"))
    }

    @Test
    fun `version comparison detects newer releases and up-to-date installs`() {
        assertTrue(AppUpdateChecker.isNewer("1.10.1.55", "1.10.1"))
        assertTrue(AppUpdateChecker.isNewer("1.10.1.56", "1.10.1.55"))
        assertTrue(AppUpdateChecker.isNewer("1.10.2", "1.10.1.99"))
        assertTrue(AppUpdateChecker.isNewer("1.10.1", "1.10.1-beta2"))
        assertFalse(AppUpdateChecker.isNewer("1.10.1.55", "1.10.1.55"))
        assertFalse(AppUpdateChecker.isNewer("1.10.1", "1.10.1.55"))
    }

    @Test
    fun `checksum manifest lookup and sha256 calculation match release asset`() {
        assertEquals("https://x/sums", AppUpdateChecker.selectChecksumManifestUrl(release))
        val manifest = """
            ${"a".repeat(64)}  ONEFLIX-v1.9.1.apk
            ${"b".repeat(64)}  ./ONEFLIX-v1.9.1_arm64-v8a.apk
        """.trimIndent()
        assertEquals("b".repeat(64), AppUpdateChecker.parseSha256FromManifest(manifest, "ONEFLIX-v1.9.1_arm64-v8a.apk"))
        assertNull(AppUpdateChecker.parseSha256FromManifest(manifest, "missing.apk"))

        val temp = File.createTempFile("oneflix-sha-test", ".bin").apply { deleteOnExit() }
        val bytes = "oneflix-update-payload".toByteArray()
        temp.writeBytes(bytes)
        val expected = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        assertEquals(expected, AppUpdateChecker.sha256Hex(temp))
    }

    @Test
    fun `commit sha extraction and whats new formatting stay concise without boilerplate`() {
        val withTargetSha = Json.parseToJsonElement(
            """{"target_commitish":"65fc5bc0123456789abcdef0123456789abcdef0","body":"built from commit `deadbeef`"}""",
        ).jsonObject
        assertEquals("65fc5bc0123456789abcdef0123456789abcdef0", AppUpdateChecker.extractCommitSha(withTargetSha))

        val withBranchAndBodySha = Json.parseToJsonElement(
            """{"target_commitish":"main","body":"Android production APKs built from commit `65fc5bc`."}""",
        ).jsonObject
        assertEquals("65fc5bc", AppUpdateChecker.extractCommitSha(withBranchAndBodySha))

        val verboseBody = """
            Android production APKs built from commit `65fc5bc`.

            Includes phone and Android TV universal APKs plus ABI-specific APKs and `SHA256SUMS.txt`.

            **Full Changelog**: https://github.com/rathod-ramraj/yorwatch/compare/v1...v2
        """.trimIndent()
        assertEquals(
            "**UI: fix detail Resume pill truncation** (`65fc5bc`)",
            AppUpdateChecker.formatReleaseNotes(
                rawNotes = verboseBody,
                commitTitle = "UI: fix detail Resume pill truncation",
                commitSha = "65fc5bc0123456789abcdef0123456789abcdef0",
            ),
        )

        val alreadyPresent = "**UI: fix detail Resume pill truncation** (`65fc5bc`)"
        assertEquals(
            alreadyPresent,
            AppUpdateChecker.formatReleaseNotes(alreadyPresent, "UI: fix detail Resume pill truncation", "65fc5bc"),
        )
    }
}
