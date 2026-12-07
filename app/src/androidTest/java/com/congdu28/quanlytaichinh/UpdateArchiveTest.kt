package com.congdu28.quanlytaichinh

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpdateArchiveTest {
    @Test fun verifiesInstalledPackageMetadataAndSigningCertificateFromAnArchive() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val archive = File(context.applicationInfo.sourceDir)
        val expected = AppUpdate(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, ReleaseAsset("", archive.length(), ""))
        assertTrue(matchesRunningApp(context, archive, expected))
        assertFalse(matchesRunningApp(context, archive, expected.copy(versionCode = expected.versionCode + 1)))
        assertFalse(matchesRunningApp(context, archive, expected.copy(versionName = "99.0")))
    }
}
