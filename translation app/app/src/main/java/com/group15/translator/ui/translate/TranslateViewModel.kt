package com.group15.translator.ui.translate

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.common.MlKitException
import com.group15.translator.R
import com.group15.translator.data.HistoryItem
import com.group15.translator.data.HistoryStore
import com.group15.translator.data.Language
import com.group15.translator.data.Prefs
import com.group15.translator.data.TranslationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface TranslateUi {
    data object Idle : TranslateUi
    data object Downloading : TranslateUi
    data object Translating : TranslateUi
    data class Success(val text: String, val historyId: Long) : TranslateUi
    data class Error(val message: String) : TranslateUi
}

/** 翻譯頁與紀錄頁共用（activityViewModels），所以紀錄頁點擊可回填 */
class TranslateViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TranslationRepository()
    private val prefs = Prefs(app)
    val history = HistoryStore.get(app)

    private val _source = MutableStateFlow(prefs.sourceCode)
    val source: StateFlow<String> = _source.asStateFlow()

    private val _target = MutableStateFlow(prefs.targetCode)
    val target: StateFlow<String> = _target.asStateFlow()

    private val _input = MutableStateFlow("")
    val input: StateFlow<String> = _input.asStateFlow()

    /** 自動偵測到的來源語言 */
    private val _detected = MutableStateFlow<String?>(null)
    val detected: StateFlow<String?> = _detected.asStateFlow()

    /** 偵測失敗（無法辨識）時為 true */
    private val _detectFailed = MutableStateFlow(false)
    val detectFailed: StateFlow<Boolean> = _detectFailed.asStateFlow()

    private val _ui = MutableStateFlow<TranslateUi>(TranslateUi.Idle)
    val ui: StateFlow<TranslateUi> = _ui.asStateFlow()

    private val _downloaded = MutableStateFlow(setOf(Language.ENGLISH))
    val downloaded: StateFlow<Set<String>> = _downloaded.asStateFlow()

    private var job: Job? = null

    init {
        refreshDownloaded()
    }

    fun refreshDownloaded() {
        viewModelScope.launch { runCatching { repo.downloadedLanguages() }.onSuccess { _downloaded.value = it } }
    }

    fun setSource(code: String) {
        if (code == _source.value) return
        _source.value = code
        prefs.sourceCode = code
        // 選到與目標相同的語言時，自動把目標換成另一種語言
        if (code != Language.AUTO && code == _target.value) {
            val newTarget = if (_source.value == Language.CHINESE) Language.ENGLISH else Language.CHINESE
            setTarget(newTarget, retranslate = false)
        }
        retranslate()
    }

    fun setTarget(code: String, retranslate: Boolean = true) {
        if (code == _target.value && retranslate) return
        _target.value = code
        prefs.targetCode = code
        val src = _source.value
        if (retranslate && src != Language.AUTO && src == code) {
            _source.value = Language.AUTO
            prefs.sourceCode = Language.AUTO
        }
        if (retranslate) retranslate()
    }

    /** 交換語言並把譯文帶回輸入框 */
    fun swap() {
        val src = _source.value
        val tgt = _target.value
        val newSource = tgt
        val newTarget = if (src == Language.AUTO) {
            _detected.value ?: if (tgt == Language.ENGLISH) Language.CHINESE else Language.ENGLISH
        } else src
        val result = (_ui.value as? TranslateUi.Success)?.text
        _source.value = newSource
        _target.value = newTarget
        prefs.sourceCode = newSource
        prefs.targetCode = newTarget
        if (result != null) _input.value = result
        retranslate()
    }

    fun onInputChanged(text: String) {
        if (text == _input.value) return
        _input.value = text
        job?.cancel()
        if (text.isBlank()) {
            _ui.value = TranslateUi.Idle
            _detected.value = null
            _detectFailed.value = false
            return
        }
        // 停止輸入 400ms 後才翻譯
        job = viewModelScope.launch {
            delay(400)
            run()
        }
    }

    fun translateNow() {
        job?.cancel()
        job = viewModelScope.launch { run() }
    }

    private fun retranslate() {
        job?.cancel()
        if (_input.value.isBlank()) {
            _ui.value = TranslateUi.Idle
            return
        }
        job = viewModelScope.launch { run() }
    }

    /** 從紀錄回填：直接顯示已存的譯文，不重新翻譯 */
    fun loadFromHistory(item: HistoryItem) {
        job?.cancel()
        _source.value = item.source
        _target.value = item.target
        prefs.sourceCode = item.source
        prefs.targetCode = item.target
        _input.value = item.srcText
        _detected.value = null
        _detectFailed.value = false
        _ui.value = TranslateUi.Success(item.dstText, item.id)
    }

    fun toggleFavorite(id: Long) = history.toggleFavorite(id)

    private suspend fun run() {
        val text = _input.value.trim()
        if (text.isEmpty()) {
            _ui.value = TranslateUi.Idle
            return
        }
        val ctx = getApplication<Application>()
        try {
            _detectFailed.value = false
            var src = _source.value
            if (src == Language.AUTO) {
                _ui.value = TranslateUi.Translating
                val detected = repo.identifyLanguage(text)
                _detected.value = detected
                if (detected == null) {
                    _detectFailed.value = true
                    _ui.value = TranslateUi.Error(ctx.getString(R.string.detected_unknown))
                    return
                }
                src = detected
            } else {
                _detected.value = null
            }
            val tgt = _target.value
            if (src == tgt) {
                _ui.value = TranslateUi.Success(text, history.add(src, tgt, text, text).id)
                return
            }
            _ui.value = TranslateUi.Translating
            var triedDownload = false
            val result = try {
                repo.translate(text, src, tgt, prefs.wifiOnly, _downloaded.value) {
                    triedDownload = true
                    _ui.value = TranslateUi.Downloading
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val network = triedDownload || (e is MlKitException && e.errorCode == MlKitException.NETWORK_ISSUE)
                _ui.value = TranslateUi.Error(
                    if (network) ctx.getString(R.string.error_network)
                    else ctx.getString(R.string.error_generic, e.message ?: e.javaClass.simpleName)
                )
                return
            }
            _ui.value = TranslateUi.Success(result, history.add(src, tgt, text, result).id)
            refreshDownloaded()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _ui.value = TranslateUi.Error(ctx.getString(R.string.error_generic, e.message ?: e.javaClass.simpleName))
        }
    }

    override fun onCleared() {
        repo.close()
    }
}
