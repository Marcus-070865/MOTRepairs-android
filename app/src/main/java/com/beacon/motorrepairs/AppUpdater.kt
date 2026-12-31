package com.beacon.motorrepairs

import android.app.DownloadManager
import android.content.*
import android.database.Cursor
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(val tagName: String, val notes: String, val apkUrl: String?, val htmlUrl: String)

class AppUpdater(private val context: Context) {
    private val repoOwner = "Marcus-070865"
    private val repoName = "MOTRepairs-android"

    suspend fun checkLatestRelease(): Result<ReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://api.github.com/repos/$repoOwner/$repoName/releases/latest")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MotorRepairs-Android")
            }
            val code = conn.responseCode
            if (code !in 200..299) error("GitHub HTTP $code")
            val json = JsonParser.parseString(conn.inputStream.bufferedReader().use { it.readText() }).asJsonObject
            val tag = json.get("tag_name")?.asString ?: "v1.0"
            val body = json.get("body")?.asString?.takeIf { it.isNotBlank() } ?: "Latest MotorRepairs release from GitHub."
            val htmlUrl = json.get("html_url")?.asString ?: "https://github.com/$repoOwner/$repoName/releases"
            var apkUrl: String? = null
            json.getAsJsonArray("assets")?.forEach { el ->
                val obj = el.asJsonObject
                val name = obj.get("name")?.asString ?: ""
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = obj.get("browser_download_url")?.asString
                }
            }
            ReleaseInfo(tag, body, apkUrl, htmlUrl)
        }
    }

    suspend fun downloadAndInstallApk(apkUrl: String) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, "Downloading MotorRepairs APK...", Toast.LENGTH_SHORT).show()
        }
        val destFile = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "MotorRepairs-latest.apk")
        if (destFile.exists()) destFile.delete()
        val req = DownloadManager.Request(Uri.parse(apkUrl)).apply {
            setTitle("MotorRepairs Update")
            setDescription("Downloading latest release APK")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationUri(Uri.fromFile(destFile))
            setAllowedOverMetered(true)
        }
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = dm.enqueue(req)
        withContext(Dispatchers.IO) {
            var done = false
            while (!done) {
                Thread.sleep(700)
                val q = DownloadManager.Query().setFilterById(id)
                val c: Cursor = dm.query(q)
                if (c.moveToFirst()) {
                    val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    if (status == DownloadManager.STATUS_SUCCESSFUL) {
                        done = true
                        withContext(Dispatchers.Main) { installApk(destFile) }
                    } else if (status == DownloadManager.STATUS_FAILED) {
                        done = true
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "APK download failed", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                c.close()
            }
        }
    }

    private fun installApk(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
