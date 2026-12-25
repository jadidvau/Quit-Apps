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

data class UpdateCheckResult(
    val latestVersion: String,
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
 * Reflection-free GitHub Releases updater using OkHttpClient + org.json.JSONObject.
 * Immune to R8/ProGuard metadata stripping in signed Release APKs.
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
        currentVersionName: String
    ): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        if (!hasActiveNetwork(context)) {
            return@withContext UpdateCheckOutcome.Error("No internet connection")
        }

        val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
        try {
            val request = Request.Builder()
                .url(apiUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", ACCEPT_GITHUB_JSON)
                .build()

            client.newCall(request).execute().use { response ->
                val code = response.code
                if (code == 404) {
                    return@withContext UpdateCheckOutcome.NoReleaseYet
                }
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckOutcome.Error("Update check failed (HTTP $code)")
                }

                val bodyString = response.body?.string().orEmpty()
                if (bodyString.isBlank()) {
                    return@withContext UpdateCheckOutcome.Error("Update check failed (Empty response)")
                }

                val json = JSONObject(bodyString)
                val tagName = json.optString("tag_name", "").trim()
                if (tagName.isEmpty()) {
                    return@withContext UpdateCheckOutcome.NoReleaseYet
                }

                val remoteVersion = tagName.trimStart('v', 'V')
                val cleanCurrent = currentVersionName.trimStart('v', 'V')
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
