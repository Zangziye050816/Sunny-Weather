package com.example.sunnyweather.logic.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

@Entity(tableName = "weather")
@TypeConverters(ListConverter::class, DateConverter::class, AirQualityConverter::class, LifeIndexConverter::class)
data class WeatherEntity(
    @PrimaryKey val id: String,
    val placeName: String,
    val lng: String,
    val lat: String,
    val realtimeTemperature: Float = 0f,
    val realtimeSkycon: String = "",
    val realtimeAirQuality: RealtimeResponse.AirQuality? = null,
    val dailyTemperature: List<DailyResponse.Temperature> = emptyList(),
    val dailySkycon: List<DailyResponse.Skycon> = emptyList(),
    val dailyLifeIndex: DailyResponse.LifeIndex? = null,
    val updateTime: Long = 0L
)

class ListConverter {
    private val gson = Gson()

    @androidx.room.TypeConverter
    fun temperatureListToString(list: List<DailyResponse.Temperature>): String {
        return gson.toJson(list)
    }

    @androidx.room.TypeConverter
    fun stringToTemperatureList(json: String): List<DailyResponse.Temperature> {
        val type = object : TypeToken<List<DailyResponse.Temperature>>() {}.type
        return gson.fromJson(json, type)
    }

    @androidx.room.TypeConverter
    fun skyconListToString(list: List<DailyResponse.Skycon>): String {
        return gson.toJson(list)
    }

    @androidx.room.TypeConverter
    fun stringToSkyconList(json: String): List<DailyResponse.Skycon> {
        val type = object : TypeToken<List<DailyResponse.Skycon>>() {}.type
        return gson.fromJson(json, type)
    }
}

class DateConverter {
    @androidx.room.TypeConverter
    fun dateToLong(date: Date): Long {
        return date.time
    }

    @androidx.room.TypeConverter
    fun longToDate(time: Long): Date {
        return Date(time)
    }
}

class AirQualityConverter {
    private val gson = Gson()

    @androidx.room.TypeConverter
    fun airQualityToString(airQuality: RealtimeResponse.AirQuality?): String {
        if (airQuality == null) return ""
        return gson.toJson(airQuality)
    }

    @androidx.room.TypeConverter
    fun stringToAirQuality(json: String): RealtimeResponse.AirQuality? {
        if (json.isEmpty()) return null
        return gson.fromJson(json, RealtimeResponse.AirQuality::class.java)
    }
}

class LifeIndexConverter {
    private val gson = Gson()

    @androidx.room.TypeConverter
    fun lifeIndexToString(lifeIndex: DailyResponse.LifeIndex?): String {
        if (lifeIndex == null) return ""
        return gson.toJson(lifeIndex)
    }

    @androidx.room.TypeConverter
    fun stringToLifeIndex(json: String): DailyResponse.LifeIndex? {
        if (json.isEmpty()) return null
        return gson.fromJson(json, DailyResponse.LifeIndex::class.java)
    }
}