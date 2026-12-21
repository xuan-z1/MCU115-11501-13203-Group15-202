package com.group15.cityweather.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.group15.cityweather.data.City
import com.group15.cityweather.data.CityDetail
import com.group15.cityweather.data.WeatherApi
import com.group15.cityweather.data.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface DetailState {
    data object Loading : DetailState
    data class Error(val message: String) : DetailState
    data class Success(val detail: CityDetail) : DetailState
}

class DetailViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = WeatherRepository(app)
    private val _state = MutableStateFlow<DetailState>(DetailState.Loading)
    val state: StateFlow<DetailState> = _state.asStateFlow()
    private var city: City? = null

    fun start(c: City) {
        if (city != null) return
        city = c
        load()
    }

    fun load() {
        val c = city ?: return
        if (!WeatherApi.hasKey) {
            _state.value = DetailState.Error("尚未設定 OpenWeather API Key")
            return
        }
        _state.value = DetailState.Loading
        viewModelScope.launch {
            _state.value = try {
                DetailState.Success(repo.loadDetail(c))
            } catch (e: Exception) {
                DetailState.Error(e.message ?: "未知錯誤")
            }
        }
    }
}
