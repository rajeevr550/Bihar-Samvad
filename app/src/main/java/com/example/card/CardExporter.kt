package com.example.card

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object CardExporter {

    suspend fun saveCardPngToGallery(context: Context, bitmap: Bitmap): Result<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val fileName = "BiharSamvad_${System.currentTimeMillis()}.png"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            Environment.DIRECTORY_PICTURES + "/BiharSamvadStudio"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("Unable to create MediaStore entry."))

                    resolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    Result.success(uri)
                } else {
                    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                    val outFile = File(dir, fileName)
                    FileOutputStream(outFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        outFile
                    )
                    Result.success(uri)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun saveCardToInternalFile(context: Context, bitmap: Bitmap): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "cards").apply { mkdirs() }
            val outFile = File(dir, "card_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            outFile.absolutePath
        }

    fun shareCardImage(context: Context, bitmap: Bitmap) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "bihar_samvad_card.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Bihar Samvad Card"))
    }

    fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Cannot open destination URI")
    }

    suspend fun saveGitHubWorkflowToDownloads(context: Context): Result<String> =
        withContext(Dispatchers.IO) {
            val content = buildCapacitorApkWorkflowYaml()
            val fileName = "build-android-apk.yml"
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "text/yaml")
                        put(
                            MediaStore.Downloads.RELATIVE_PATH,
                            Environment.DIRECTORY_DOWNLOADS + "/BiharSamvadStudio"
                        )
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: return@withContext Result.failure(IllegalStateException("Unable to create file in Downloads."))

                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    Result.success("Saved to Downloads/BiharSamvadStudio/$fileName")
                } else {
                    Result.failure(UnsupportedOperationException("Use file picker on Android 9 or older"))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun shareGitHubWorkflowFile(context: Context) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "build-android-apk.yml")
        file.writeText(buildCapacitorApkWorkflowYaml(), Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/yaml"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share GitHub Workflow (.yml)"))
    }

    fun buildCapacitorApkWorkflowYaml(): String = """
name: Build Bihar Samvad Studio Android APK

on:
  push:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  build-android-apk:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          distribution: 'temurin'
          java-version: '21'

      - name: Accept Android SDK Licenses
        run: |
          SDKM=${'$'}(find "${'$'}ANDROID_HOME/cmdline-tools" -name sdkmanager -type f | head -n 1)
          if [ -n "${'$'}SDKM" ]; then
            yes | "${'$'}SDKM" --licenses >/dev/null || true
          fi

      - name: Setup Gradle 9.3.1
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '9.3.1'

      - name: Verify or restore Firebase config files
        env:
          GOOGLE_SERVICES_JSON: ${'$'}{{ secrets.GOOGLE_SERVICES_JSON }}
        run: |
          if [ ! -f app/google-services.json ]; then
            if [ -n "${'$'}GOOGLE_SERVICES_JSON" ]; then
              printf '%s' "${'$'}GOOGLE_SERVICES_JSON" > app/google-services.json
              if ! grep -q '"project_info"' app/google-services.json; then
                printf '%s' "${'$'}GOOGLE_SERVICES_JSON" | base64 -d > app/google-services.json
              fi
              echo "Restored app/google-services.json from GOOGLE_SERVICES_JSON secret."
            else
              echo "::error::app/google-services.json is missing! Commit app/google-services.json or add GOOGLE_SERVICES_JSON secret in GitHub."
              exit 1
            fi
          fi
          if [ ! -f app/src/main/res/values/firebase_applet_config.xml ]; then
            echo "::warning::app/src/main/res/values/firebase_applet_config.xml is missing; release App Check requires recaptcha_site_key."
          fi

      - name: Prepare CI release keystore if absent
        run: |
          if [ ! -f my-upload-key.jks ]; then
            keytool -genkey -v -keystore my-upload-key.jks \
              -storepass biharsamvad2026 -alias upload -keypass biharsamvad2026 \
              -keyalg RSA -keysize 2048 -validity 10000 \
              -dname "CN=Bihar Samvad AI,O=BiharSamvad,C=IN"
          fi

      - name: Build Release APK
        env:
          KEYSTORE_PATH: ${'$'}{{ github.workspace }}/my-upload-key.jks
          STORE_PASSWORD: biharsamvad2026
          KEY_PASSWORD: biharsamvad2026
        run: |
          if [ -f ./gradlew ]; then
            chmod +x ./gradlew
            ./gradlew assembleRelease --no-daemon
          else
            gradle assembleRelease --no-daemon
          fi

      - name: Upload Bihar Samvad Studio APK
        uses: actions/upload-artifact@v4
        with:
          name: bihar-samvad-studio-release-apk
          path: app/build/outputs/apk/release/app-release.apk
    """.trimIndent()
}
