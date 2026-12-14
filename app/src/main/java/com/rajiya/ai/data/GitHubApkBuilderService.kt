package com.rajiya.ai.data

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import java.io.FileOutputStream
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Base64
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

object GitHubApkBuilderService {

    private const val REPO = "lxariyan01608872287-dotcom/SagorAI-Updates"
    private const val WEB_STORE_REPO = "lxariyan01608872287-dotcom/SagorStore"
    private const val WEB_STORE_BASE_URL = "https://lxariyan01608872287-dotcom.github.io/SagorStore"
    private const val WORKFLOW_FILE = "build-custom-app.yml"

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private fun makeSlug(title: String): String {
        val clean = title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(14)
            .ifBlank { "sagor" }
        val suffix = (System.currentTimeMillis() / 1000L).toString().takeLast(5)
        val base = if (clean.first().isLetter()) clean else "app_$clean"
        return "${base}_$suffix"
    }

    suspend fun buildAndDownloadApk(
        context: Context,
        token: String,
        appTitle: String,
        htmlFilePath: String,
        targetRepo: String = REPO,
        licenseKey: String = "OWNER",
        onProgress: (String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val activeRepo = targetRepo.trim().ifBlank { REPO }
        val activeKey = licenseKey.trim().ifBlank { "FREE_TRIAL" }
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(
                Exception("GitHub Token সেট করা নেই। নিচে বা Settings-এ Token সেভ করুন।")
            )
        }
        val htmlFile = File(htmlFilePath)
        if (!htmlFile.exists()) {
            return@withContext Result.failure(Exception("HTML সোর্স ফাইল পাওয়া যায়নি।"))
        }

        val slug = makeSlug(appTitle)
        val htmlB64 = Base64.encodeToString(htmlFile.readBytes(), Base64.NO_WRAP)

        // Step 1: Commit custom_apps/<slug>/index.html
        onProgress("1/4 • কোড GitHub-এ আপলোড হচ্ছে...")
        val contentUrl = "https://api.github.com/repos/$activeRepo/contents/custom_apps/$slug/index.html"
        val putBody = JSONObject()
            .put("message", "Build custom app: $appTitle ($slug)")
            .put("content", htmlB64)
            .put("branch", "main")
            .toString()

        val putReq = Request.Builder()
            .url(contentUrl)
            .header("Authorization", "Bearer $cleanToken")
            .header("Accept", "application/vnd.github+json")
            .put(putBody.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(putReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty().take(180)
                return@withContext Result.failure(Exception("GitHub আপলোড ব্যর্থ (${resp.code}): $err"))
            }
        }

        // Step 2: Trigger workflow_dispatch
        onProgress("2/4 • ক্লাউড APK বিল্ড শুরু হচ্ছে...")
        val dispatchTime = System.currentTimeMillis()
        val dispatchUrl = "https://api.github.com/repos/$activeRepo/actions/workflows/$WORKFLOW_FILE/dispatches"
        val dispatchBody = JSONObject()
            .put("ref", "main")
            .put(
                "inputs",
                JSONObject()
                    .put("app_name", appTitle.take(40))
                    .put("app_slug", slug)
                    .put("license_key", activeKey)
            )
            .toString()

        val dispatchReq = Request.Builder()
            .url(dispatchUrl)
            .header("Authorization", "Bearer $cleanToken")
            .header("Accept", "application/vnd.github+json")
            .post(dispatchBody.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(dispatchReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty().take(180)
                return@withContext Result.failure(Exception("Workflow চালু ব্যর্থ (${resp.code}): Token-এ 'workflow' পারমিশন আছে তো? $err"))
            }
        }

        // Step 3: Poll workflow run status
        onProgress("3/4 • সার্ভার APK কম্পাইল করছে (প্রায় ১ মিনিট)...")
        var runId: Long? = null
        var conclusion = ""
        val runsUrl = "https://api.github.com/repos/$activeRepo/actions/workflows/$WORKFLOW_FILE/runs?per_page=5"

        for (attempt in 1..48) {
            delay(5_000L)
            val runsReq = Request.Builder()
                .url(runsUrl)
                .header("Authorization", "Bearer $cleanToken")
                .header("Accept", "application/vnd.github+json")
                .get()
                .build()

            client.newCall(runsReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val bodyStr = resp.body?.string().orEmpty()
                    val runs = JSONObject(bodyStr).optJSONArray("workflow_runs")
                    if (runs != null && runs.length() > 0) {
                        for (i in 0 until runs.length()) {
                            val r = runs.optJSONObject(i) ?: continue
                            val id = r.optLong("id", 0L)
                            val status = r.optString("status")
                            val conc = r.optString("conclusion")
                            val createdIso = r.optString("created_at")
                            val createdMs = parseIsoTime(createdIso)
                            if (runId == null && createdMs >= dispatchTime - 20_000L) {
                                runId = id
                            }
                            if (runId == id) {
                                onProgress("3/4 • বিল্ড চলছে: $status (${attempt * 5}s)...")
                                if (status == "completed") {
                                    conclusion = conc
                                }
                                break
                            }
                        }
                    }
                }
            }
            if (conclusion.isNotEmpty()) break
        }

        if (conclusion != "success") {
            return@withContext Result.failure(
                Exception(
                    if (conclusion.isEmpty()) "বিল্ড সময়সীমা শেষ হয়েছে। কিছুক্ষণ পর আবার চেষ্টা করুন।"
                    else "APK বিল্ড ব্যর্থ হয়েছে ($conclusion)।"
                )
            )
        }

        // Step 4: Download APK from GitHub Release
        onProgress("4/4 • তৈরি হওয়া APK ডাউনলোড হচ্ছে...")
        val releaseUrl = "https://api.github.com/repos/$REPO/releases/tags/app-$slug"
        var assetApiUrl = ""
        var browserUrl = ""

        val relReq = Request.Builder()
            .url(releaseUrl)
            .header("Authorization", "Bearer $cleanToken")
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()

        client.newCall(relReq).execute().use { resp ->
            if (resp.isSuccessful) {
                val relObj = JSONObject(resp.body?.string().orEmpty())
                val assets = relObj.optJSONArray("assets")
                if (assets != null && assets.length() > 0) {
                    val asset = assets.optJSONObject(0)
                    assetApiUrl = asset?.optString("url").orEmpty()
                    browserUrl = asset?.optString("browser_download_url").orEmpty()
                }
            }
        }

        val downloadTarget = assetApiUrl.ifBlank { browserUrl }
        if (downloadTarget.isBlank()) {
            return@withContext Result.failure(Exception("রিলিজ APK লিংক পাওয়া যায়নি।"))
        }

        val dlReqBuilder = Request.Builder()
            .url(downloadTarget)
            .header("Authorization", "Bearer $cleanToken")
        if (assetApiUrl.isNotBlank()) {
            dlReqBuilder.header("Accept", "application/octet-stream")
        }

        val outFile = File(context.cacheDir, "$slug.apk")
        client.newCall(dlReqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                return@withContext Result.failure(Exception("APK ডাউনলোড ব্যর্থ (${resp.code})"))
            }
            resp.body?.byteStream()?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        if (!outFile.exists() || outFile.length() < 50_000L) {
            return@withContext Result.failure(Exception("ডাউনলোড করা APK ফাইলটি অসম্পূর্ণ।"))
        }

        Result.success(outFile)
    }

    private fun parseIsoTime(iso: String): Long {
        return try {
            java.time.Instant.parse(iso).toEpochMilli()
        } catch (_: Exception) {
            0L
        }
    }

    suspend fun publishWebApp(
        token: String,
        appTitle: String,
        htmlFilePath: String,
        onProgress: (String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(
                Exception("GitHub Token সেট করা নেই। নিচে বা Settings-এ Token সেভ করুন।")
            )
        }
        val htmlFile = File(htmlFilePath)
        if (!htmlFile.exists()) {
            return@withContext Result.failure(Exception("HTML সোর্স ফাইল পাওয়া যায়নি।"))
        }

        val slug = makeSlug(appTitle)
        val htmlB64 = Base64.encodeToString(htmlFile.readBytes(), Base64.NO_WRAP)
        onProgress("🌐 GitHub Pages-এ ওয়েবসাইট পাবলিশ হচ্ছে...")
        val contentUrl = "https://api.github.com/repos/$WEB_STORE_REPO/contents/apps/$slug/index.html"
        val putBody = JSONObject()
            .put("message", "Publish web app: $appTitle ($slug)")
            .put("content", htmlB64)
            .put("branch", "main")
            .toString()

        val putReq = Request.Builder()
            .url(contentUrl)
            .header("Authorization", "Bearer $cleanToken")
            .header("Accept", "application/vnd.github+json")
            .put(putBody.toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(putReq).execute().use { resp ->
            if (!resp.isSuccessful) {
                val err = resp.body?.string().orEmpty().take(180)
                return@withContext Result.failure(Exception("Web পাবলিশ ব্যর্থ (${resp.code}): $err"))
            }
        }
        Result.success("$WEB_STORE_BASE_URL/apps/$slug/")
    }

    fun installApk(context: Context, apkFile: File) {
        if (!apkFile.exists()) {
            Toast.makeText(context, "APK ফাইল পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            Toast.makeText(
                context,
                "প্রথমে 'Allow from this source' অন করে আবার Install চাপুন",
                Toast.LENGTH_LONG
            ).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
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

    fun exportApkToDownloads(context: Context, appTitle: String, apkFile: File): Pair<Boolean, String> {
        if (!apkFile.exists()) return false to "APK ফাইল পাওয়া যায়নি।"
        val cleanName = appTitle.replace(Regex("[^a-zA-Z0-9_-]+"), "_").trim('_').ifBlank { "SagorApp" }
        val fileName = "${cleanName}_${System.currentTimeMillis() / 1000}.apk"
        return try {
            val bytes = apkFile.readBytes()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return false to "Downloads-এ ফাইল তৈরি করা যায়নি।"
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                true to "Downloads/$fileName সেভ হয়েছে!"
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                dir.mkdirs()
                FileOutputStream(File(dir, fileName)).use { it.write(bytes) }
                true to "Downloads/$fileName সেভ হয়েছে!"
            }
        } catch (e: Exception) {
            false to (e.localizedMessage ?: "APK সেভ ব্যর্থ হয়েছে।")
        }
    }

    fun shareApk(context: Context, appTitle: String, apkFile: File) {
        if (!apkFile.exists()) {
            Toast.makeText(context, "APK ফাইল পাওয়া যায়নি", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$appTitle.apk")
                putExtra(Intent.EXTRA_TEXT, "$appTitle — Built with SAGOR AI")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Share APK").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Toast.makeText(context, e.localizedMessage ?: "Share failed", Toast.LENGTH_SHORT).show()
        }
    }
}
