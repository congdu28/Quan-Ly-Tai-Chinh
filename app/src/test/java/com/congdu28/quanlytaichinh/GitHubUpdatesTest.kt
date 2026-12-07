package com.congdu28.quanlytaichinh

import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GitHubUpdatesTest {
    private val version = "1.4"
    private val base = "https://github.com/congdu28/Quan-Ly-Tai-Chinh/releases/download/v$version"
    private val metadata = "{\"versionName\":\"$version\",\"versionCode\":5}\n"
    private val apkName = "Quan-Ly-Tai-Chinh-v$version.apk"

    @Test fun selectsNewerSignedReleaseCandidateByMonotonicVersionCode() {
        val actual = readGitHubUpdate(release(), currentCode = 4) { url ->
            assertEquals("$base/update.json", url)
            metadata
        }
        assertEquals(AppUpdate(version, 5, ReleaseAsset("$base/$apkName", 7_000, "a".repeat(64))), actual)
        assertNull(readGitHubUpdate(release(), currentCode = 5) { metadata })
        assertNull(readGitHubUpdate(release(), currentCode = 6) { metadata })
    }

    @Test fun ignoresPrereleasesAndVersionsWithoutUpdateMetadata() {
        assertNull(readGitHubUpdate(release().put("prerelease", true), 4) { error("No download expected") })
        val legacy = release().put("tag_name", "v1.2").put("assets", JSONArray().put(apk()))
        assertNull(readGitHubUpdate(legacy, 4) { error("No download expected") })
        assertThrows(InvalidUpdate::class.java) {
            readGitHubUpdate(release().put("assets", JSONArray().put(apk())), 4) { error("No download expected") }
        }
    }

    @Test fun rejectsIncorrectDigestAndVersionMetadata() {
        assertThrows(InvalidUpdate::class.java) { readGitHubUpdate(release(), 4) { metadata.replace("5", "6") } }
        val mismatch = metadata.replace("1.4", "1.5")
        assertThrows(InvalidUpdate::class.java) { readGitHubUpdate(release(text = mismatch), 4) { mismatch } }
        val invalidCode = metadata.replace("5", "5.5")
        assertThrows(InvalidUpdate::class.java) { readGitHubUpdate(release(text = invalidCode), 4) { invalidCode } }
    }

    @Test fun rejectsUnexpectedApkUrlsAndInvalidSize() {
        val wrongUrl = apk().put("browser_download_url", "https://example.com/another.apk")
        assertThrows(InvalidUpdate::class.java) { readGitHubUpdate(release(apk = wrongUrl), 4) { metadata } }
        assertThrows(InvalidUpdate::class.java) { readGitHubUpdate(release(apk = apk().put("size", 0)), 4) { metadata } }
        assertThrows(InvalidUpdate::class.java) { readGitHubUpdate(release(apk = apk().put("digest", "")), 4) { metadata } }
    }

    private fun release(text: String = metadata, apk: JSONObject = apk()): JSONObject {
        val hash = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }
        return JSONObject().put("tag_name", "v$version").put("assets", JSONArray()
            .put(asset("update.json", text.toByteArray().size, hash)).put(apk))
    }

    private fun apk() = asset(apkName, 7_000, "a".repeat(64))

    private fun asset(name: String, size: Int, digest: String) = JSONObject()
        .put("name", name).put("browser_download_url", "$base/$name").put("size", size).put("digest", "sha256:$digest")
}
