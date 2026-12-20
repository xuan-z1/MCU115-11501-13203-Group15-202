package com.group15.translator.data

import android.content.Context
import androidx.core.content.edit

/** 記住上次選擇的語言與下載設定 */
class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("yi_prefs", Context.MODE_PRIVATE)

    var sourceCode: String
        get() = sp.getString("source", Language.AUTO) ?: Language.AUTO
        set(v) = sp.edit { putString("source", v) }

    var targetCode: String
        get() = sp.getString("target", Language.CHINESE) ?: Language.CHINESE
        set(v) = sp.edit { putString("target", v) }

    var wifiOnly: Boolean
        get() = sp.getBoolean("wifi_only", false)
        set(v) = sp.edit { putBoolean("wifi_only", v) }
}
