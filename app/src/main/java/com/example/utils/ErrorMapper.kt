package com.example.utils

import com.example.ui.theme.AppLanguage
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ErrorMapper {

    fun isNoInternet(t: Throwable): Boolean =
        t is UnknownHostException || t is SocketTimeoutException || t is IOException

    fun parseSupabaseErrorMessage(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return try {
            val json = JSONObject(raw)
            json.optString("error_description")
                .ifBlank { json.optString("msg") }
                .ifBlank { json.optString("message") }
                .ifBlank { json.optString("error") }
                .ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    fun mapAuthError(raw: String?, language: AppLanguage): String {
        val msg = parseSupabaseErrorMessage(raw) ?: raw.orEmpty()
        val lower = msg.lowercase()
        return when {
            lower.contains("invalid login credentials") || lower.contains("invalid_credentials") -> when (language) {
                AppLanguage.KURDISH_SORANI -> "ئیمەیڵ یان وشەی نهێنی هەڵەیە."
                AppLanguage.ARABIC -> "البريد الإلكتروني أو كلمة المرور غير صحيحة."
                AppLanguage.ENGLISH -> "Invalid email or password."
            }
            lower.contains("email not confirmed") -> when (language) {
                AppLanguage.KURDISH_SORANI -> "تکایە سەرەتا ئیمەیڵەکەت پشتڕاست بکەرەوە."
                AppLanguage.ARABIC -> "يرجى تأكيد بريدك الإلكتروني أولاً."
                AppLanguage.ENGLISH -> "Please verify your email address first."
            }
            lower.contains("user already registered") || lower.contains("already exists") -> when (language) {
                AppLanguage.KURDISH_SORANI -> "ئەم ئیمەیڵە پێشتر تۆمار کراوە."
                AppLanguage.ARABIC -> "هذا البريد الإلكتروني مسجل مسبقاً."
                AppLanguage.ENGLISH -> "This email is already registered."
            }
            lower.contains("password should be at least") -> when (language) {
                AppLanguage.KURDISH_SORANI -> "وشەی نهێنی دەبێت لانیکەم ٦ پیت بێت."
                AppLanguage.ARABIC -> "يجب أن تكون كلمة المرور 6 أحرف على الأقل."
                AppLanguage.ENGLISH -> "Password must be at least 6 characters."
            }
            lower.contains("account_suspended") -> when (language) {
                AppLanguage.KURDISH_SORANI -> "ئەم هەژمارە لەلایەن ئەدمینەوە ڕاگیراوە."
                AppLanguage.ARABIC -> "تم إيقاف هذا الحساب من قبل الإدارة."
                AppLanguage.ENGLISH -> "This account has been suspended by an administrator."
            }
            lower.contains("account_expired") -> when (language) {
                AppLanguage.KURDISH_SORANI -> "ماوەی بەشداریکردنی ئەم هەژمارە بەسەرچووە."
                AppLanguage.ARABIC -> "انتهت صلاحية اشتراك هذا الحساب."
                AppLanguage.ENGLISH -> "Your account subscription has expired."
            }
            lower.contains("device_limit_exceeded") -> when (language) {
                AppLanguage.KURDISH_SORANI -> "سنووری ئامێرە ڕێگەپێدراوەکان تەواو بووە."
                AppLanguage.ARABIC -> "تم الوصول للحد الأقصى للأجهزة المسموح بها."
                AppLanguage.ENGLISH -> "Allowed device limit reached."
            }
            lower.contains("rate limit") || lower.contains("too many requests") -> when (language) {
                AppLanguage.KURDISH_SORANI -> "هەوڵی زۆر دراوە، تکایە چەند خولەکێک چاوەڕوان بە."
                AppLanguage.ARABIC -> "محاولات كثيرة جداً، يرجى الانتظار قليلاً."
                AppLanguage.ENGLISH -> "Too many attempts. Please wait a moment."
            }
            msg.isNotBlank() -> msg
            else -> when (language) {
                AppLanguage.KURDISH_SORANI -> "هەڵەیەک ڕوویدا لە کاتی پەیوەندیکردن."
                AppLanguage.ARABIC -> "حدث خطأ أثناء الاتصال."
                AppLanguage.ENGLISH -> "A connection error occurred."
            }
        }
    }

    fun mapNetworkError(t: Throwable, language: AppLanguage): String {
        return if (isNoInternet(t)) {
            when (language) {
                AppLanguage.KURDISH_SORANI -> "پەیوەندی ئینتەرنێت نییە یان سێرڤەر وەڵام ناداتەوە."
                AppLanguage.ARABIC -> "لا يوجد اتصال بالإنترنت أو الخادم لا يستجيب."
                AppLanguage.ENGLISH -> "No internet connection or server timeout."
            }
        } else {
            t.localizedMessage ?: when (language) {
                AppLanguage.KURDISH_SORANI -> "هەڵەیەکی چاوەڕواننەکراو ڕوویدا."
                AppLanguage.ARABIC -> "حدث خطأ غير متوقع."
                AppLanguage.ENGLISH -> "An unexpected error occurred."
            }
        }
    }
}
