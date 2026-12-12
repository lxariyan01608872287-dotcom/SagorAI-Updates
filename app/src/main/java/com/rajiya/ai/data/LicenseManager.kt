package com.rajiya.ai.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

sealed class LicenseCheckResult {
    data class Valid(val key: String, val isMaster: Boolean) : LicenseCheckResult()
    data class Invalid(val reason: String) : LicenseCheckResult()
    data class NetworkError(val reason: String) : LicenseCheckResult()
}

data class LicenseSnapshot(
    val isLocked: Boolean,
    val isLicensed: Boolean,
    val remainingTrialSeconds: Long
)

class LicenseManager(context: Context) {

    private val prefs: SharedPreferences = createPrefs(context)

    private fun createPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "rajiya_license_prefs",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            context.getSharedPreferences("rajiya_license_fallback", Context.MODE_PRIVATE)
        }
    }

    init {
        if (!prefs.contains(KEY_TRIAL_START_MS)) {
            prefs.edit().putLong(KEY_TRIAL_START_MS, System.currentTimeMillis()).apply()
        }
    }

    fun getSavedLicenseKey(): String =
        prefs.getString(KEY_SAVED_LICENSE, "")?.trim().orEmpty()

    fun clearSavedLicense() {
        prefs.edit().remove(KEY_SAVED_LICENSE).apply()
    }

    fun getSnapshot(): LicenseSnapshot {
        val savedKey = getSavedLicenseKey()
        if (savedKey.isNotBlank()) {
            return LicenseSnapshot(
                isLocked = false,
                isLicensed = true,
                remainingTrialSeconds = 0L
            )
        }

        if (prefs.getBoolean(KEY_TRIAL_EXPIRED, false)) {
            return LicenseSnapshot(
                isLocked = true,
                isLicensed = false,
                remainingTrialSeconds = 0L
            )
        }

        val startMs = prefs.getLong(KEY_TRIAL_START_MS, System.currentTimeMillis())
        val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
        val remainingMs = (TRIAL_DURATION_MS - elapsedMs).coerceAtLeast(0L)

        if (remainingMs <= 0L) {
            prefs.edit().putBoolean(KEY_TRIAL_EXPIRED, true).apply()
            return LicenseSnapshot(
                isLocked = true,
                isLicensed = false,
                remainingTrialSeconds = 0L
            )
        }

        return LicenseSnapshot(
            isLocked = false,
            isLicensed = false,
            remainingTrialSeconds = (remainingMs + 999L) / 1000L
        )
    }

    suspend fun activateLicense(rawKey: String): LicenseCheckResult = withContext(Dispatchers.IO) {
        val candidate = rawKey.trim().uppercase()
        if (candidate.isBlank()) {
            return@withContext LicenseCheckResult.Invalid("Please enter a valid License Key.")
        }

        if (candidate == MASTER_LICENSE_KEY) {
            prefs.edit().putString(KEY_SAVED_LICENSE, candidate).apply()
            return@withContext LicenseCheckResult.Valid(candidate, isMaster = true)
        }

        when (val fetch = fetchRemoteLicenseKeys()) {
            is RemoteFetch.Success -> {
                if (candidate in fetch.activeKeys) {
                    prefs.edit().putString(KEY_SAVED_LICENSE, candidate).apply()
                    LicenseCheckResult.Valid(candidate, isMaster = false)
                } else {
                    LicenseCheckResult.Invalid("Invalid or deactivated License Key. Contact SK SAGOR.")
                }
            }
            is RemoteFetch.Failure -> {
                LicenseCheckResult.NetworkError(fetch.message)
            }
        }
    }

    /**
     * Checks GitHub licenses.json when online: if the user's saved key was removed or deactivated,
     * revokes local access immediately and locks the app.
     */
    suspend fun revalidateSavedLicense(): Boolean = withContext(Dispatchers.IO) {
        val saved = getSavedLicenseKey().uppercase()
        if (saved.isBlank() || saved == MASTER_LICENSE_KEY) return@withContext true

        when (val fetch = fetchRemoteLicenseKeys()) {
            is RemoteFetch.Success -> {
                if (saved in fetch.activeKeys) {
                    true
                } else {
                    clearSavedLicense()
                    prefs.edit().putBoolean(KEY_TRIAL_EXPIRED, true).apply()
                    false
                }
            }
            is RemoteFetch.Failure -> {
                // Keep current state when offline; only revoke when remote list explicitly confirms removal
                true
            }
        }
    }

    private sealed class RemoteFetch {
        data class Success(val activeKeys: Set<String>) : RemoteFetch()
        data class Failure(val message: String) : RemoteFetch()
    }

    private fun fetchRemoteLicenseKeys(): RemoteFetch {
        var conn: HttpsURLConnection? = null
        return try {
            val url = URL("$LICENSES_JSON_URL?t=${System.currentTimeMillis()}")
            conn = (url.openConnection() as HttpsURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Cache-Control", "no-cache")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return RemoteFetch.Failure("Could not verify license server (HTTP $code). Check internet & retry.")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            val arr = root.optJSONArray("licenses")
            val active = mutableSetOf<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val k = obj.optString("key", "").trim().uppercase()
                    val isActive = obj.optBoolean("active", true)
                    if (k.isNotBlank() && isActive) {
                        active.add(k)
                    }
                }
            }
            RemoteFetch.Success(active)
        } catch (_: Exception) {
            RemoteFetch.Failure("Internet connection required to verify your License Key.")
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        const val TRIAL_DURATION_MS = 10L * 60L * 1000L // 10 minutes
        private const val KEY_TRIAL_START_MS = "trial_start_ms"
        private const val KEY_TRIAL_EXPIRED = "trial_expired_forever"
        private const val KEY_SAVED_LICENSE = "saved_license_key"
        private const val MASTER_LICENSE_KEY = "SAGOR-OWNER-2026"
        private const val LICENSES_JSON_URL =
            "https://raw.githubusercontent.com/lxariyan01608872287-dotcom/SagorAI-Updates/main/licenses.json"
    }
}
