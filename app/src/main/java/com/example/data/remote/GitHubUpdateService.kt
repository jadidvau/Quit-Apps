package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GitHubAsset(
    val name: String,
    @Json(name = "browser_download_url") val browserDownloadUrl: String,
    val size: Long = 0L
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseResponse(
    @Json(name = "tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String,
    val assets: List<GitHubAsset> = emptyList()
)

interface GitHubReleasesApi {
    // Points to https://api.github.com/repos/jadidvau/Quit-Apps/releases/latest
    @Headers(
        "Accept: application/vnd.github+json",
        "User-Agent: QuitSmoke-App"
    )
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String = BuildConfig.GITHUB_OWNER,
        @Path("repo") repo: String = BuildConfig.GITHUB_REPO
    ): GitHubReleaseResponse
}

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
    data object NetworkError : UpdateCheckOutcome()
}

class GitHubUpdateChecker {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val api: GitHubReleasesApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubReleasesApi::class.java)

    suspend fun checkLatestRelease(currentVersionName: String): UpdateCheckOutcome {
        return try {
            val release = api.getLatestRelease()
            val remoteVersion = release.tagName.trimStart('v', 'V')
            val cleanCurrent = currentVersionName.trimStart('v', 'V')
            val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

            if (compareVersions(remoteVersion, cleanCurrent) > 0) {
                UpdateCheckOutcome.UpdateAvailable(
                    UpdateCheckResult(
                        latestVersion = remoteVersion,
                        currentVersion = cleanCurrent,
                        releaseNotes = release.body.orEmpty().ifBlank { "Bug fixes and improvements." },
                        releaseUrl = release.htmlUrl,
                        apkDownloadUrl = apkAsset?.browserDownloadUrl,
                        apkSizeBytes = apkAsset?.size ?: 0L
                    )
                )
            } else {
                UpdateCheckOutcome.UpToDate(cleanCurrent)
            }
        } catch (e: HttpException) {
            if (e.code() == 404) UpdateCheckOutcome.NoReleaseYet
            else UpdateCheckOutcome.NetworkError
        } catch (_: Exception) {
            UpdateCheckOutcome.NetworkError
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
            // Remove stale cached APKs before downloading
            updatesDir.listFiles()?.forEach { it.delete() }
            val destination = File(updatesDir, "QuitSmoke-v$versionName.apk")

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "QuitSmoke-App")
                .header("Accept", "application/octet-stream")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed with HTTP ${response.code}")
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
