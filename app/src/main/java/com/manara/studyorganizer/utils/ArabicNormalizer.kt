package com.manara.studyorganizer.utils

object ArabicNormalizer {
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        var s = diacriticsRegex.replace(input, "")
        s = s.replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
        return s.trim().lowercase()
    }

    fun matches(text: String, query: String): Boolean {
        val nq = normalize(query)
        if (nq.isEmpty()) return true
        return normalize(text).contains(nq)
    }
}
