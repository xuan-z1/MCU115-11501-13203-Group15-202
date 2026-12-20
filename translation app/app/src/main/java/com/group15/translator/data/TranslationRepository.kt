package com.group15.translator.data

import android.icu.text.Transliterator
import android.os.Build
import android.util.LruCache
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.tasks.await

/** 包裝 ML Kit：翻譯、語言偵測、語言包下載／刪除／查詢 */
class TranslationRepository {

    private val modelManager = RemoteModelManager.getInstance()
    private val languageId by lazy { LanguageIdentification.getClient() }

    /** 以「來源-目標」為 key 快取 Translator，被擠出時關閉釋放資源 */
    private val translators = object : LruCache<String, Translator>(3) {
        override fun entryRemoved(evicted: Boolean, key: String, old: Translator, new: Translator?) {
            old.close()
        }
    }

    private fun conditions(wifiOnly: Boolean): DownloadConditions =
        DownloadConditions.Builder().apply { if (wifiOnly) requireWifi() }.build()

    private fun translatorFor(source: String, target: String): Translator {
        val key = "$source-$target"
        return translators.get(key) ?: Translation.getClient(
            TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
        ).also { translators.put(key, it) }
    }

    /** 已下載的語言代碼（英文為內建，一律視為已下載） */
    suspend fun downloadedLanguages(): Set<String> {
        val models = modelManager.getDownloadedModels(TranslateRemoteModel::class.java).await()
        return models.map { it.language }.toSet() + TranslateLanguage.ENGLISH
    }

    suspend fun downloadModel(code: String, wifiOnly: Boolean) {
        modelManager.download(TranslateRemoteModel.Builder(code).build(), conditions(wifiOnly)).await()
    }

    suspend fun deleteModel(code: String) {
        modelManager.deleteDownloadedModel(TranslateRemoteModel.Builder(code).build()).await()
    }

    /** 偵測文字語言；無法辨識或 ML Kit 不支援時回傳 null */
    suspend fun identifyLanguage(text: String): String? {
        val tag = languageId.identifyLanguage(text).await()
        if (tag == "und") return null
        return TranslateLanguage.fromLanguageTag(tag)
    }

    /** 翻譯；缺少的語言模型會先下載（[onDownloading] 於開始下載前回呼） */
    suspend fun translate(
        text: String,
        source: String,
        target: String,
        wifiOnly: Boolean,
        downloaded: Set<String>,
        onDownloading: () -> Unit,
    ): String {
        val translator = translatorFor(source, target)
        if (source !in downloaded || target !in downloaded) onDownloading()
        translator.downloadModelIfNeeded(conditions(wifiOnly)).await()
        val result = translator.translate(text).await()
        return if (target == TranslateLanguage.CHINESE) toTraditional(result) else result
    }

    /** ML Kit 的中文模型輸出簡體字，用系統 ICU 轉成繁體（Android 10 以上） */
    private fun toTraditional(text: String): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { Transliterator.getInstance("Hans-Hant").transliterate(text) }.getOrDefault(text)
        } else text

    fun close() {
        translators.evictAll()
        languageId.close()
    }
}
