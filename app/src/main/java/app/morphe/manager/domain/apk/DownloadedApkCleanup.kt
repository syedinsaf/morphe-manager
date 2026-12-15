/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-manager
 */

package app.morphe.manager.domain.apk

import app.morphe.manager.domain.manager.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal fun encodePendingDownloadedApk(packageName: String, path: String): String =
    "$packageName\t$path"

internal fun decodePendingDownloadedApk(entry: String): Pair<String, String>? {
    val tab = entry.indexOf('\t')
    if (tab <= 0 || tab == entry.lastIndex) return null
    return entry.substring(0, tab) to entry.substring(tab + 1)
}

internal fun updatePendingDownloadedApkEntries(
    entries: Set<String>,
    packageName: String,
    path: String?
): Set<String> {
    val kept = entries.filterTo(mutableSetOf()) { decodePendingDownloadedApk(it)?.first != packageName }
    if (path != null) kept += encodePendingDownloadedApk(packageName, path)
    return kept
}

/** Records [file] as a browser-downloaded APK pending cleanup for [packageName]. */
suspend fun PreferencesManager.recordPendingDownloadedApk(packageName: String, file: File) {
    pendingDownloadedApks.update(
        updatePendingDownloadedApkEntries(pendingDownloadedApks.get(), packageName, file.absolutePath)
    )
}

/** Clears any pending downloaded APK reminder for [packageName]. */
suspend fun PreferencesManager.clearPendingDownloadedApk(packageName: String) {
    val current = pendingDownloadedApks.get()
    val updated = updatePendingDownloadedApkEntries(current, packageName, path = null)
    if (updated != current) pendingDownloadedApks.update(updated)
}

/**
 * Returns the pending downloaded APK file for [packageName] when it still exists on disk, or
 * prunes the stale entry and returns null when it was already removed externally.
 */
suspend fun PreferencesManager.findPendingDownloadedApk(packageName: String): File? {
    val path = pendingDownloadedApks.get()
        .firstNotNullOfOrNull { decodePendingDownloadedApk(it)?.takeIf { (pkg, _) -> pkg == packageName }?.second }
        ?: return null
    val file = File(path)
    val exists = withContext(Dispatchers.IO) { file.isFile && file.length() > 0L }
    if (!exists) {
        clearPendingDownloadedApk(packageName)
        return null
    }
    return file
}

/**
 * Deletes [file] from storage on an IO thread and clears [packageName]'s pending cleanup entry
 * when the file is gone.
 */
suspend fun deleteDownloadedApkFile(
    packageName: String,
    file: File,
    prefs: PreferencesManager
): Boolean {
    val deleted = withContext(Dispatchers.IO) {
        runCatching { !file.exists() || file.delete() }.getOrDefault(false)
    }
    if (deleted) prefs.clearPendingDownloadedApk(packageName)
    return deleted
}
