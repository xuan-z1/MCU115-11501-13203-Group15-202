package com.group15.translator.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class HistoryItem(
    val id: Long,
    val source: String,
    val target: String,
    val srcText: String,
    val dstText: String,
    val time: Long,
    val favorite: Boolean = false,
)

/** 翻譯紀錄：SharedPreferences + JSON，最多 200 筆，以 StateFlow 對外提供 */
class HistoryStore private constructor(context: Context) {

    private val sp = context.applicationContext.getSharedPreferences("yi_history", Context.MODE_PRIVATE)
    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<HistoryItem>> = _items.asStateFlow()

    /** 新增紀錄；同語言對、同原文已存在時只更新譯文與時間，回傳該筆 */
    @Synchronized
    fun add(source: String, target: String, srcText: String, dstText: String): HistoryItem {
        val now = System.currentTimeMillis()
        val old = _items.value.firstOrNull { it.source == source && it.target == target && it.srcText == srcText }
        val item = old?.copy(dstText = dstText, time = now)
            ?: HistoryItem(now, source, target, srcText, dstText, now)
        val rest = _items.value.filter { it.id != item.id }
        commit((listOf(item) + rest).take(MAX))
        return item
    }

    @Synchronized
    fun toggleFavorite(id: Long) =
        commit(_items.value.map { if (it.id == id) it.copy(favorite = !it.favorite) else it })

    @Synchronized
    fun remove(id: Long) = commit(_items.value.filter { it.id != id })

    /** 復原刪除：依時間順序插回 */
    @Synchronized
    fun restore(item: HistoryItem) =
        commit((_items.value + item).sortedByDescending { it.time }.take(MAX))

    @Synchronized
    fun clear() = commit(emptyList())

    private fun commit(list: List<HistoryItem>) {
        _items.value = list
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("s", it.source).put("t", it.target)
                    .put("st", it.srcText).put("dt", it.dstText).put("time", it.time).put("fav", it.favorite)
            )
        }
        sp.edit { putString(KEY, arr.toString()) }
    }

    private fun load(): List<HistoryItem> = runCatching {
        val arr = JSONArray(sp.getString(KEY, "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            HistoryItem(
                o.getLong("id"), o.getString("s"), o.getString("t"), o.getString("st"),
                o.getString("dt"), o.getLong("time"), o.optBoolean("fav"),
            )
        }
    }.getOrDefault(emptyList())

    companion object {
        private const val KEY = "items"
        private const val MAX = 200

        @Volatile
        private var instance: HistoryStore? = null

        fun get(context: Context): HistoryStore =
            instance ?: synchronized(this) { instance ?: HistoryStore(context).also { instance = it } }
    }
}
