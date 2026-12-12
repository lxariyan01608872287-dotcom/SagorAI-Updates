package com.rajiya.ai.data

import android.content.Context
import android.os.Build
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val notes: String
)

object AppUpdateChecker {
    private const val VERSION_CHECK_URL =
        "https://raw.githubusercontent.com/lxariyan01608872287-dotcom/SagorAI-Updates/main/version.json"
    private const val DEFAULT_APK_URL =
        "https://github.com/lxariyan01608872287-dotcom/SagorAI-Updates/releases/latest/download/SagorAI.apk"

    fun checkForUpdate(context: Context): AppUpdateInfo? {
        return try {
            val currentVersionCode = getInstalledVersionCode(context)
            val conn = (URL(VERSION_CHECK_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 6000
                useCaches = false
                setRequestProperty("Connection", "close")
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val remoteCode = json.optInt("versionCode", 0)
            val remoteName = json.optString("versionName", "").trim()
            val apkUrl = json.optString("apkUrl", "").trim().ifBlank { DEFAULT_APK_URL }
            val notes = json.optString("notes", "").trim()

            if (remoteCode > currentVersionCode && apkUrl.startsWith("https://")) {
                AppUpdateInfo(
                    versionCode = remoteCode,
                    versionName = remoteName.ifBlank { remoteCode.toString() },
                    apkUrl = apkUrl,
                    notes = notes
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledVersionCode(context: Context): Int {
        val pkgInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode.toInt()
        } else {
            pkgInfo.versionCode
        }
    }
}
