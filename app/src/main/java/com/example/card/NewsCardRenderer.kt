package com.example.card

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.BannerStyle
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NewsCardRenderer {
    const val CARD_WIDTH = 1080
    const val CARD_HEIGHT = 1350

    fun formatHindiDateStamp(epochMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale("hi", "IN"))
        return sdf.format(Date(epochMs))
    }

    fun renderCard(
        context: Context,
        backgroundBitmap: Bitmap?,
        headlineHindi: String,
        subHeadlineHindi: String,
        districtTag: String,
        dateStamp: String,
        bannerStyle: BannerStyle,
        logoPath: String?
    ): Bitmap {
        val output = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val devanagariTypeface = ResourcesCompat.getFont(context, R.font.noto_sans_devanagari)
            ?: Typeface.DEFAULT_BOLD
        val displayTypeface = ResourcesCompat.getFont(context, R.font.space_grotesk)
            ?: Typeface.DEFAULT_BOLD

        // 1. Draw full-bleed newsroom background (center-cropped to 1080x1350)
        if (backgroundBitmap != null) {
            drawCenterCropped(canvas, backgroundBitmap, CARD_WIDTH, CARD_HEIGHT)
        } else {
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                    intArrayOf(
                        Color.parseColor("#0B1120"),
                        Color.parseColor("#172554"),
                        Color.parseColor("#090D16")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

            val crimsonGlow = Paint().apply {
                shader = RadialGradient(
                    CARD_WIDTH * 0.25f,
                    CARD_HEIGHT * 0.28f,
                    520f,
                    Color.argb(115, 225, 29, 72),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), crimsonGlow)

            val blueGlow = Paint().apply {
                shader = RadialGradient(
                    CARD_WIDTH * 0.78f,
                    CARD_HEIGHT * 0.34f,
                    560f,
                    Color.argb(120, 37, 99, 235),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), blueGlow)

            val gridPaint = Paint().apply {
                color = Color.argb(28, 148, 163, 184)
                strokeWidth = 2f
            }
            for (x in 0..CARD_WIDTH step 90) {
                canvas.drawLine(x.toFloat(), 0f, x.toFloat(), CARD_HEIGHT.toFloat(), gridPaint)
            }
            for (y in 0..CARD_HEIGHT step 90) {
                canvas.drawLine(0f, y.toFloat(), CARD_WIDTH.toFloat(), y.toFloat(), gridPaint)
            }

            // Broadcast masthead emblem in upper-center for text-only breaking cards
            val deskTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(235, 248, 250, 252)
                textSize = 72f
                typeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("बिहार संवाद", CARD_WIDTH / 2f, 340f, deskTitlePaint)

            val deskSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 147, 197, 253)
                textSize = 28f
                typeface = Typeface.create(displayTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.14f
            }
            canvas.drawText("BIHAR SAMVAD • NEWS DESK", CARD_WIDTH / 2f, 392f, deskSubPaint)
        }

        // 2. Top dark vignette for brand header
        val topScrim = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, 260f,
                Color.argb(225, 9, 13, 22),
                Color.argb(0, 9, 13, 22),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), 260f, topScrim)

        // 3. Bottom editorial gradient scrim for sharp Hindi headline readability
        val bottomScrim = Paint().apply {
            shader = LinearGradient(
                0f, 440f, 0f, CARD_HEIGHT.toFloat(),
                intArrayOf(
                    Color.argb(0, 9, 13, 22),
                    Color.argb(175, 9, 13, 22),
                    Color.argb(245, 7, 10, 18)
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 440f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bottomScrim)

        // 4. Top header: "बिहार संवाद" badge + District tag + Uploaded Logo Watermark
        val primaryBannerColor = if (bannerStyle == BannerStyle.CRIMSON_BLUE) {
            Color.parseColor("#DC2626")
        } else {
            Color.parseColor("#1D4ED8")
        }
        val secondaryAccentColor = if (bannerStyle == BannerStyle.CRIMSON_BLUE) {
            Color.parseColor("#1D4ED8")
        } else {
            Color.parseColor("#DC2626")
        }

        // Top left district / category pill
        val tagText = districtTag.ifBlank { "बिहार संवाद" }
        val tagPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
        }
        val tagWidth = tagPaint.measureText(tagText)
        val pillRect = RectF(56f, 52f, 56f + tagWidth + 68f, 118f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryBannerColor
        }
        canvas.drawRoundRect(pillRect, 14f, 14f, pillPaint)
        canvas.drawText(tagText, pillRect.left + 34f, pillRect.top + 44f, tagPaint)

        // Top right "बिहार संवाद" watermark / custom uploaded logo
        val customLogo = logoPath?.let { path ->
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(path) else null
        }

        if (customLogo != null) {
            val maxLogoW = 140f
            val maxLogoH = 110f
            val ratio = minOf(maxLogoW / customLogo.width, maxLogoH / customLogo.height)
            val drawW = customLogo.width * ratio
            val drawH = customLogo.height * ratio
            val logoBg = RectF(
                CARD_WIDTH - 56f - drawW - 20f,
                42f,
                CARD_WIDTH - 46f,
                42f + drawH + 20f
            )
            val logoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(180, 15, 23, 42)
            }
            canvas.drawRoundRect(logoBg, 16f, 16f, logoBgPaint)
            val destRect = RectF(
                logoBg.left + 10f,
                logoBg.top + 10f,
                logoBg.right - 10f,
                logoBg.bottom - 10f
            )
            canvas.drawBitmap(customLogo, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
            customLogo.recycle()
        } else {
            val wmPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 34f
                typeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
            }
            val wmText = "बिहार संवाद"
            val wmWidth = wmPaint.measureText(wmText)
            val wmRect = RectF(CARD_WIDTH - 56f - wmWidth - 48f, 52f, CARD_WIDTH - 56f, 118f)
            val wmBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(190, 15, 23, 42)
            }
            val wmStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(140, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            canvas.drawRoundRect(wmRect, 14f, 14f, wmBg)
            canvas.drawRoundRect(wmRect, 14f, 14f, wmStroke)
            canvas.drawText(wmText, wmRect.left + 24f, wmRect.top + 45f, wmPaint)
        }

        // 5. Breaking News Banner + Headline Block anchored cleanly near bottom
        val contentLeft = 56f
        val contentWidth = CARD_WIDTH - 112

        val safeHeadline = headlineHindi.ifBlank {
            "पटना और बिहार के विकास कार्यों को मिली नई रफ्तार, जनहित में बड़े फैसले लागू"
        }
        val headlineTextSize = when {
            safeHeadline.length > 85 -> 50f
            safeHeadline.length > 55 -> 58f
            else -> 66f
        }
        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = headlineTextSize
            typeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
            setShadowLayer(12f, 0f, 4f, Color.argb(210, 0, 0, 0))
        }
        val headlineLayout = StaticLayout.Builder.obtain(
            safeHeadline,
            0,
            safeHeadline.length,
            headlinePaint,
            contentWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(10f, 1.06f)
            .setMaxLines(4)
            .build()

        val safeSub = subHeadlineHindi.trim()
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 33f
            typeface = Typeface.create(devanagariTypeface, Typeface.NORMAL)
        }
        val subLayout = if (safeSub.isNotEmpty()) {
            StaticLayout.Builder.obtain(safeSub, 0, safeSub.length, subPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(6f, 1.05f)
                .setMaxLines(2)
                .build()
        } else null

        val footerHeight = 96f
        val subHeight = subLayout?.height?.toFloat()?.plus(22f) ?: 0f
        val headlineHeight = headlineLayout.height.toFloat()
        val bannerHeight = 76f
        val bannerGap = 28f

        val footerTop = CARD_HEIGHT - 44f - footerHeight
        val subTop = footerTop - subHeight
        val headlineTop = subTop - headlineHeight - 24f
        val bannerTop = headlineTop - bannerHeight - bannerGap

        // Breaking news dual-tone banner (Red + Blue)
        val bannerRect = RectF(contentLeft, bannerTop, contentLeft + 540f, bannerTop + bannerHeight)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bannerRect.left, bannerRect.top,
                bannerRect.right, bannerRect.bottom,
                primaryBannerColor,
                secondaryAccentColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bannerRect, 14f, 14f, bannerPaint)

        // Pulsing live dot inside banner
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(bannerRect.left + 34f, bannerRect.centerY(), 9f, dotPaint)

        val bannerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
            letterSpacing = 0.04f
        }
        canvas.drawText(
            "ब्रेकिंग न्यूज़ • BREAKING",
            bannerRect.left + 60f,
            bannerRect.centerY() + 12f,
            bannerTextPaint
        )

        // Draw Headline
        canvas.save()
        canvas.translate(contentLeft, headlineTop)
        headlineLayout.draw(canvas)
        canvas.restore()

        // Draw Sub-headline
        if (subLayout != null) {
            canvas.save()
            canvas.translate(contentLeft, subTop)
            subLayout.draw(canvas)
            canvas.restore()
        }

        // Footer Divider + Date Stamp + Watermark
        val dividerPaint = Paint().apply {
            color = Color.argb(90, 148, 163, 184)
            strokeWidth = 2.5f
        }
        canvas.drawLine(
            contentLeft,
            footerTop + 12f,
            CARD_WIDTH - contentLeft,
            footerTop + 12f,
            dividerPaint
        )

        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 28f
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
        }
        canvas.drawText(dateStamp, contentLeft, footerTop + 62f, datePaint)

        val brandRightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 30f
            typeface = Typeface.create(devanagariTypeface, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("बिहार संवाद • @BiharSamvad", CARD_WIDTH - contentLeft, footerTop + 62f, brandRightPaint)

        return output
    }

    private fun drawCenterCropped(canvas: Canvas, bitmap: Bitmap, targetW: Int, targetH: Int) {
        val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val dstRatio = targetW.toFloat() / targetH.toFloat()

        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (bitmap.height * dstRatio).toInt()
            val left = (bitmap.width - cropW) / 2
            Rect(left, 0, left + cropW, bitmap.height)
        } else {
            val cropH = (bitmap.width / dstRatio).toInt()
            val top = (bitmap.height - cropH) / 2
            Rect(0, top, bitmap.width, top + cropH)
        }
        val dstRect = Rect(0, 0, targetW, targetH)
        canvas.drawBitmap(bitmap, srcRect, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
