package com.group15.translator.ui.models

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group15.translator.R
import com.group15.translator.data.Language
import com.group15.translator.data.Prefs
import com.group15.translator.data.TranslationRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ModelState { BUILTIN, DOWNLOADED, DOWNLOADING, NONE }

data class ModelRow(val language: Language, val state: ModelState)

data class ModelsUi(val rows: List<ModelRow>, val downloadedCount: Int, val total: Int)

class ModelsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TranslationRepository()
    private val prefs = Prefs(app)

    private val downloaded = MutableStateFlow(setOf(Language.ENGLISH))
    private val downloading = MutableStateFlow(emptySet<String>())
    val query = MutableStateFlow("")

    private val _wifiOnly = MutableStateFlow(prefs.wifiOnly)
    val wifiOnly: StateFlow<Boolean> = _wifiOnly

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val ui: StateFlow<ModelsUi> = combine(downloaded, downloading, query) { done, busy, q ->
        val all = Language.all.map {
            ModelRow(
                it, when {
                    it.code == Language.ENGLISH -> ModelState.BUILTIN
                    it.code in busy -> ModelState.DOWNLOADING
                    it.code in done -> ModelState.DOWNLOADED
                    else -> ModelState.NONE
                }
            )
        }
        val filtered = all.filter {
            q.isEmpty() || it.language.nameZh.contains(q, true) || it.language.nameEn.contains(q, true) ||
                it.language.code.contains(q, true)
        }
        // 已下載（含內建）在前，其次下載中，其餘維持中文名稱順序
        val sorted = filtered.sortedBy {
            when (it.state) {
                ModelState.BUILTIN -> 0
                ModelState.DOWNLOADED -> 1
                ModelState.DOWNLOADING -> 2
                ModelState.NONE -> 3
            }
        }
        ModelsUi(sorted, all.count { it.state == ModelState.BUILTIN || it.state == ModelState.DOWNLOADED }, all.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ModelsUi(emptyList(), 1, Language.all.size))

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { runCatching { repo.downloadedLanguages() }.onSuccess { downloaded.value = it } }
    }

    fun setWifiOnly(value: Boolean) {
        _wifiOnly.value = value
        prefs.wifiOnly = value
    }

    fun download(language: Language) {
        if (language.code in downloading.value) return
        val ctx = getApplication<Application>()
        downloading.value += language.code
        viewModelScope.launch {
            try {
                repo.downloadModel(language.code, _wifiOnly.value)
                _messages.send(ctx.getString(R.string.models_download_done, language.nameZh))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _messages.send(ctx.getString(R.string.models_download_failed, language.nameZh))
            } finally {
                downloading.value -= language.code
                refresh()
            }
        }
    }

    fun delete(language: Language) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            runCatching { repo.deleteModel(language.code) }
            refresh()
            _messages.send(ctx.getString(R.string.models_deleted, language.nameZh))
        }
    }

    override fun onCleared() {
        repo.close()
    }
}
