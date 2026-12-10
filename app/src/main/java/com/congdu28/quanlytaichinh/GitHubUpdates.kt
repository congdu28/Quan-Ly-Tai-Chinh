package com.congdu28.quanlytaichinh

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

private const val REPOSITORY = "congdu28/Quan-Ly-Tai-Chinh"
private const val API_URL = "https://api.github.com/repos/$REPOSITORY/releases/latest"
private const val MAX_APK_BYTES = 150L * 1024 * 1024
private val releaseTag = Regex("v[0-9]+(?:\\.[0-9]+){1,2}")
private val assetDigest = Regex("sha256:[0-9a-f]{64}")
private val trustedHosts = setOf("api.github.com", "github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")

internal data class AppUpdate(val versionName: String, val versionCode: Int, val apk: ReleaseAsset, val notes: String = "")
internal data class ReleaseAsset(val url: String, val size: Long, val sha256: String)
internal class InvalidUpdate : IOException()

internal fun readGitHubUpdate(release: JSONObject, currentCode: Int, readText: (String) -> String): AppUpdate? {
    val tag = release.optString("tag_name")
    if (!releaseTag.matches(tag) || release.optBoolean("draft") || release.optBoolean("prerelease")) return null
    val assets = release.optJSONArray("assets") ?: return null
    fun findAsset(name: String, maxBytes: Long): ReleaseAsset? {
        val matches = (0 until assets.length()).mapNotNull(assets::optJSONObject).filter { it.optString("name") == name }
        val asset = matches.singleOrNull() ?: return null
        val url = "https://github.com/$REPOSITORY/releases/download/$tag/$name"
        val size = asset.optLong("size")
        val digest = asset.optString("digest").lowercase()
        if (asset.optString("browser_download_url") != url || size !in 1..maxBytes || !assetDigest.matches(digest)) throw InvalidUpdate()
        return ReleaseAsset(url, size, digest.removePrefix("sha256:"))
    }
    if (tag in setOf("v1.0", "v1.1", "v1.2")) return null
    val metadata = findAsset("update.json", 4096) ?: throw InvalidUpdate()
    val text = readText(metadata.url)
    val bytes = text.toByteArray(Charsets.UTF_8)
    if (bytes.size.toLong() != metadata.size || bytes.sha256() != metadata.sha256) throw InvalidUpdate()
    val data = JSONObject(text)
    val name = data.optString("versionName")
    val code = data.opt("versionCode") as? Int ?: throw InvalidUpdate()
    if (name != tag.removePrefix("v") || code <= 0) throw InvalidUpdate()
    if (code <= currentCode) return null
    val apk = findAsset("Quan-Ly-Tai-Chinh-$tag.apk", MAX_APK_BYTES) ?: throw InvalidUpdate()
    val notes = release.optString("body").removePrefix("\uFEFF").trim()
    return AppUpdate(name, code, apk, notes)
}

internal suspend fun latestGitHubUpdate(): AppUpdate? = withContext(Dispatchers.IO) {
    try {
        val release = JSONObject(readText(API_URL, 256 * 1024))
        readGitHubUpdate(release, BuildConfig.VERSION_CODE) { readText(it, 4096) }
    } catch (_: JSONException) {
        throw InvalidUpdate()
    }
}

internal suspend fun downloadGitHubUpdate(context: Context, update: AppUpdate, progress: (Int) -> Unit): File =
    withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "app-updates")
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create update cache")
        val ready = File(directory, "finance-update.apk")
        if (ready.length() == update.apk.size && ready.inputStream().use { it.sha256() } == update.apk.sha256) {
            if (!matchesRunningApp(context, ready, update)) throw InvalidUpdate()
            progress(100)
            return@withContext ready
        }
        directory.listFiles()?.filter { it.name.endsWith(".part") }?.forEach(File::delete)
        val partial = File.createTempFile("update-", ".part", directory)
        val coroutine = currentCoroutineContext()
        try {
            val hash = MessageDigest.getInstance("SHA-256")
            var received = 0L
            var lastProgress = -1
            withHttps(update.apk.url) { input ->
                partial.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        coroutine.ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        received += read
                        if (received > update.apk.size) throw InvalidUpdate()
                        output.write(buffer, 0, read)
                        hash.update(buffer, 0, read)
                        val percent = (received * 100 / update.apk.size).toInt()
                        if (percent != lastProgress) {
                            progress(percent)
                            lastProgress = percent
                        }
                    }
                }
            }
            if (received != update.apk.size || hash.digest().hex() != update.apk.sha256) throw InvalidUpdate()
            // The package manager expects the archive path to end in .apk for metadata inspection.
            Files.move(partial.toPath(), ready.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            if (!matchesRunningApp(context, ready, update)) {
                ready.delete()
                throw InvalidUpdate()
            }
            ready
        } finally {
            partial.delete()
        }
    }

@Suppress("DEPRECATION")
internal fun matchesRunningApp(context: Context, apk: File, update: AppUpdate): Boolean {
    val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    val manager = context.packageManager
    val candidate = manager.getPackageArchiveInfo(apk.absolutePath, flags) ?: return false
    if (candidate.packageName != context.packageName || candidate.versionName != update.versionName ||
        PackageInfoCompat.getLongVersionCode(candidate) != update.versionCode.toLong()) return false
    val current = manager.getPackageInfo(context.packageName, flags)
    val expectedSignatures = current.signers()
    return expectedSignatures.isNotEmpty() && candidate.signers() == expectedSignatures
}

@Suppress("DEPRECATION")
private fun PackageInfo.signers(): Set<Signature> = if (Build.VERSION.SDK_INT >= 28) {
    signingInfo?.apkContentsSigners?.toSet().orEmpty()
} else {
    signatures?.toSet().orEmpty()
}

private fun readText(url: String, limit: Int): String = withHttps(url) { input ->
    val bytes = input.readNBytesCompat(limit + 1)
    if (bytes.size > limit) throw InvalidUpdate()
    bytes.toString(Charsets.UTF_8)
}

private fun InputStream.readNBytesCompat(limit: Int): ByteArray {
    val bytes = ByteArray(limit)
    var offset = 0
    while (offset < limit) {
        val read = read(bytes, offset, limit - offset)
        if (read < 0) break
        offset += read
    }
    return bytes.copyOf(offset)
}

private fun <T> withHttps(url: String, consume: (InputStream) -> T): T {
    var target = URI.create(url)
    repeat(6) {
        if (target.scheme != "https" || target.host !in trustedHosts || target.userInfo != null || target.port !in setOf(-1, 443)) throw InvalidUpdate()
        val connection = target.toURL().openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 12_000
        connection.readTimeout = 20_000
        connection.setRequestProperty("User-Agent", "QuanLyTaiChinh-Android/${BuildConfig.VERSION_NAME}")
        if (target.host == "api.github.com") connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            when (val status = connection.responseCode) {
                200 -> return connection.inputStream.buffered().use(consume)
                301, 302, 303, 307, 308 -> {
                    val location = connection.getHeaderField("Location") ?: throw InvalidUpdate()
                    target = try { target.resolve(location) } catch (_: IllegalArgumentException) { throw InvalidUpdate() }
                }
                else -> throw IOException("GitHub returned HTTP $status")
            }
        } finally {
            connection.disconnect()
        }
    }
    throw InvalidUpdate()
}

private fun InputStream.sha256(): String {
    val hash = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val read = read(buffer)
        if (read < 0) return hash.digest().hex()
        hash.update(buffer, 0, read)
    }
}

private fun ByteArray.sha256() = MessageDigest.getInstance("SHA-256").digest(this).hex()
private fun ByteArray.hex(): String = joinToString("") { "%02x".format(it.toInt() and 0xff) }
