package com.example.domain

object InputSanitizer {

    private val controlCharsRegex = Regex("[\\p{Cntrl}&&[^\\n]]")
    private val multiSpaceRegex = Regex("[ \\t\\x0B\\f\\r]+")
    private val validFirestoreIdRegex = Regex("^[a-zA-Z0-9_-]{1,128}$")

    fun sanitizeSingleLine(raw: String?, maxLength: Int): String {
        if (raw.isNullOrBlank() || maxLength <= 0) return ""
        val cleaned = raw
            .replace("\r", " ")
            .replace("\n", " ")
            .replace(controlCharsRegex, "")
            .replace(multiSpaceRegex, " ")
            .trim()
        return if (cleaned.length > maxLength) cleaned.take(maxLength).trimEnd() else cleaned
    }

    fun sanitizeMultiline(raw: String?, maxLength: Int): String {
        if (raw.isNullOrBlank() || maxLength <= 0) return ""
        val cleaned = raw
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace(controlCharsRegex, "")
            .lines()
            .joinToString("\n") { it.replace(multiSpaceRegex, " ").trim() }
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
        return if (cleaned.length > maxLength) cleaned.take(maxLength).trimEnd() else cleaned
    }

    fun sanitizePhone(raw: String?, maxLength: Int = 25): String {
        if (raw.isNullOrBlank()) return ""
        val filtered = buildString(raw.length) {
            raw.trim().forEachIndexed { idx, ch ->
                when {
                    ch.isDigit() -> append(ch)
                    ch == '+' && idx == 0 -> append(ch)
                    ch == ' ' || ch == '-' -> append(ch)
                }
            }
        }.replace(multiSpaceRegex, " ").trim()
        return if (filtered.length > maxLength) filtered.take(maxLength).trimEnd() else filtered
    }

    fun sanitizeEmail(raw: String?, maxLength: Int = 160): String {
        return sanitizeSingleLine(raw, maxLength).lowercase()
    }

    fun isValidDocumentId(id: String): Boolean = validFirestoreIdRegex.matches(id)
}
