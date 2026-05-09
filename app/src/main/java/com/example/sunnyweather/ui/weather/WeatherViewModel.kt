package com.example.sunnyweather.ui.weather

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import com.example.sunnyweather.logic.model.Weather
import com.example.sunnyweather.logic.network.Repository

/**
 * WeatherViewModel：负责触发天气刷新，并将结果通过 weatherLiveData 暴露给 Activity。
 * 每次 refreshWeather 会先移除旧 observer，再注册新 observer，避免累积。
 */
class WeatherViewModel : ViewModel() {

    var locationLng = ""
    var locationLat = ""
    var placeName = ""

    private val _weatherLiveData = MutableLiveData<Result<Weather>>()
    val weatherLiveData: LiveData<Result<Weather>> = _weatherLiveData

    // 持有当前 LiveData 引用，以便在刷新时移除旧 observer
    private var currentSource: LiveData<Result<Weather>>? = null
    private val weatherObserver = Observer<Result<Weather>> { result ->
        _weatherLiveData.value = result
    }

    /**
     * 刷新天气并保存到 Room（Repository.refreshWeather 内部会调用 saveWeather）
     * @param lng  经度
     * @param lat  纬度
     * @param name 城市名，不能为空，否则 Room 里存的城市名会为空
     */
    fun refreshWeather(lng: String, lat: String, name: String) {
        locationLng = lng
        locationLat = lat
        placeName = name

        // 移除旧 observer，防止多个 observer 同时回调
        currentSource?.removeObserver(weatherObserver)

        // 发起新的请求，并注册 observer
        val newSource = Repository.refreshWeather(lng, lat, name)
        newSource.observeForever(weatherObserver)
        currentSource = newSource
    }

    suspend fun getCachedWeather(lng: String, lat: String): Weather? {
        return Repository.getCachedWeather(lng, lat)
    }

    override fun onCleared() {
        super.onCleared()
        currentSource?.removeObserver(weatherObserver)
    }
}
