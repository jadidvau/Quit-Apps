package com.example.data.remote

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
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
    @Headers("Accept: application/vnd.github+json")
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String = BuildConfig.GITHUB_OWNER,
        @Path("repo") repo: String = BuildConfig.GITHUB_REPO
    ): GitHubReleaseResponse
}

data class UpdateCheckResult(
    val isUpdateAvailable: Boolean,
    val latestVersion: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val apkDownloadUrl: String?
)

class GitHubUpdateChecker {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val api: GitHubReleasesApi = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubReleasesApi::class.java)

    suspend fun checkLatestRelease(currentVersionName: String): Result<UpdateCheckResult> = runCatching {
        val release = api.getLatestRelease()
        val remoteVersion = release.tagName.trimStart('v', 'V')
        val cleanCurrent = currentVersionName.trimStart('v', 'V')
        val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        val isNewer = compareVersions(remoteVersion, cleanCurrent) > 0
        UpdateCheckResult(
            isUpdateAvailable = isNewer,
            latestVersion = remoteVersion,
            releaseNotes = release.body.orEmpty().ifBlank { "Bug fixes and improvements." },
            releaseUrl = release.htmlUrl,
            apkDownloadUrl = apkAsset?.browserDownloadUrl
        )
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
}
