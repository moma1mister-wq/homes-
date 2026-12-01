package com.manara.studyorganizer.quran

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.manara.studyorganizer.R
import com.manara.studyorganizer.data.MushafPageData
import com.manara.studyorganizer.data.QuranMetaBundle
import kotlin.math.cos
import kotlin.math.sin

object MushafPageRenderer {
    const val PAGE_WIDTH = 1024
    const val PAGE_HEIGHT = 1538

    private const val LEFT_X = 112f
    private const val RIGHT_X = 912f
    private const val LINE_WIDTH = RIGHT_X - LEFT_X // 800f
    private const val TEXT_TOP_Y = 406f
    private const val TEXT_BOTTOM_Y = 1368f
    private const val LINE_HEIGHT = (TEXT_BOTTOM_Y - TEXT_TOP_Y) / 15f // 64.13f

    private val renderedCache = LruCache<String, ImageBitmap>(5)

    @Volatile
    private var cachedUthmanicFont: Typeface? = null

    @Volatile
    private var cachedFrameTheme: Boolean? = null

    @Volatile
    private var cachedSurahFrame: Bitmap? = null

    @Volatile
    private var cachedPlainFrame: Bitmap? = null

    @Volatile
    private var cachedBanner: Bitmap? = null

    fun toArabicDigits(num: Int): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return num.toString().map { if (it in '0'..'9') map[it - '0'] else it }.joinToString("")
    }

    fun getCachedBitmap(page: Int, nightMode: Boolean, tajweed: Boolean): ImageBitmap? {
        return renderedCache.get("$page:$nightMode:$tajweed")
    }

    private fun getFont(context: Context): Typeface {
        cachedUthmanicFont?.let { return it }
        return synchronized(this) {
            cachedUthmanicFont?.let { return it }
            Typeface.createFromAsset(context.assets, "fonts/uthmanic_hafs.ttf").also {
                cachedUthmanicFont = it
            }
        }
    }

    private fun getTemplates(context: Context, nightMode: Boolean): Triple<Bitmap, Bitmap, Bitmap> {
        if (cachedFrameTheme == nightMode && cachedSurahFrame != null && cachedPlainFrame != null && cachedBanner != null) {
            return Triple(cachedSurahFrame!!, cachedPlainFrame!!, cachedBanner!!)
        }
        return synchronized(this) {
            if (cachedFrameTheme == nightMode && cachedSurahFrame != null && cachedPlainFrame != null && cachedBanner != null) {
                return@synchronized Triple(cachedSurahFrame!!, cachedPlainFrame!!, cachedBanner!!)
            }
            val surahRes = if (nightMode) R.drawable.mushaf_frame_surah_dark else R.drawable.mushaf_frame_surah
            val plainRes = if (nightMode) R.drawable.mushaf_frame_plain_dark else R.drawable.mushaf_frame_plain
            val bannerRes = if (nightMode) R.drawable.mushaf_surah_banner_dark else R.drawable.mushaf_surah_banner

            val rawSurah = BitmapFactory.decodeResource(context.resources, surahRes)
            val rawPlain = BitmapFactory.decodeResource(context.resources, plainRes)
            val rawBanner = BitmapFactory.decodeResource(context.resources, bannerRes)

            cachedSurahFrame = Bitmap.createScaledBitmap(rawSurah, PAGE_WIDTH, PAGE_HEIGHT, true)
            cachedPlainFrame = Bitmap.createScaledBitmap(rawPlain, PAGE_WIDTH, PAGE_HEIGHT, true)
            cachedBanner = rawBanner
            if (rawSurah != cachedSurahFrame) rawSurah.recycle()
            if (rawPlain != cachedPlainFrame) rawPlain.recycle()
            cachedFrameTheme = nightMode

            Triple(cachedSurahFrame!!, cachedPlainFrame!!, cachedBanner!!)
        }
    }

    fun renderPage(
        context: Context,
        pageData: MushafPageData,
        meta: QuranMetaBundle,
        nightMode: Boolean,
        tajweed: Boolean
    ): ImageBitmap {
        val cacheKey = "${pageData.page}:$nightMode:$tajweed"
        renderedCache.get(cacheKey)?.let { return it }

        val bmp = Bitmap.createBitmap(PAGE_WIDTH, PAGE_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val uthmanicFont = getFont(context)
        val (surahFrame, plainFrame, bannerBmp) = getTemplates(context, nightMode)

        // Colors adapting cleanly to Day Parchment & Night Dark Slate-Purple
        val inkColor = if (nightMode) 0xFFF3ECFF.toInt() else 0xFF1A1228.toInt()
        val accentEmerald = if (nightMode) 0xFF34D399.toInt() else 0xFF0A5C36.toInt()
        val goldColor = if (nightMode) 0xFFF2C96B.toInt() else 0xFFB8860B.toInt()
        val goldStroke = if (nightMode) 0xFFD4A74A.toInt() else 0xFF8C6214.toInt()
        val badgeFill = if (nightMode) 0xFF281D3D.toInt() else 0xFFFFF5D6.toInt()
        val headerTitleColor = if (nightMode) 0xFFF8E7B9.toInt() else 0xFF0F3D24.toInt()

        // 1. Background Template Selection (Image 1 when top cartouche starts a Surah, else Image 2 + inline ornate banner)
        val topCartoucheSurah = pageData.surahHeaders.firstOrNull { it.headerLine == 0 }
        val baseFrame = if (topCartoucheSurah != null) surahFrame else plainFrame
        canvas.drawBitmap(baseFrame, 0f, 0f, null)

        val uiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }

        // Fill top cartouche when a Surah begins at top (or Page 1 Al-Fatiha)
        if (topCartoucheSurah != null) {
            val sName = meta.surahs.firstOrNull { it.id == topCartoucheSurah.surahId }?.name.orEmpty()
            uiPaint.color = headerTitleColor
            uiPaint.textSize = 35f
            uiPaint.textAlign = Paint.Align.CENTER
            drawCenteredVerticalText(canvas, "سُورَةُ $sName", PAGE_WIDTH / 2f, 94f, uiPaint)
        }

        // 2. Top Page Metadata Header (between the two lanterns: Surah Name + Juz)
        val primarySurahName = meta.surahs.firstOrNull { it.id == pageData.primarySurahId }?.name.orEmpty()
        uiPaint.textSize = 23f
        uiPaint.color = accentEmerald
        uiPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("سورة $primarySurahName", 765f, 224f, uiPaint)

        uiPaint.color = goldColor
        drawDiamond(canvas, PAGE_WIDTH / 2f, 217f, 7f, uiPaint)

        uiPaint.color = accentEmerald
        uiPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("الجزء ${toArabicDigits(pageData.juz)}", 259f, 224f, uiPaint)

        // 3. Side Ornate Juz & Hizb Medallion (left border) + Mid-Page Hizb Start Markers (right border)
        drawSideJuzHizbBadge(
            canvas = canvas,
            centerX = 58f,
            centerY = 470f,
            line1 = "ج ${toArabicDigits(pageData.juz)}",
            line2 = "ح ${toArabicDigits(pageData.hizb)}",
            fill = badgeFill,
            stroke = goldStroke,
            textColor = headerTitleColor,
            paint = uiPaint
        )

        pageData.hizbStarts.forEach { hs ->
            val targetY = lineCenterY(pageData.page, hs.lineNumber)
            drawSideHizbMarker(
                canvas = canvas,
                centerX = 966f,
                centerY = targetY,
                hizbLabel = "حزب ${toArabicDigits(hs.hizb)}",
                fill = badgeFill,
                stroke = accentEmerald,
                textColor = accentEmerald,
                paint = uiPaint
            )
        }

        // 4. Bottom Page Number Badge
        val pageBadgeRect = RectF(PAGE_WIDTH / 2f - 46f, 1412f, PAGE_WIDTH / 2f + 46f, 1460f)
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeFill
            style = Paint.Style.FILL
        }
        val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldStroke
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(pageBadgeRect, 22f, 22f, badgeBgPaint)
        canvas.drawRoundRect(pageBadgeRect, 22f, 22f, badgeBorderPaint)
        uiPaint.color = headerTitleColor
        uiPaint.textSize = 25f
        uiPaint.textAlign = Paint.Align.CENTER
        drawCenteredVerticalText(canvas, toArabicDigits(pageData.page), PAGE_WIDTH / 2f, 1436f, uiPaint)

        // 5. Render Lines 1..15
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = uthmanicFont
            textAlign = Paint.Align.LEFT
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            color = inkColor
        }

        val isOpeningPage = pageData.page <= 2
        val baseTextSize = when (pageData.page) {
            1 -> 44f
            2 -> 40f
            else -> 38f
        }

        for (lineNum in 1..15) {
            val inlineHeader = pageData.surahHeaders.firstOrNull { it.headerLine == lineNum }
            val basmalahHeader = pageData.surahHeaders.firstOrNull { it.basmalahLine == lineNum }

            if (inlineHeader != null) {
                val top = lineTopY(pageData.page, lineNum)
                val h = lineStepHeight(pageData.page)
                val destRect = RectF(LEFT_X - 8f, top + 2f, RIGHT_X + 8f, top + h - 2f)
                canvas.drawBitmap(bannerBmp, null, destRect, null)
                val sName = meta.surahs.firstOrNull { it.id == inlineHeader.surahId }?.name.orEmpty()
                uiPaint.color = headerTitleColor
                uiPaint.textSize = 29f
                uiPaint.textAlign = Paint.Align.CENTER
                drawCenteredVerticalText(canvas, "سُورَةُ $sName", PAGE_WIDTH / 2f, top + h / 2f, uiPaint)
                continue
            }

            if (basmalahHeader != null) {
                val cy = lineCenterY(pageData.page, lineNum)
                textPaint.textSize = baseTextSize - 1f
                textPaint.color = inkColor
                textPaint.textAlign = Paint.Align.CENTER
                drawCenteredVerticalText(canvas, "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ", PAGE_WIDTH / 2f, cy, textPaint)
                textPaint.textAlign = Paint.Align.LEFT
                continue
            }

            val lineData = pageData.lines[lineNum] ?: continue
            val words = lineData.words
            if (words.isEmpty()) continue

            val cy = lineCenterY(pageData.page, lineNum)
            val medallionWidth = 42f
            textPaint.textSize = baseTextSize

            // Measure each token width
            val tokenWidths = FloatArray(words.size) { idx ->
                val tok = words[idx]
                if (tok.isEnd) medallionWidth else textPaint.measureText(tok.text)
            }
            val naturalSpace = textPaint.measureText(" ")
            val totalTokenW = tokenWidths.sum()
            val minTotalWithSpaces = totalTokenW + (words.size - 1).coerceAtLeast(0) * (naturalSpace * 0.72f)

            // Fit dense lines cleanly without ever clipping outside LEFT_X..RIGHT_X
            var lineTextSize = baseTextSize
            if (minTotalWithSpaces > LINE_WIDTH) {
                val nonEndSum = words.indices.filter { !words[it].isEnd }.sumOf { tokenWidths[it].toDouble() }.toFloat().coerceAtLeast(1f)
                val fixedEndSum = words.indices.filter { words[it].isEnd }.sumOf { medallionWidth.toDouble() }.toFloat()
                val availableForWords = LINE_WIDTH - fixedEndSum - (words.size - 1) * (naturalSpace * 0.65f)
                val scale = (availableForWords / nonEndSum).coerceIn(0.70f, 1f)
                lineTextSize = baseTextSize * scale
                textPaint.textSize = lineTextSize
                for (i in words.indices) {
                    if (!words[i].isEnd) tokenWidths[i] = textPaint.measureText(words[i].text)
                }
            }

            val finalTokenSum = tokenWidths.sum()
            val naturalTotalW = finalTokenW(finalTokenSum, words.size, naturalSpace)

            val nextLineOccupied = pageData.lines[lineNum + 1] != null
            val nextIsSurahHeader = pageData.surahHeaders.any { it.headerLine == lineNum + 1 || it.basmalahLine == lineNum + 1 }
            val isShortEndingLine = (!nextLineOccupied || nextIsSurahHeader) && (naturalTotalW < LINE_WIDTH * 0.80f)
            val shouldCenter = isOpeningPage || isShortEndingLine || words.size <= 1

            val baselineY = cy - ((textPaint.descent() + textPaint.ascent()) / 2f)

            if (shouldCenter) {
                val startRightX = (PAGE_WIDTH / 2f) + (naturalTotalW / 2f)
                var cursorRightX = startRightX
                for (i in words.indices) {
                    val tok = words[i]
                    val w = tokenWidths[i]
                    val drawLeftX = cursorRightX - w
                    if (tok.isEnd) {
                        drawAyahEndMedallion(canvas, drawLeftX + w / 2f, cy, tok.text, goldColor, goldStroke, badgeFill, inkColor, numPaint)
                    } else {
                        textPaint.color = if (tajweed) wordTajweedColor(tok.text, inkColor, accentEmerald, nightMode) else inkColor
                        canvas.drawText(tok.text, drawLeftX, baselineY, textPaint)
                    }
                    cursorRightX -= (w + naturalSpace)
                }
            } else {
                // True 15-line full edge-to-edge justification from RIGHT_X to LEFT_X
                val gap = ((LINE_WIDTH - finalTokenSum) / (words.size - 1)).coerceAtLeast(naturalSpace * 0.5f)
                var cursorRightX = RIGHT_X
                for (i in words.indices) {
                    val tok = words[i]
                    val w = tokenWidths[i]
                    val drawLeftX = cursorRightX - w
                    if (tok.isEnd) {
                        drawAyahEndMedallion(canvas, drawLeftX + w / 2f, cy, tok.text, goldColor, goldStroke, badgeFill, inkColor, numPaint)
                    } else {
                        textPaint.color = if (tajweed) wordTajweedColor(tok.text, inkColor, accentEmerald, nightMode) else inkColor
                        canvas.drawText(tok.text, drawLeftX, baselineY, textPaint)
                    }
                    cursorRightX -= (w + gap)
                }
            }
        }

        val imageBmp = bmp.asImageBitmap()
        renderedCache.put(cacheKey, imageBmp)
        return imageBmp
    }

    private fun finalTokenW(tokenSum: Float, count: Int, spaceW: Float): Float {
        return tokenSum + (count - 1).coerceAtLeast(0) * spaceW
    }

    private fun lineStepHeight(page: Int): Float = when (page) {
        1 -> 86f
        2 -> 80f
        else -> LINE_HEIGHT
    }

    private fun lineTopY(page: Int, lineNum: Int): Float = when (page) {
        1 -> 470f + (lineNum - 2) * 86f
        2 -> 435f + (lineNum - 1) * 80f
        else -> TEXT_TOP_Y + (lineNum - 1) * LINE_HEIGHT
    }

    private fun lineCenterY(page: Int, lineNum: Int): Float {
        return lineTopY(page, lineNum) + lineStepHeight(page) / 2f
    }

    private fun wordTajweedColor(word: String, defaultInk: Int, emerald: Int, nightMode: Boolean): Int {
        for (i in word.indices) {
            val ch = word[i]
            val next = word.getOrNull(i + 1)
            if (ch == '\u0653' || next == '\u0653') {
                return if (nightMode) 0xFFFCA5A5.toInt() else 0xFFB91C1C.toInt()
            }
            if ((ch == 'ن' || ch == 'م') && next == '\u0651') {
                return emerald
            }
            if (ch in charArrayOf('ق', 'ط', 'ب', 'ج', 'د') && (next == '\u0652' || next == '\u06E1')) {
                return if (nightMode) 0xFF93C5FD.toInt() else 0xFF1D4ED8.toInt()
            }
        }
        return defaultInk
    }

    private fun drawAyahEndMedallion(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        digits: String,
        goldColor: Int,
        goldStroke: Int,
        fillColor: Int,
        inkColor: Int,
        numPaint: Paint
    ) {
        val outerR = 17.5f
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldStroke
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = goldColor
            style = Paint.Style.FILL
        }

        // Subtle 8-point rosette tips
        for (k in 0 until 8) {
            val ang = k * Math.PI / 4.0
            val px = cx + (outerR + 2f) * cos(ang).toFloat()
            val py = cy + (outerR + 2f) * sin(ang).toFloat()
            canvas.drawCircle(px, py, 2.2f, accentPaint)
        }
        canvas.drawCircle(cx, cy, outerR, fillPaint)
        canvas.drawCircle(cx, cy, outerR, ringPaint)

        numPaint.color = inkColor
        numPaint.textSize = when {
            digits.length >= 3 -> 16.5f
            digits.length == 2 -> 19.5f
            else -> 21.5f
        }
        drawCenteredVerticalText(canvas, digits, cx, cy, numPaint)
    }

    private fun drawSideJuzHizbBadge(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        line1: String,
        line2: String,
        fill: Int,
        stroke: Int,
        textColor: Int,
        paint: Paint
    ) {
        val rect = RectF(centerX - 30f, centerY - 46f, centerX + 30f, centerY + 46f)
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill; style = Paint.Style.FILL }
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = stroke; style = Paint.Style.STROKE; strokeWidth = 2.6f }
        canvas.drawRoundRect(rect, 14f, 14f, fillP)
        canvas.drawRoundRect(rect, 14f, 14f, strokeP)

        paint.textSize = 18f
        paint.color = textColor
        paint.textAlign = Paint.Align.CENTER
        drawCenteredVerticalText(canvas, line1, centerX, centerY - 16f, paint)
        canvas.drawLine(centerX - 18f, centerY, centerX + 18f, centerY, strokeP)
        drawCenteredVerticalText(canvas, line2, centerX, centerY + 18f, paint)
    }

    private fun drawSideHizbMarker(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        hizbLabel: String,
        fill: Int,
        stroke: Int,
        textColor: Int,
        paint: Paint
    ) {
        val path = Path().apply {
            moveTo(centerX, centerY - 34f)
            lineTo(centerX + 32f, centerY)
            lineTo(centerX, centerY + 34f)
            lineTo(centerX - 32f, centerY)
            close()
        }
        val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill; style = Paint.Style.FILL }
        val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = stroke; style = Paint.Style.STROKE; strokeWidth = 2.8f }
        canvas.drawPath(path, fillP)
        canvas.drawPath(path, strokeP)

        paint.color = textColor
        paint.textSize = 14.5f
        paint.textAlign = Paint.Align.CENTER
        drawCenteredVerticalText(canvas, hizbLabel, centerX, centerY, paint)
    }

    private fun drawDiamond(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        canvas.drawPath(p, paint)
    }

    private fun drawCenteredVerticalText(canvas: Canvas, text: String, x: Float, centerY: Float, paint: Paint) {
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val y = centerY - bounds.exactCenterY()
        canvas.drawText(text, x, y, paint)
    }
}
