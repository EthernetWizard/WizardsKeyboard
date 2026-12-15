package com.ethernetwizard.wizardskeyboard.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.ethernetwizard.wizardskeyboard.BuildConfig
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateCheckResult {
    data class UpToDate(val latestTag: String) : UpdateCheckResult()
    data class UpdateAvailable(
        val latestTag: String,
        val title: String,
        val assetApiUrl: String,
        val assetName: String,
        val sizeBytes: Long
    ) : UpdateCheckResult()
    data object AuthRequired : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

/**
 * Debug-only in-app GitHub Releases updater.
 * Runs exclusively on explicit user tap inside MainActivity (never from the IME service).
 * Production release builds omit INTERNET permission completely.
 */
object InAppUpdater {
    private const val RELEASES_API = "https://api.github.com/repos/EthernetWizard/WizardsKeyboard/releases?per_page=5"
    private const val PREFS_NAME = "wizards_dev_updater"
    private const val KEY_TOKEN = "github_ro_token"

    fun loadToken(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TOKEN, "") ?: ""
    }

    fun saveToken(context: Context, token: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_TOKEN, token.trim()).apply()
    }

    fun checkLatestRelease(currentVersion: String, token: String): UpdateCheckResult {
        if (!BuildConfig.DEBUG) {
            return UpdateCheckResult.Error("In-app updates are disabled in offline release builds.")
        }
        return try {
            val conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "WizardsKeyboard/${BuildConfig.VERSION_NAME}")
                if (token.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${token.trim()}")
                }
            }
            val code = conn.responseCode
            if (code == 401 || code == 403 || code == 404) {
                conn.disconnect()
                return UpdateCheckResult.AuthRequired
            }
            if (code !in 200..299) {
                conn.disconnect()
                return UpdateCheckResult.Error("GitHub returned HTTP $code")
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val arr = JSONArray(body)
            if (arr.length() == 0) {
                return UpdateCheckResult.UpToDate("v$currentVersion")
            }

            val latest = arr.getJSONObject(0)
            val tag = latest.getString("tag_name")
            val title = latest.optString("name", tag)
            val normalizedLatest = tag.removePrefix("v").trim()
            val normalizedCurrent = currentVersion.removePrefix("v").trim()

            if (normalizedLatest == normalizedCurrent) {
                return UpdateCheckResult.UpToDate(tag)
            }

            val assets = latest.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk")) {
                        return UpdateCheckResult.UpdateAvailable(
                            latestTag = tag,
                            title = title,
                            assetApiUrl = a.getString("url"),
                            assetName = name,
                            sizeBytes = a.optLong("size", 0L)
                        )
                    }
                }
            }
            UpdateCheckResult.Error("Release $tag has no APK asset attached.")
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Network check failed")
        }
    }

    fun downloadApk(
        context: Context,
        assetApiUrl: String,
        token: String,
        onProgress: (Int) -> Unit
    ): Result<File> {
        return try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "wizards-keyboard-latest.apk")

            // GitHub API returns a 302 redirect to a signed S3 URL; handle redirect manually
            // so the Authorization header is not leaked to S3 (which S3 rejects with 400).
            var currentUrl = assetApiUrl
            var redirectCount = 0
            var conn: HttpURLConnection
            while (true) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("User-Agent", "WizardsKeyboard/${BuildConfig.VERSION_NAME}")
                    if (redirectCount == 0) {
                        setRequestProperty("Accept", "application/octet-stream")
                        if (token.isNotBlank()) {
                            setRequestProperty("Authorization", "Bearer ${token.trim()}")
                        }
                    }
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank() || redirectCount >= 5) {
                        return Result.failure(IllegalStateException("Invalid download redirect"))
                    }
                    currentUrl = loc
                    redirectCount++
                } else {
                    break
                }
            }

            if (conn.responseCode !in 200..299) {
                val errCode = conn.responseCode
                conn.disconnect()
                return Result.failure(IllegalStateException("Download failed (HTTP $errCode)"))
            }

            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
            }
            conn.disconnect()
            onProgress(100)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchApkInstaller(context: Context, apkFile: File): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return "Enable 'Allow from this source' for Wizards Keyboard, then tap Download & Install again."
        }

        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return null
    }
}
