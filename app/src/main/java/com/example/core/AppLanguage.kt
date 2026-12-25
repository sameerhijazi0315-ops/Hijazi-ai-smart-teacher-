package com.example.core

import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

enum class AppLanguage(
    val code: String,
    val nativeLabel: String,
    val shortLabel: String,
    val aiLanguageName: String,
    val layoutDirection: LayoutDirection,
    val ttsLocaleTag: String
) {
    EN(
        code = "EN",
        nativeLabel = "English",
        shortLabel = "EN",
        aiLanguageName = "English",
        layoutDirection = LayoutDirection.Ltr,
        ttsLocaleTag = "en-US"
    ),
    UR(
        code = "UR",
        nativeLabel = "اردو",
        shortLabel = "اردو",
        aiLanguageName = "Urdu (in authentic Urdu Nastaliq/Arabic script; never use Hindi or Devanagari)",
        layoutDirection = LayoutDirection.Rtl,
        ttsLocaleTag = "ur-PK"
    ),
    AR(
        code = "AR",
        nativeLabel = "العربية",
        shortLabel = "عربي",
        aiLanguageName = "Modern Standard Arabic (clear educational Arabic)",
        layoutDirection = LayoutDirection.Rtl,
        ttsLocaleTag = "ar"
    );

    val isRtl: Boolean
        get() = layoutDirection == LayoutDirection.Rtl

    fun toJavaLocale(): Locale = Locale.forLanguageTag(ttsLocaleTag)

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}
