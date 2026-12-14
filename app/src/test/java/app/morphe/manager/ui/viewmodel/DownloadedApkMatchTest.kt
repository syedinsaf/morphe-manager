/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-manager
 */

package app.morphe.manager.ui.viewmodel

import app.morphe.manager.domain.bundles.BundledAppTarget
import app.morphe.manager.ui.model.SelectedApp
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.SupportedAbi
import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Verifies [PatchFlowSession.matchesRequiredApk] so only auto-detected downloads matching what the
 * patch run requested are offered for one-tap deletion once patching finishes.
 */
class DownloadedApkMatchTest {
    @Test
    fun `matches when package and requested version match`() {
        val target = target("20.12.46")
        val session = session(
            recommendedVersion = target.target,
            compatibleVersions = listOf(target)
        )

        assertTrue(session.matchesRequiredApk(apk(version = "20.12.46")))
    }

    @Test
    fun `rejects when version differs from requested version`() {
        val target = target("20.12.46")
        val session = session(
            recommendedVersion = target.target,
            compatibleVersions = listOf(target)
        )

        assertFalse(session.matchesRequiredApk(apk(version = "20.14.10")))
    }

    @Test
    fun `rejects when package name differs`() {
        val target = target("20.12.46")
        val session = session(
            recommendedVersion = target.target,
            compatibleVersions = listOf(target)
        )

        assertFalse(session.matchesRequiredApk(apk(packageName = "com.example.other", version = "20.12.46")))
    }

    @Test
    fun `enforces versionCode when declared by target`() {
        val target = target("20.12.46", codes = listOf(1551748800))
        val session = session(
            recommendedVersion = target.target,
            compatibleVersions = listOf(target)
        )

        assertTrue(session.matchesRequiredApk(apk(version = "20.12.46", versionCode = 1551748800L)))
        assertFalse(session.matchesRequiredApk(apk(version = "20.12.46", versionCode = 999999999L)))
    }

    @Test
    fun `uses user-picked version instead of recommended version`() {
        val recommended = target("20.12.46")
        val picked = target("19.47.53")
        val session = session(
            recommendedVersion = recommended.target,
            compatibleVersions = listOf(recommended, picked),
            selectedVersion = picked
        )

        assertTrue(session.matchesRequiredApk(apk(version = "19.47.53")))
        assertFalse(session.matchesRequiredApk(apk(version = "20.12.46")))
    }

    @Test
    fun `accepts any version of matching package when no version is requested`() {
        val session = session(
            recommendedVersion = null,
            compatibleVersions = emptyList()
        )

        assertTrue(session.matchesRequiredApk(apk(version = "1.2.3")))
    }

    @Test
    fun `rejects when session has no package name`() {
        val session = session(packageName = null)

        assertFalse(session.matchesRequiredApk(apk(version = "20.12.46")))
    }

    private fun target(
        version: String,
        codes: List<Int>? = null,
        bundleUid: Int = 0
    ) = BundledAppTarget(
        target = AppTarget(
            version = version,
            versionCodes = codes?.let { SupportedAbi.entries.zip(it).toMap() }
        ),
        bundleUid = bundleUid,
        bundleName = "Test"
    )

    private fun session(
        packageName: String? = "com.google.android.youtube",
        recommendedVersion: AppTarget? = null,
        compatibleVersions: List<BundledAppTarget> = emptyList(),
        selectedVersion: BundledAppTarget? = null
    ) = PatchFlowSession(
        packageName = packageName,
        appName = "YouTube",
        recommendedVersion = recommendedVersion,
        compatibleVersions = compatibleVersions,
        selectedVersion = selectedVersion
    )

    private fun apk(
        packageName: String = "com.google.android.youtube",
        version: String,
        versionCode: Long? = null
    ) = SelectedApp.Local(
        packageName = packageName,
        version = version,
        versionCode = versionCode,
        file = File("temp_apk.apk"),
        temporary = true
    )
}
