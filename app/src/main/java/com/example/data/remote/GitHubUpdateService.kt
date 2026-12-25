package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class VersionManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String,
    val sizeBytes: Long
)

data class UpdateCheckResult(
    val latestVersion: String,
    val latestVersionCode: Int,
    val currentVersion: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long
)

sealed class UpdateCheckOutcome {
    data class UpdateAvailable(val result: UpdateCheckResult) : UpdateCheckOutcome()
    data class UpToDate(val version: String) : UpdateCheckOutcome()
    data object NoReleaseYet : UpdateCheckOutcome()
    data class Error(val message: String) : UpdateCheckOutcome()
}

/**
 * Zero-rate-limit GitHub Releases updater.
 * Primary: static CDN asset https://github.com/jadidvau/Quit-Apps/releases/latest/download/version.json
 * Secondary fallback: https://api.github.com/repos/jadidvau/Quit-Apps/releases/latest
 * Reflection-free (OkHttp + org.json) so R8/ProGuard cannot break Release APKs.
 */
class GitHubUpdateChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val downloadClient = client.newBuilder()
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun checkLatestRelease(
        context: Context,
        currentVersionName: String,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        if (!hasActiveNetwork(context)) {
            return@withContext UpdateCheckOutcome.Error("No internet connection")
        }

        val cleanCurrent = currentVersionName.trimStart('v', 'V')

        // 1. Primary: Static version.json on GitHub Releases CDN (no API rate limit)
        val primaryOutcome = checkViaVersionJson(cleanCurrent, currentVersionCode)
        if (primaryOutcome is UpdateCheckOutcome.UpdateAvailable ||
            primaryOutcome is UpdateCheckOutcome.UpToDate
        ) {
            return@withContext primaryOutcome
        }

        // 2. Secondary fallback: api.github.com (only used when version.json is missing/unreachable)
        val fallbackOutcome = checkViaGitHubApi(cleanCurrent)
        return@withContext when (fallbackOutcome) {
            is UpdateCheckOutcome.UpdateAvailable,
            is UpdateCheckOutcome.UpToDate -> fallbackOutcome
            UpdateCheckOutcome.NoReleaseYet -> primaryOutcome.takeIf { it is UpdateCheckOutcome.Error }
                ?: UpdateCheckOutcome.NoReleaseYet
            is UpdateCheckOutcome.Error -> {
                // Prefer showing the primary CDN failure reason unless primary was just 404
                if (primaryOutcome is UpdateCheckOutcome.Error) primaryOutcome else fallbackOutcome
            }
        }
    }

    private fun checkViaVersionJson(
        cleanCurrent: String,
        currentVersionCode: Int
    ): UpdateCheckOutcome {
        val versionJsonUrl =
            "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest/download/version.json"
        return try {
            val request = Request.Builder()
                .url(versionJsonUrl)
                .header("User-Agent", USER_AGENT)
                .header("Cache-Control", "no-cache")
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                val code = response.code
                if (code == 404) {
                    return UpdateCheckOutcome.NoReleaseYet
                }
                if (!response.isSuccessful) {
                    return UpdateCheckOutcome.Error("Update check failed (HTTP $code)")
                }

                val bodyString = response.body?.string().orEmpty()
                if (bodyString.isBlank()) {
                    return UpdateCheckOutcome.Error("Update check failed (Empty manifest)")
                }

                val manifest = parseVersionManifest(bodyString)
                    ?: return UpdateCheckOutcome.Error("Update check failed (Invalid version.json)")

                val remoteVersion = manifest.versionName.trimStart('v', 'V')
                val isNewerByCode = manifest.versionCode > currentVersionCode
                val isNewerBySemver = compareVersions(remoteVersion, cleanCurrent) > 0

                if (isNewerByCode || isNewerBySemver) {
                    val releasePageUrl =
                        "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/tag/v$remoteVersion"
                    UpdateCheckOutcome.UpdateAvailable(
                        UpdateCheckResult(
                            latestVersion = remoteVersion,
                            latestVersionCode = manifest.versionCode,
                            currentVersion = cleanCurrent,
                            releaseNotes = manifest.changelog.ifBlank { "Bug fixes and improvements." },
                            releaseUrl = releasePageUrl,
                            apkDownloadUrl = manifest.apkUrl.ifBlank { null },
                            apkSizeBytes = manifest.sizeBytes
                        )
                    )
                } else {
                    UpdateCheckOutcome.UpToDate(cleanCurrent)
                }
            }
        } catch (e: Exception) {
            val shortReason = e.javaClass.simpleName.ifBlank { "Network error" }
            UpdateCheckOutcome.Error("Update check failed ($shortReason)")
        }
    }

    private fun parseVersionManifest(rawJson: String): VersionManifest? {
        return runCatching {
            val json = JSONObject(rawJson)
            val versionName = json.optString("versionName", "").trim()
            val versionCode = json.optInt("versionCode", 0)
            if (versionName.isEmpty() && versionCode <= 0) return null
            VersionManifest(
                versionCode = versionCode,
                versionName = versionName.ifEmpty { "0.0.0" },
                apkUrl = json.optString("apkUrl", "").trim(),
                changelog = json.optString("changelog", "").trim(),
                sizeBytes = json.optLong("sizeBytes", 0L).coerceAtLeast(0L)
            )
        }.getOrNull()
    }

    private fun checkViaGitHubApi(cleanCurrent: String): UpdateCheckOutcome {
        val apiUrl =
            "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
        return try {
            val request = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", USER_AGENT)
                .header("Cache-Control", "no-cache")
                .header("Accept", ACCEPT_GITHUB_JSON)
                .build()

            client.newCall(request).execute().use { response ->
                val code = response.code
                if (code == 404) {
                    return UpdateCheckOutcome.NoReleaseYet
                }
                if (!response.isSuccessful) {
                    return UpdateCheckOutcome.Error("Update check failed (HTTP $code)")
                }

                val bodyString = response.body?.string().orEmpty()
                if (bodyString.isBlank()) {
                    return UpdateCheckOutcome.Error("Update check failed (Empty response)")
                }

                val json = JSONObject(bodyString)
                val tagName = json.optString("tag_name", "").trim()
                if (tagName.isEmpty()) {
                    return UpdateCheckOutcome.NoReleaseYet
                }

                val remoteVersion = tagName.trimStart('v', 'V')
                val releaseNotes = json.optString("body", "").ifBlank { "Bug fixes and improvements." }
                val htmlUrl = json.optString(
                    "html_url",
                    "https://github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
                )

                var apkUrl: String? = null
                var apkSize = 0L
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "").ifBlank { null }
                            apkSize = asset.optLong("size", 0L)
                            break
                        }
                    }
                }

                if (compareVersions(remoteVersion, cleanCurrent) > 0) {
                    UpdateCheckOutcome.UpdateAvailable(
                        UpdateCheckResult(
                            latestVersion = remoteVersion,
                            latestVersionCode = 0,
                            currentVersion = cleanCurrent,
                            releaseNotes = releaseNotes,
                            releaseUrl = htmlUrl,
                            apkDownloadUrl = apkUrl,
                            apkSizeBytes = apkSize
                        )
                    )
                } else {
                    UpdateCheckOutcome.UpToDate(cleanCurrent)
                }
            }
        } catch (e: Exception) {
            val shortReason = e.javaClass.simpleName.ifBlank { "Network error" }
            UpdateCheckOutcome.Error("Update check failed ($shortReason)")
        }
    }

    suspend fun downloadApk(
        context: Context,
        url: String,
        versionName: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            updatesDir.listFiles()?.forEach { it.delete() }
            val destination = File(updatesDir, "QuitSmoke-v$versionName.apk")

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/octet-stream")
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: error("Empty download response")
                val totalBytes = body.contentLength()

                body.byteStream().use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        var downloaded = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            } else {
                                onProgress(-1f)
                            }
                        }
                        output.flush()
                    }
                }
            }
            onProgress(1f)
            destination
        }
    }

    private fun hasActiveNetwork(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun compareVersions(remote: String, current: String): Int {
        val rParts = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r.compareTo(c)
        }
        return 0
    }

    companion object {
        const val USER_AGENT = "QuitSmoke-Android-App"
        const val ACCEPT_GITHUB_JSON = "application/vnd.github+json"

        /**
         * Launches the system installer for an in-place upgrade over the existing app,
         * preserving Room DB & DataStore user progress.
         */
        fun launchApkInstaller(context: Context, apkFile: File): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(settingsIntent) }
                return false
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching {
                context.startActivity(installIntent)
                true
            }.getOrDefault(false)
        }
    }
}
