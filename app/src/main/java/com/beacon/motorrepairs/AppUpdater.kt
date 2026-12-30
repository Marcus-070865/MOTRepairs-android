package com.beacon.motorrepairs

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkUrl: String?,
    val htmlUrl: String
)

private data class GitHubReleaseDto(
    val tag_name: String?,
    val name: String?,
    val body: String?,
    val html_url: String?,
    val assets: List<GitHubAssetDto>?
)

private data class GitHubAssetDto(
    val name: String?,
    val browser_download_url: String?
)

class AppUpdater(private val context: Context) {
    private val gson = Gson()
    private val repoSlug = "Marcus-070865/MOTRepairs-android"

    suspend fun checkLatestRelease(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val apiUrl = "https://" + "https://github.com"
            val fallbackHtml = "https://" + "https://github.com"
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MotorRepairs-Android")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                error("GitHub Releases returned HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val dto = gson.fromJson(body, GitHubReleaseDto::class.java)
            val apkAsset = dto.assets?.firstOrNull { it.name?.endsWith(".apk", ignoreCase = true) == true }
            ReleaseInfo(
                tagName = dto.tag_name ?: "v1.0",
                title = dto.name?.ifBlank { dto.tag_name } ?: "Latest Release",
                notes = dto.body ?: "Bug fixes and improvements.",
                apkUrl = apkAsset?.browser_download_url,
                htmlUrl = dto.html_url ?: fallbackHtml
            )
        }
    }

    suspend fun downloadAndInstallApk(apkUrl: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(settingsIntent)
                error("Please enable 'Allow from this source' and tap Update again.")
            }

            val outDir = File(context.cacheDir, "apk_updates").apply { mkdirs() }
            val apkFile = File(outDir, "MotorRepairs-update.apk")

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("User-Agent", "MotorRepairs-Android")
            }
            conn.inputStream.use { input ->
                apkFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
        }
    }
}
