package com.group15.translator.data

import com.google.mlkit.nl.translate.TranslateLanguage
import java.util.Locale

/** 一種可翻譯的語言（code 為 ML Kit 的 BCP-47 代碼） */
data class Language(val code: String, val nameZh: String, val nameEn: String) {

    val isAuto: Boolean get() = code == AUTO

    /** TextToSpeech 與語音辨識使用的 Locale */
    val locale: Locale
        get() = if (code == TranslateLanguage.CHINESE) Locale.TRADITIONAL_CHINESE else Locale.forLanguageTag(code)

    companion object {
        const val AUTO = "auto"
        const val ENGLISH = TranslateLanguage.ENGLISH
        const val CHINESE = TranslateLanguage.CHINESE

        val auto = Language(AUTO, "自動偵測", "Auto detect")

        /** 全部 ML Kit 支援語言，依中文名稱排序 */
        val all: List<Language> by lazy {
            TranslateLanguage.getAllLanguages().map { build(it) }
                .sortedWith(compareBy(java.text.Collator.getInstance(Locale.TRADITIONAL_CHINESE)) { it.nameZh })
        }

        private val byCode: Map<String, Language> by lazy { all.associateBy { it.code } }

        fun of(code: String): Language = if (code == AUTO) auto else byCode[code] ?: build(code)

        private fun build(code: String): Language {
            val locale = Locale.forLanguageTag(code)
            val zh = if (code == CHINESE) "中文" else locale.getDisplayName(Locale.TRADITIONAL_CHINESE)
            val en = locale.getDisplayName(Locale.ENGLISH)
            return Language(code, zh.ifBlank { code }, en.ifBlank { code })
        }
    }
}
