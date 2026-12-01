package com.manara.studyorganizer.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.manara.studyorganizer.data.RingtoneConfig
import com.manara.studyorganizer.data.StudyDatabaseHelper
import com.manara.studyorganizer.utils.ArabicNormalizer

data class DiscoveredAudio(
    val filename: String,
    val assetPath: String,
    val matchedSectionKey: String?
)

object RingtoneRepository {
    val defaultSections = listOf(
        "prayers" to "الصلوات",
        "athkar" to "الأذكار",
        "exercises" to "التمارين",
        "schedule" to "المذاكرة والجدول",
        "quran" to "القرآن الكريم",
        "books" to "الكتب",
        "evaluation" to "التقييم",
        "zakat" to "الزكاة"
    )

    fun discoverAudioAssets(context: Context): List<DiscoveredAudio> {
        val files = try {
            context.assets.list("audio")?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        return files.map { fname ->
            val assetPath = "audio/$fname"
            val norm = ArabicNormalizer.normalize(fname)
            val matched = when {
                norm.contains("اذان") || norm.contains("adhan") || norm.contains("azan") -> "prayers"
                norm.contains("اذكار") || norm.contains("azkar") -> "athkar"
                norm.contains("تمارين") || norm.contains("exercise") -> "exercises"
                norm.contains("مذاكره") || norm.contains("study") -> "schedule"
                norm.contains("قران") || norm.contains("quran") -> "quran"
                norm.contains("قراءه") || norm.contains("read") || norm.contains("book") -> "books"
                norm.contains("تقييم") || norm.contains("rating") -> "evaluation"
                norm.contains("زكاه") || norm.contains("zakat") -> "zakat"
                else -> null
            }
            DiscoveredAudio(fname, assetPath, matched)
        }
    }

    fun getEffectiveRingtones(context: Context, db: StudyDatabaseHelper): List<RingtoneConfig> {
        val locCtx = com.manara.studyorganizer.utils.AppLocale.localizedContext(context)
        val discovered = discoverAudioAssets(context)
        val fallbackStudy = discovered.firstOrNull { it.matchedSectionKey == "schedule" }?.assetPath
            ?: discovered.firstOrNull()?.assetPath.orEmpty()

        return defaultSections.map { (key, fallbackLabel) ->
            val label = com.manara.studyorganizer.utils.AppLocale.sectionLabel(locCtx, key)
                .ifBlank { fallbackLabel }
            val savedPath = db.getSectionSetting("ringtone_override", key, "")
            val savedIsCustom = db.getSectionSetting("ringtone_custom", key, "0") == "1"
            if (savedPath.isNotBlank()) {
                val name = if (savedIsCustom) locCtx.getString(com.manara.studyorganizer.R.string.ringtones_custom) else savedPath.substringAfterLast('/')
                RingtoneConfig(key, label, savedPath, name, savedIsCustom)
            } else {
                val auto = discovered.firstOrNull { it.matchedSectionKey == key }
                val path = auto?.assetPath ?: fallbackStudy
                val name = auto?.filename ?: path.substringAfterLast('/')
                RingtoneConfig(key, label, path, name, false)
            }
        }
    }

    fun getSoundForSection(context: Context, db: StudyDatabaseHelper, sectionKey: String): String {
        return getEffectiveRingtones(context, db)
            .firstOrNull { it.sectionKey == sectionKey }
            ?.assetPath.orEmpty()
    }

    fun saveSectionRingtone(db: StudyDatabaseHelper, sectionKey: String, path: String, isCustomUri: Boolean) {
        db.setSectionSetting("ringtone_override", sectionKey, path)
        db.setSectionSetting("ringtone_custom", sectionKey, if (isCustomUri) "1" else "0")
    }
}

object NativeAudioPlayer {
    private var player: MediaPlayer? = null

    fun play(context: Context, pathOrUri: String, loop: Boolean = false, asAlarm: Boolean = false) {
        stop()
        if (pathOrUri.isBlank()) return
        try {
            val mp = MediaPlayer()
            val usage = if (asAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                mp.setDataSource(context.applicationContext, Uri.parse(pathOrUri))
            } else {
                val cleanPath = pathOrUri.removePrefix("/")
                val afd = context.assets.openFd(cleanPath)
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
            }
            mp.isLooping = loop
            mp.prepare()
            mp.start()
            player = mp
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        try {
            player?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {
        } finally {
            player = null
        }
    }
}
