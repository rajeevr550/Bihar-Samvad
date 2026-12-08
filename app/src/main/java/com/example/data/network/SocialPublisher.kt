package com.example.data.network

import android.graphics.Bitmap
import android.util.Base64
import com.example.data.local.ConnectionCheckResult
import com.example.data.local.StudioCredentials
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class PublishOutcome(
    val channel: String,
    val externalId: String?,
    val detailMessage: String
)

class SocialPublisher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val admobRegex = Regex("^ca-app-pub-\\d{16}/\\d{10}$")

    private fun resolvePageAccessToken(pageId: String, rawToken: String): String {
        val cleanPageId = URLEncoder.encode(pageId.trim(), "UTF-8")
        val cleanToken = URLEncoder.encode(rawToken.trim(), "UTF-8")
        val url = "https://graph.facebook.com/v21.0/$cleanPageId?fields=id,name,access_token&access_token=$cleanToken"
        return runCatching {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use rawToken.trim()
                val json = JSONObject(response.body?.string().orEmpty())
                val exchanged = json.optString("access_token").trim()
                exchanged.ifBlank { rawToken.trim() }
            }
        }.getOrDefault(rawToken.trim())
    }

    private fun formatMetaGraphError(httpCode: Int, bodyStr: String): String {
        val errMsg = runCatching {
            JSONObject(bodyStr).optJSONObject("error")?.optString("message")
        }.getOrNull().orEmpty()
        val combined = "$errMsg $bodyStr".lowercase()
        return when {
            "publish_actions" in combined || "(#200)" in combined ->
                "Meta rejected posting (#200): You used a User Token or personal Profile ID instead of a Facebook Page Access Token. In Graph API Explorer, grant 'pages_manage_posts' & 'pages_read_engagement', select your Page ('बिहार संवाद') under 'User or Page', copy that Page Access Token into Super Admin — or use Make.com Webhook."
            errMsg.isNotBlank() ->
                "Meta Graph API HTTP $httpCode: $errMsg"
            else ->
                "Meta Graph API HTTP $httpCode: ${bodyStr.take(160)}"
        }
    }

    suspend fun testConnections(credentials: StudioCredentials): ConnectionCheckResult =
        withContext(Dispatchers.IO) {
            var metaOk: Boolean? = null
            var metaMessage = "Meta Page ID / Token not entered"

            if (credentials.metaPageId.isNotBlank() && credentials.pageAccessToken.isNotBlank()) {
                try {
                    val pageId = URLEncoder.encode(credentials.metaPageId.trim(), "UTF-8")
                    val token = URLEncoder.encode(credentials.pageAccessToken.trim(), "UTF-8")
                    val url =
                        "https://graph.facebook.com/v21.0/$pageId?metadata=1&fields=id,name,fan_count,access_token&access_token=$token"
                    val request = Request.Builder().url(url).get().build()
                    client.newCall(request).execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        if (response.isSuccessful) {
                            val json = JSONObject(bodyStr)
                            val name = json.optString("name", "Page")
                            val fans = json.optLong("fan_count", -1L)
                            val metaType = json.optJSONObject("metadata")?.optString("type").orEmpty()
                            val hasExchangedPageToken = json.optString("access_token").isNotBlank()

                            if (metaType.isNotBlank() && metaType != "page") {
                                metaOk = false
                                metaMessage =
                                    "ID belongs to a Facebook $metaType, not a Page. Enter your Page ID for बिहार संवाद."
                            } else {
                                metaOk = true
                                val baseMsg = if (fans >= 0) {
                                    "Connected: $name ($fans followers)"
                                } else {
                                    "Connected: $name"
                                }
                                metaMessage = if (hasExchangedPageToken) {
                                    "$baseMsg • Auto Page Token ready"
                                } else {
                                    baseMsg
                                }
                            }
                        } else {
                            metaOk = false
                            metaMessage = formatMetaGraphError(response.code, bodyStr)
                        }
                    }
                } catch (e: Exception) {
                    metaOk = false
                    metaMessage = e.localizedMessage ?: "Meta Graph API request failed"
                }
            }

            var webhookOk: Boolean? = null
            var webhookMessage = "Make.com Webhook URL not entered"
            if (credentials.makeWebhookUrl.isNotBlank()) {
                try {
                    val payload = JSONObject().apply {
                        put("event", "connection_test")
                        put("app", "Bihar Samvad AI")
                        put("page", "बिहार संवाद")
                        put("timestampMs", System.currentTimeMillis())
                    }.toString()
                    val request = Request.Builder()
                        .url(credentials.makeWebhookUrl.trim())
                        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()
                    client.newCall(request).execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        webhookOk = response.isSuccessful
                        webhookMessage = if (response.isSuccessful) {
                            "Webhook OK (HTTP ${response.code}): ${bodyStr.ifBlank { "Accepted" }.take(60)}"
                        } else {
                            "HTTP ${response.code}: ${bodyStr.take(100)}"
                        }
                    }
                } catch (e: Exception) {
                    webhookOk = false
                    webhookMessage = e.localizedMessage ?: "Webhook request failed"
                }
            }

            val admobId = credentials.admobBannerId.trim()
            val admobValid = admobId.isNotBlank() && admobRegex.matches(admobId)
            val admobMessage = when {
                admobId.isBlank() -> "Not configured (optional)"
                admobValid -> "Valid AdMob Banner Unit format"
                else -> "Expected ca-app-pub-XXXXXXXXXXXXXXXX/YYYYYYYYYY"
            }

            ConnectionCheckResult(
                metaOk = metaOk,
                metaMessage = metaMessage,
                webhookOk = webhookOk,
                webhookMessage = webhookMessage,
                admobValid = admobValid,
                admobMessage = admobMessage,
                checkedAtMs = System.currentTimeMillis()
            )
        }

    suspend fun publishNewsCard(
        credentials: StudioCredentials,
        cardBitmap: Bitmap,
        headlineHindi: String,
        subHeadlineHindi: String,
        postBodyHindi: String,
        districtTag: String,
        categoryLabel: String
    ): Result<PublishOutcome> = withContext(Dispatchers.IO) {
        val hasMeta = credentials.metaPageId.isNotBlank() && credentials.pageAccessToken.isNotBlank()
        val hasWebhook = credentials.makeWebhookUrl.isNotBlank()

        if (!hasMeta && !hasWebhook) {
            return@withContext Result.failure(
                IllegalStateException(
                    "No publishing target configured. Enter Meta Page ID + Page Access Token or Make.com Webhook URL in Super Admin."
                )
            )
        }

        val pngBytes = ByteArrayOutputStream().use { baos ->
            cardBitmap.compress(Bitmap.CompressFormat.PNG, 100, baos)
            baos.toByteArray()
        }

        val caption = buildString {
            append(headlineHindi.trim())
            append("\n\n")
            append(postBodyHindi.trim())
        }

        var metaFailureMessage: String? = null
        if (hasMeta) {
            try {
                val pageToken = resolvePageAccessToken(
                    pageId = credentials.metaPageId,
                    rawToken = credentials.pageAccessToken
                )
                val pageId = URLEncoder.encode(credentials.metaPageId.trim(), "UTF-8")
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("access_token", pageToken)
                    .addFormDataPart("caption", caption)
                    .addFormDataPart(
                        "source",
                        "bihar_samvad_${System.currentTimeMillis()}.png",
                        pngBytes.toRequestBody("image/png".toMediaType())
                    )
                    .build()

                val request = Request.Builder()
                    .url("https://graph.facebook.com/v21.0/$pageId/photos")
                    .post(multipart)
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        val json = JSONObject(bodyStr)
                        val postId = json.optString("post_id").ifBlank { json.optString("id") }
                        if (hasWebhook) {
                            sendWebhookBestEffort(
                                webhookUrl = credentials.makeWebhookUrl.trim(),
                                headlineHindi = headlineHindi,
                                subHeadlineHindi = subHeadlineHindi,
                                postBodyHindi = postBodyHindi,
                                districtTag = districtTag,
                                categoryLabel = categoryLabel,
                                pngBytes = pngBytes,
                                metaPostId = postId
                            )
                        }
                        return@withContext Result.success(
                            PublishOutcome(
                                channel = "PUBLISHED_META",
                                externalId = postId.ifBlank { null },
                                detailMessage = "Published to बिहार संवाद Facebook Page ($postId)"
                            )
                        )
                    } else {
                        metaFailureMessage = formatMetaGraphError(response.code, bodyStr)
                    }
                }
            } catch (e: Exception) {
                metaFailureMessage = e.localizedMessage ?: "Meta Graph API request failed"
            }

            if (!hasWebhook) {
                return@withContext Result.failure(
                    IllegalStateException(metaFailureMessage ?: "Meta publish failed.")
                )
            }
        }

        try {
            val responseMsg = sendWebhook(
                webhookUrl = credentials.makeWebhookUrl.trim(),
                headlineHindi = headlineHindi,
                subHeadlineHindi = subHeadlineHindi,
                postBodyHindi = postBodyHindi,
                districtTag = districtTag,
                categoryLabel = categoryLabel,
                pngBytes = pngBytes,
                metaPostId = null
            )
            val detail = if (metaFailureMessage != null) {
                "Meta failed, sent via Make.com Webhook ($responseMsg)"
            } else {
                "Sent to Make.com Webhook ($responseMsg)"
            }
            Result.success(
                PublishOutcome(
                    channel = "PUBLISHED_WEBHOOK",
                    externalId = null,
                    detailMessage = detail
                )
            )
        } catch (e: Exception) {
            val combined = if (metaFailureMessage != null) {
                "$metaFailureMessage | Webhook fallback failed: ${e.localizedMessage}"
            } else {
                e.localizedMessage ?: "Webhook publish failed"
            }
            Result.failure(IllegalStateException(combined))
        }
    }

    private fun sendWebhookBestEffort(
        webhookUrl: String,
        headlineHindi: String,
        subHeadlineHindi: String,
        postBodyHindi: String,
        districtTag: String,
        categoryLabel: String,
        pngBytes: ByteArray,
        metaPostId: String?
    ) {
        runCatching {
            sendWebhook(
                webhookUrl,
                headlineHindi,
                subHeadlineHindi,
                postBodyHindi,
                districtTag,
                categoryLabel,
                pngBytes,
                metaPostId
            )
        }
    }

    private fun sendWebhook(
        webhookUrl: String,
        headlineHindi: String,
        subHeadlineHindi: String,
        postBodyHindi: String,
        districtTag: String,
        categoryLabel: String,
        pngBytes: ByteArray,
        metaPostId: String?
    ): String {
        val base64Image = Base64.encodeToString(pngBytes, Base64.NO_WRAP)
        val payload = JSONObject().apply {
            put("pageName", "बिहार संवाद")
            put("category", categoryLabel)
            put("districtTag", districtTag)
            put("headlineHindi", headlineHindi)
            put("subHeadlineHindi", subHeadlineHindi)
            put("postBodyHindi", postBodyHindi)
            put("metaPostId", metaPostId ?: "")
            put("cardImageBase64", base64Image)
            put("cardMimeType", "image/png")
            put("publishedAtMs", System.currentTimeMillis())
        }.toString()

        val request = Request.Builder()
            .url(webhookUrl)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Make.com Webhook HTTP ${response.code}: ${bodyStr.take(120)}")
            }
            return bodyStr.ifBlank { "HTTP ${response.code}" }.take(60)
        }
    }
}
