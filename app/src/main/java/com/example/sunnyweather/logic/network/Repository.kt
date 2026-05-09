package com.example.sunnyweather.logic.network

import androidx.lifecycle.liveData
import com.example.sunnyweather.SunnyWeatherApplication
import com.example.sunnyweather.logic.dao.PlaceDao
import com.example.sunnyweather.logic.database.WeatherDatabase
import com.example.sunnyweather.logic.model.DailyResponse
import com.example.sunnyweather.logic.model.Place
import com.example.sunnyweather.logic.model.RealtimeResponse
import com.example.sunnyweather.logic.model.Weather
import com.example.sunnyweather.logic.model.WeatherEntity
import com.example.sunnyweather.logic.network.SunnyWeatherNetwork
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.util.Log
import java.lang.Exception
import java.lang.RuntimeException
import kotlin.coroutines.CoroutineContext

private const val TAG_SAVE = "SunnyWeather_Save"

/**
 * @Description:仓库层,数据获取和缓存的中间层
 */
object Repository {

    private const val TAG = "Repository"
    private val weatherDatabase by lazy { WeatherDatabase.getInstance(SunnyWeatherApplication.context) }

    fun savePlace(place: Place) = PlaceDao.savePlace(place)

    fun getSavedPlace() = PlaceDao.getSavedPlace()

    fun isPlaceSaved() = PlaceDao.isPlaceSaved()

    fun searchPlaces(query: String) = fire(Dispatchers.IO) {
        val placeResponse = SunnyWeatherNetwork.searchPlaces(query)
        if (placeResponse.status == "ok") {
            val places = placeResponse.places
            Result.success(places)
        } else {
            Result.failure(RuntimeException("response status is ${placeResponse.status}"))
        }
    }

    fun refreshWeather(lng: String, lat: String, placeName: String = "") = fire(Dispatchers.IO) {
        coroutineScope {
            try {
                Log.d(TAG, "refreshWeather: 开始获取天气数据, lng=$lng, lat=$lat")
                val deferredRealtime = async {
                    SunnyWeatherNetwork.getRealtimeWeather(lng, lat)
                }
                val deferredDaily = async {
                    SunnyWeatherNetwork.getDailyWeather(lng, lat)
                }
                val realtimeResponse = deferredRealtime.await()
                val dailyResponse = deferredDaily.await()

                Log.d(TAG, "refreshWeather: realtime status=${realtimeResponse.status}, daily status=${dailyResponse.status}")

                if (realtimeResponse.status == "ok" && dailyResponse.status == "ok") {
                    val weather = Weather(realtimeResponse.result.realtime, dailyResponse.result.daily)
                    saveWeather(lng, lat, weather, placeName)
                    Log.d(TAG, "refreshWeather: 获取天气成功")
                    Result.success(weather)
                } else {
                    Log.w(TAG, "refreshWeather: 网络响应状态异常, 尝试读取缓存")
                    val cachedWeather = getCachedWeather(lng, lat)
                    if (cachedWeather != null) {
                        Log.d(TAG, "refreshWeather: 读取缓存成功")
                        Result.success(cachedWeather)
                    } else {
                        Log.e(TAG, "refreshWeather: 网络响应失败且无缓存数据")
                        Result.failure(
                            RuntimeException(
                                "realtime response status is ${realtimeResponse.status}" +
                                        ", daily response status is ${dailyResponse.status}"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "refreshWeather: 网络请求异常: ${e.message}", e)
                val cachedWeather = getCachedWeather(lng, lat)
                if (cachedWeather != null) {
                    Log.d(TAG, "refreshWeather: 网络异常, 使用缓存数据")
                    Result.success(cachedWeather)
                } else {
                    Log.e(TAG, "refreshWeather: 网络异常且无缓存数据")
                    Result.failure(e)
                }
            }
        }
    }

    suspend fun getCachedWeather(lng: String, lat: String): Weather? {
        return withContext(Dispatchers.IO) {
            try {
                val entity = weatherDatabase.weatherDao().getWeatherByLocation(lng, lat)
                entity?.let {
                    val realtime = RealtimeResponse.Realtime(
                        it.realtimeTemperature,
                        it.realtimeSkycon,
                        it.realtimeAirQuality ?: RealtimeResponse.AirQuality(RealtimeResponse.AQI(0f))
                    )
                    val daily = DailyResponse.Daily(
                        it.dailyTemperature,
                        it.dailySkycon,
                        it.dailyLifeIndex ?: DailyResponse.LifeIndex(emptyList(), emptyList(), emptyList(), emptyList())
                    )
                    Weather(realtime, daily)
                }
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun saveWeather(lng: String, lat: String, weather: Weather, placeName: String) {
        withContext(Dispatchers.IO) {
            val entity = WeatherEntity(
                id = "$lng-$lat",
                placeName = placeName,
                lng = lng,
                lat = lat,
                realtimeTemperature = weather.realtime.temperature,
                realtimeSkycon = weather.realtime.skycon,
                realtimeAirQuality = weather.realtime.airQuality,
                dailyTemperature = weather.daily.temperature,
                dailySkycon = weather.daily.skycon,
                dailyLifeIndex = weather.daily.lifeIndex,
                updateTime = System.currentTimeMillis()
            )
            weatherDatabase.weatherDao().insertWeather(entity)
        }
    }

    /**
     * 只保存城市信息到 Room（不依赖天气数据）
     * 用于在搜索结果点击时预先保存城市，等天气加载后再更新完整数据
     */
    suspend fun saveCity(lng: String, lat: String, placeName: String) {
        withContext(Dispatchers.IO) {
            val existing = weatherDatabase.weatherDao().getWeatherByLocation(lng, lat)
            android.util.Log.d(TAG_SAVE, "saveCity: lng=$lng, lat=$lat, name=$placeName, existing=$existing")
            if (existing == null) {
                val entity = WeatherEntity(
                    id = "$lng-$lat",
                    placeName = placeName,
                    lng = lng,
                    lat = lat
                )
                weatherDatabase.weatherDao().insertWeather(entity)
                android.util.Log.d(TAG_SAVE, "saveCity: inserted $placeName")
            } else {
                android.util.Log.d(TAG_SAVE, "saveCity: $placeName already exists, skip insert")
            }
        }
    }

    private fun <T> fire(context: CoroutineContext, block: suspend () -> Result<T>) =
        liveData<Result<T>>(context) {
            val result = try {
                block()
            } catch (e: Exception) {
                Result.failure<T>(e)
            }
            emit(result)
        }

    /**
     * 将 Place 对象保存到 Room（供 PlaceAdapter 调用）
     */
    suspend fun savePlaceToRoom(place: Place) {
        saveCity(place.location.lng, place.location.lat, place.name)
    }
}