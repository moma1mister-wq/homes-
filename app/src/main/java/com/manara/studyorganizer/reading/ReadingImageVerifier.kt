package com.manara.studyorganizer.reading

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.utils.ArabicNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.math.abs

enum class PageCheckStatus {
    NEW,
    DUPLICATE,
    UNREADABLE
}

data class ScannedImageItem(
    val uri: Uri,
    val detectedPageId: String?,
    val ocrRawText: String,
    val sharpnessScore: Double,
    val status: PageCheckStatus,
    val statusReason: String,
    val isManualOverride: Boolean = false
)

data class BatchVerificationSummary(
    val bookName: String,
    val requiredPages: Int,
    val newCount: Int,
    val duplicateCount: Int,
    val unreadableCount: Int,
    val statusText: String // "منجز" or "غير منجز"
)

object ReadingImageVerifier {
    const val MAX_IMAGES_PER_BATCH = 20
    private const val MIN_SHARPNESS_THRESHOLD = 18.0

    fun convertArabicDigitsToLatin(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
                in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Measures edge contrast (Laplacian-like gradient variance) completely offline on CPU.
     */
    fun computeSharpnessScore(bitmap: Bitmap): Double {
        val scaled = Bitmap.createScaledBitmap(bitmap, 240, 320, true)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled != bitmap) scaled.recycle()

        var sum = 0.0
        var sumSq = 0.0
        var count = 0
        for (y in 1 until h - 1 step 2) {
            for (x in 1 until w - 1 step 2) {
                val c = luma(pixels[y * w + x])
                val l = luma(pixels[y * w + (x - 1)])
                val r = luma(pixels[y * w + (x + 1)])
                val u = luma(pixels[(y - 1) * w + x])
                val d = luma(pixels[(y + 1) * w + x])
                val lap = abs(4 * c - l - r - u - d).toDouble()
                sum += lap
                sumSq += lap * lap
                count++
            }
        }
        if (count == 0) return 0.0
        val mean = sum / count
        return (sumSq / count) - (mean * mean)
    }

    private fun luma(argb: Int): Int {
        val r = (argb shr 16) and 0xFF
        val g = (argb shr 8) and 0xFF
        val b = argb and 0xFF
        return (r * 30 + g * 59 + b * 11) / 100
    }

    /**
     * Extracts page number or printed page header/name from recognized OCR text.
     */
    fun extractPageIdentifier(rawText: String, bookName: String): String? {
        if (rawText.isBlank()) return null
        val normalizedNums = convertArabicDigitsToLatin(rawText)

        // 1. Explicit page label e.g. "Page 14", "p. 14", "p14", "ص 14", "صفحة 14"
        val explicitRegex = Regex("(?:page|pg|p\\.?|صفحة|ص)\\s*[:\\-]?\\s*(\\d{1,4})", RegexOption.IGNORE_CASE)
        explicitRegex.find(normalizedNums)?.let { m ->
            val num = m.groupValues[1].toIntOrNull()
            if (num != null && num in 1..5000) return num.toString()
        }

        // 2. Standalone line with page number (top or bottom header/footer lines)
        val lines = normalizedNums.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val boundaryLines = lines.take(2) + lines.takeLast(2)
        for (line in boundaryLines) {
            val clean = line.replace(Regex("[^0-9]"), "")
            if (clean.isNotEmpty() && clean.length <= 4 && line.length <= 12) {
                val n = clean.toIntOrNull()
                if (n != null && n in 1..5000) return n.toString()
            }
        }

        // 3. Any standalone 1..4 digit number in OCR text
        val anyNum = Regex("\\b(\\d{1,4})\\b").findAll(normalizedNums)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .firstOrNull { it in 1..5000 }
        if (anyNum != null) return anyNum.toString()

        // 4. Fallback: clear book/chapter header line (if >= 5 letters and distinct from bare book name)
        val bookNorm = ArabicNormalizer.normalize(bookName)
        val headerCandidate = lines.firstOrNull {
            val ln = ArabicNormalizer.normalize(it)
            ln.length >= 5 && ln != bookNorm
        }
        return headerCandidate?.take(40)
    }

    suspend fun analyzeImageOffline(
        context: Context,
        uri: Uri,
        bookName: String
    ): ScannedImageItem = withContext(Dispatchers.IO) {
        val locCtx = com.manara.studyorganizer.utils.AppLocale.localizedContext(context)
        val bitmap = loadScaledBitmap(context, uri)
            ?: return@withContext ScannedImageItem(
                uri = uri,
                detectedPageId = null,
                ocrRawText = "",
                sharpnessScore = 0.0,
                status = PageCheckStatus.UNREADABLE,
                statusReason = locCtx.getString(com.manara.studyorganizer.R.string.ocr_unreadable_img)
            )

        val sharpness = computeSharpnessScore(bitmap)
        if (sharpness < MIN_SHARPNESS_THRESHOLD) {
            bitmap.recycle()
            return@withContext ScannedImageItem(
                uri = uri,
                detectedPageId = null,
                ocrRawText = "",
                sharpnessScore = sharpness,
                status = PageCheckStatus.UNREADABLE,
                statusReason = locCtx.getString(com.manara.studyorganizer.R.string.ocr_blurry)
            )
        }

        val ocrText = runMlKitOfflineOcr(bitmap)
        bitmap.recycle()

        val pageId = extractPageIdentifier(ocrText, bookName)
        if (pageId == null) {
            ScannedImageItem(
                uri = uri,
                detectedPageId = null,
                ocrRawText = ocrText,
                sharpnessScore = sharpness,
                status = PageCheckStatus.UNREADABLE,
                statusReason = locCtx.getString(com.manara.studyorganizer.R.string.ocr_no_page_num)
            )
        } else {
            ScannedImageItem(
                uri = uri,
                detectedPageId = pageId,
                ocrRawText = ocrText,
                sharpnessScore = sharpness,
                status = PageCheckStatus.NEW,
                statusReason = locCtx.getString(com.manara.studyorganizer.R.string.ocr_detected, pageId)
            )
        }
    }

    fun recomputeBatchStatuses(
        context: Context,
        items: List<ScannedImageItem>,
        bookName: String,
        db: StudyDatabaseHelper
    ): List<ScannedImageItem> {
        val locCtx = com.manara.studyorganizer.utils.AppLocale.localizedContext(context)
        val seenInBatch = mutableSetOf<String>()
        return items.map { item ->
            val pid = item.detectedPageId?.trim()
            if (pid.isNullOrEmpty()) {
                item.copy(status = PageCheckStatus.UNREADABLE)
            } else {
                val pNorm = ArabicNormalizer.normalize(pid)
                val alreadyInDb = db.isPageVerifiedForBook(bookName, pNorm)
                val alreadyInBatch = !seenInBatch.add(pNorm)
                if (alreadyInDb || alreadyInBatch) {
                    item.copy(
                        status = PageCheckStatus.DUPLICATE,
                        statusReason = if (alreadyInDb) {
                            locCtx.getString(com.manara.studyorganizer.R.string.ocr_dup_db, pid)
                        } else {
                            locCtx.getString(com.manara.studyorganizer.R.string.ocr_dup_batch, pid)
                        }
                    )
                } else {
                    item.copy(
                        status = PageCheckStatus.NEW,
                        statusReason = locCtx.getString(com.manara.studyorganizer.R.string.ocr_new_page, pid)
                    )
                }
            }
        }
    }

    fun finalizeAndWipeTempImages(
        context: Context,
        planId: String,
        bookName: String,
        requiredPages: Int,
        dateStr: String,
        items: List<ScannedImageItem>,
        db: StudyDatabaseHelper
    ): BatchVerificationSummary {
        val evaluated = recomputeBatchStatuses(context, items, bookName, db)
        val newPages = evaluated.filter { it.status == PageCheckStatus.NEW }.mapNotNull { it.detectedPageId }
        val dupCount = evaluated.count { it.status == PageCheckStatus.DUPLICATE }
        val unreadableCount = evaluated.count { it.status == PageCheckStatus.UNREADABLE }

        if (newPages.isNotEmpty()) {
            db.saveVerifiedPagesForBook(bookName, newPages, dateStr)
        }

        val status = if (newPages.size >= requiredPages) "منجز" else "غير منجز"
        db.upsertReadingDailyLog(
            com.manara.studyorganizer.data.ReadingDailyLog(
                id = "${planId}_$dateStr",
                planId = planId,
                bookName = bookName,
                dateStr = dateStr,
                status = status,
                newPagesCount = newPages.size,
                duplicateCount = dupCount,
                unreadableCount = unreadableCount,
                requiredPages = requiredPages,
                timestampMs = System.currentTimeMillis()
            )
        )

        // Strict Privacy: Do NOT save images; wipe all temporary reading camera/cache files immediately
        wipeTemporaryReadingImages(context)

        return BatchVerificationSummary(
            bookName = bookName,
            requiredPages = requiredPages,
            newCount = newPages.size,
            duplicateCount = dupCount,
            unreadableCount = unreadableCount,
            statusText = status
        )
    }

    fun wipeTemporaryReadingImages(context: Context) {
        try {
            context.cacheDir.listFiles()?.forEach { f ->
                if (f.name.startsWith("reading_tmp_")) {
                    f.delete()
                }
            }
            File(context.cacheDir, "reading_uploads").takeIf { it.exists() }?.deleteRecursively()
        } catch (_: Exception) {
        }
    }

    private fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            val optsBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, optsBounds)
            }
            var sample = 1
            while (optsBounds.outWidth / sample > 1400 || optsBounds.outHeight / sample > 1400) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun runMlKitOfflineOcr(bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            try {
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                val img = InputImage.fromBitmap(bitmap, 0)
                recognizer.process(img)
                    .addOnSuccessListener { result ->
                        recognizer.close()
                        if (cont.isActive) cont.resume(result.text.orEmpty())
                    }
                    .addOnFailureListener {
                        recognizer.close()
                        if (cont.isActive) cont.resume("")
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume("")
            }
        }
}
