package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "bihar_samvad_studio")

data class StudioSettings(
    val credentials: StudioCredentials = StudioCredentials(),
    val logoPath: String? = null,
    val scheduleInterval: ScheduleInterval = ScheduleInterval.MIN_30,
    val selectedCategory: NewsCategory = NewsCategory.ALL_BIHAR,
    val dailyPostTarget: Int = 8,
    val includeAiPhoto: Boolean = false
)

class StudioPreferences(private val context: Context) {
    private object Keys {
        val META_PAGE_ID = stringPreferencesKey("meta_page_id")
        val PAGE_ACCESS_TOKEN = stringPreferencesKey("page_access_token")
        val MAKE_WEBHOOK_URL = stringPreferencesKey("make_webhook_url")
        val ADMOB_BANNER_ID = stringPreferencesKey("admob_banner_id")
        val LOGO_PATH = stringPreferencesKey("logo_path")
        val SCHEDULE_MINUTES = intPreferencesKey("schedule_minutes")
        val SELECTED_CATEGORY = stringPreferencesKey("selected_category")
        val DAILY_POST_TARGET = intPreferencesKey("daily_post_target")
        val INCLUDE_AI_PHOTO = booleanPreferencesKey("include_ai_photo")
    }

    val settingsFlow: Flow<StudioSettings> = context.studioDataStore.data.map { prefs ->
        val categoryName = prefs[Keys.SELECTED_CATEGORY] ?: NewsCategory.ALL_BIHAR.name
        val category = runCatching { NewsCategory.valueOf(categoryName) }.getOrDefault(NewsCategory.ALL_BIHAR)
        val intervalMinutes = prefs[Keys.SCHEDULE_MINUTES] ?: 30
        StudioSettings(
            credentials = StudioCredentials(
                metaPageId = prefs[Keys.META_PAGE_ID].orEmpty(),
                pageAccessToken = prefs[Keys.PAGE_ACCESS_TOKEN].orEmpty(),
                makeWebhookUrl = prefs[Keys.MAKE_WEBHOOK_URL].orEmpty(),
                admobBannerId = prefs[Keys.ADMOB_BANNER_ID].orEmpty()
            ),
            logoPath = prefs[Keys.LOGO_PATH]?.takeIf { File(it).exists() },
            scheduleInterval = ScheduleInterval.fromMinutes(intervalMinutes),
            selectedCategory = category,
            dailyPostTarget = (prefs[Keys.DAILY_POST_TARGET] ?: 8).coerceIn(1, 50),
            includeAiPhoto = prefs[Keys.INCLUDE_AI_PHOTO] ?: false
        )
    }

    suspend fun saveCredentials(credentials: StudioCredentials) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.META_PAGE_ID] = credentials.metaPageId.trim()
            prefs[Keys.PAGE_ACCESS_TOKEN] = credentials.pageAccessToken.trim()
            prefs[Keys.MAKE_WEBHOOK_URL] = credentials.makeWebhookUrl.trim()
            prefs[Keys.ADMOB_BANNER_ID] = credentials.admobBannerId.trim()
        }
    }

    suspend fun saveScheduleInterval(interval: ScheduleInterval) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.SCHEDULE_MINUTES] = interval.minutes
        }
    }

    suspend fun saveSelectedCategory(category: NewsCategory) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.SELECTED_CATEGORY] = category.name
        }
    }

    suspend fun saveDailyPostTarget(target: Int) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.DAILY_POST_TARGET] = target.coerceIn(1, 50)
        }
    }

    suspend fun saveIncludeAiPhoto(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.INCLUDE_AI_PHOTO] = enabled
        }
    }

    suspend fun saveLogoFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return@withContext null

        val maxSide = 512
        val scale = minOf(maxSide.toFloat() / decoded.width, maxSide.toFloat() / decoded.height, 1f)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            decoded
        }

        val outFile = File(context.filesDir, "bihar_samvad_logo.png")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        if (scaled !== decoded) decoded.recycle()

        context.studioDataStore.edit { prefs ->
            prefs[Keys.LOGO_PATH] = outFile.absolutePath
        }
        outFile.absolutePath
    }

    suspend fun clearLogo() {
        withContext(Dispatchers.IO) {
            val file = File(context.filesDir, "bihar_samvad_logo.png")
            if (file.exists()) file.delete()
        }
        context.studioDataStore.edit { prefs ->
            prefs.remove(Keys.LOGO_PATH)
        }
    }
}
