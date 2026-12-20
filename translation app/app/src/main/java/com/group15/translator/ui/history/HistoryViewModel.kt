package com.group15.translator.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group15.translator.data.HistoryItem
import com.group15.translator.data.HistoryStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class HistoryViewModel(app: Application) : AndroidViewModel(app) {
    private val store = HistoryStore.get(app)
    val onlyFavorites = MutableStateFlow(false)

    val items: StateFlow<List<HistoryItem>> = combine(store.items, onlyFavorites) { all, fav ->
        if (fav) all.filter { it.favorite } else all
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleFavorite(id: Long) = store.toggleFavorite(id)
    fun remove(item: HistoryItem) = store.remove(item.id)
    fun restore(item: HistoryItem) = store.restore(item)
    fun clearAll() = store.clear()
}
