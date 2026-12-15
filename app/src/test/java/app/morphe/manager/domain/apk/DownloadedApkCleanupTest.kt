/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-manager
 */

package app.morphe.manager.domain.apk

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Verifies persistence entry encoding and replacement rules for pending downloaded APK reminders.
 */
class DownloadedApkCleanupTest {
    @Test
    fun `round-trips package and path entries`() {
        val encoded = encodePendingDownloadedApk(
            "com.google.android.youtube",
            "/storage/emulated/0/Download/youtube.apkm"
        )

        assertEquals(
            "com.google.android.youtube" to "/storage/emulated/0/Download/youtube.apkm",
            decodePendingDownloadedApk(encoded)
        )
    }

    @Test
    fun `rejects malformed entries`() {
        assertNull(decodePendingDownloadedApk(""))
        assertNull(decodePendingDownloadedApk("com.example"))
        assertNull(decodePendingDownloadedApk("\t/path"))
        assertNull(decodePendingDownloadedApk("com.example\t"))
    }

    @Test
    fun `updating replaces only the matching package entry`() {
        val initial = setOf(
            encodePendingDownloadedApk("com.google.android.youtube", "/Download/yt-old.apkm"),
            encodePendingDownloadedApk("com.reddit.frontpage", "/Download/reddit.apk")
        )

        val replaced = updatePendingDownloadedApkEntries(
            initial,
            "com.google.android.youtube",
            "/Download/yt-new.apkm"
        )
        assertEquals(
            setOf(
                encodePendingDownloadedApk("com.google.android.youtube", "/Download/yt-new.apkm"),
                encodePendingDownloadedApk("com.reddit.frontpage", "/Download/reddit.apk")
            ),
            replaced
        )

        val cleared = updatePendingDownloadedApkEntries(replaced, "com.google.android.youtube", null)
        assertEquals(
            setOf(encodePendingDownloadedApk("com.reddit.frontpage", "/Download/reddit.apk")),
            cleared
        )
    }
}
