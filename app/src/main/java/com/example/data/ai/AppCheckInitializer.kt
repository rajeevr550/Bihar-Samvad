package com.example.data.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private const val PERSONAL_OVERRIDE_PREFS = "bihar_samvad_appcheck_override"
private const val PERSONAL_DEBUG_TOKEN_KEY = "personal_debug_token"

@Volatile
private var appCheckProviderInstalled = false

@Volatile
private var lastConfiguredDebugToken: String? = null

@Volatile
var lastAppCheckStatus: String = "Not initialized"
    private set

@Volatile
var firstAppCheckFailureDetail: String? = null
    private set

fun isFirebaseConfigured(context: Context): Boolean =
    FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null

fun getSavedPersonalDebugToken(context: Context): String =
    context.getSharedPreferences(PERSONAL_OVERRIDE_PREFS, Context.MODE_PRIVATE)
        .getString(PERSONAL_DEBUG_TOKEN_KEY, "")
        .orEmpty()
        .trim()

fun saveAndApplyPersonalDebugToken(context: Context, token: String): Pair<Boolean, String> {
    val cleanToken = token.trim()
    val overridePrefs = context.getSharedPreferences(PERSONAL_OVERRIDE_PREFS, Context.MODE_PRIVATE)
    overridePrefs.edit().putString(PERSONAL_DEBUG_TOKEN_KEY, cleanToken).commit()

    firstAppCheckFailureDetail = null
    appCheckProviderInstalled = false

    if (cleanToken.isNotBlank()) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                val app = FirebaseApp.initializeApp(context)
                if (app == null) {
                    lastAppCheckStatus = "Missing google-services.json"
                    return false to "FirebaseApp is not initialized (missing google-services.json)."
                }
            }
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val debugStore = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            debugStore.edit().putString(DEBUG_SECRET_KEY, cleanToken).commit()
            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheckProviderInstalled = true
            lastConfiguredDebugToken = cleanToken
            lastAppCheckStatus = "Personal Debug Token active"
            return true to "Personal App Check Debug Token saved. Force-close & reopen the app if a previous error was cached."
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply personal debug token", e)
            lastAppCheckStatus = "Token apply failed: ${e.localizedMessage}"
            return false to (e.localizedMessage ?: "Failed to apply token.")
        }
    } else {
        configureAppCheck(context, null)
        return true to "Cleared custom debug token; reverted to default App Check provider."
    }
}

fun getFirebaseDiagnosticMessage(context: Context): Pair<Boolean, String> {
    return if (isFirebaseConfigured(context)) {
        val projectId = runCatching { FirebaseApp.getInstance().options.projectId }.getOrNull().orEmpty()
        val mode = if (BuildConfig.DEBUG) "Debug" else "Release"
        val healthy = firstAppCheckFailureDetail == null
        healthy to buildString {
            append("Firebase ")
            append(if (healthy) "ready" else "App Check issue")
            if (projectId.isNotBlank()) append(" ($projectId)")
            append(" • $mode • $lastAppCheckStatus")
        }
    } else {
        false to "Missing google-services.json in APK build — add GOOGLE_SERVICES_JSON secret in GitHub and rebuild"
    }
}

/**
 * Fetches an App Check token using cached token when valid (`forceRefresh = false` by default)
 * so we do not trigger Firebase App Check SDK's RetryManager "Too many attempts." backoff.
 * Captures the exact first-attempt attestation error before backoff masks it.
 */
suspend fun ensureAppCheckToken(
    context: Context,
    forceRefresh: Boolean = false
): Result<String> {
    if (!isFirebaseConfigured(context)) {
        return Result.failure(
            IllegalStateException("FirebaseApp is not initialized (missing google-services.json).")
        )
    }
    return try {
        withTimeout(15_000L) {
            suspendCancellableCoroutine { cont ->
                FirebaseAppCheck.getInstance()
                    .getAppCheckToken(forceRefresh)
                    .addOnSuccessListener { tokenResult ->
                        val token = tokenResult.token
                        if (token.isNotBlank()) {
                            firstAppCheckFailureDetail = null
                            lastAppCheckStatus = if (BuildConfig.DEBUG || getSavedPersonalDebugToken(context).isNotBlank()) {
                                "Debug token attested"
                            } else {
                                "reCAPTCHA token attested"
                            }
                            if (cont.isActive) cont.resume(Result.success(token))
                        } else {
                            if (cont.isActive) {
                                cont.resume(
                                    Result.failure(IllegalStateException("App Check returned an empty token."))
                                )
                            }
                        }
                    }
                    .addOnFailureListener { ex ->
                        Log.e(TAG, "App Check token fetch failed", ex)
                        val detail = buildString {
                            append(ex.javaClass.simpleName)
                            if (!ex.localizedMessage.isNullOrBlank()) {
                                append(": ")
                                append(ex.localizedMessage)
                            }
                            val causeMsg = ex.cause?.localizedMessage
                            if (!causeMsg.isNullOrBlank() && causeMsg != ex.localizedMessage) {
                                append(" (cause: ")
                                append(causeMsg)
                                append(")")
                            }
                        }
                        if (firstAppCheckFailureDetail == null ||
                            !detail.contains("Too many attempts", ignoreCase = true)
                        ) {
                            firstAppCheckFailureDetail = detail
                        }
                        lastAppCheckStatus = "Error: ${firstAppCheckFailureDetail ?: detail}"
                        if (cont.isActive) {
                            cont.resume(
                                Result.failure(
                                    IllegalStateException(firstAppCheckFailureDetail ?: detail, ex)
                                )
                            )
                        }
                    }
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "App Check token fetch timed out or failed", e)
        val detail = e.localizedMessage ?: e.javaClass.simpleName
        lastAppCheckStatus = "Timeout/Error: $detail"
        Result.failure(e)
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            val app = FirebaseApp.initializeApp(context)
            if (app == null) {
                lastAppCheckStatus = "Missing google-services.json"
                Log.e(
                    TAG,
                    "FirebaseApp.initializeApp returned null. Ensure app/google-services.json is present when building the APK."
                )
                return
            }
        }

        val personalDebugToken = getSavedPersonalDebugToken(context)

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
                ?.takeIf { it.isNotBlank() }
                ?: personalDebugToken.takeIf { it.isNotBlank() }

            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                lastConfiguredDebugToken = debugToken
                lastAppCheckStatus = "Debug provider (token configured)"
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                if (lastConfiguredDebugToken.isNullOrEmpty()) {
                    lastAppCheckStatus = "Debug provider (no token)"
                }
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            if (!appCheckProviderInstalled || !debugToken.isNullOrEmpty()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckProviderInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else if (personalDebugToken.isNotBlank()) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            prefs.edit()
                .putString(DEBUG_SECRET_KEY, personalDebugToken)
                .commit()
            lastConfiguredDebugToken = personalDebugToken
            if (!appCheckProviderInstalled) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckProviderInstalled = true
            }
            lastAppCheckStatus = "Personal Debug Token active"
            Log.d(TAG, "DebugAppCheckProviderFactory installed via personal debug token.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    if (!appCheckProviderInstalled) {
                        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                            RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                        )
                        appCheckProviderInstalled = true
                        lastAppCheckStatus = "reCAPTCHA Enterprise provider active"
                        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                    }
                } else {
                    lastAppCheckStatus = "recaptcha_site_key is blank"
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                lastAppCheckStatus = "recaptcha_site_key missing in APK"
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        lastAppCheckStatus = "Init failed: ${e.localizedMessage ?: e.javaClass.simpleName}"
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
