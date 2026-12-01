package com.example.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    private val isoFormats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss"
    )

    fun parseIsoToMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        val cleaned = iso.trim().replace("+00:00", "Z")
        for (pattern in isoFormats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = utcZone
                }
                val date = sdf.parse(cleaned)
                if (date != null) return date.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun isExpired(iso: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
        val millis = parseIsoToMillis(iso) ?: return false
        return millis < nowMs
    }

    fun isFuture(iso: String?, nowMs: Long = System.currentTimeMillis()): Boolean {
        val millis = parseIsoToMillis(iso) ?: return false
        return millis > nowMs
    }

    fun nowIsoUtc(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = utcZone
        }
        return sdf.format(Date())
    }

    fun formatReadableDate(iso: String?): String {
        val millis = parseIsoToMillis(iso) ?: return iso.orEmpty()
        val sdf = SimpleDateFormat("yyyy-MM-dd  HH:mm", Locale.US)
        return sdf.format(Date(millis))
    }

    fun formatDurationMs(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
