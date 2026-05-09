package com.example.sunnyweather.logic.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.sunnyweather.logic.model.WeatherEntity

@Dao
interface WeatherDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeather(weather: WeatherEntity)

    @Query("SELECT * FROM weather WHERE id = :id")
    suspend fun getWeatherById(id: String): WeatherEntity?

    @Query("SELECT * FROM weather WHERE lng = :lng AND lat = :lat")
    suspend fun getWeatherByLocation(lng: String, lat: String): WeatherEntity?

    @Query("SELECT * FROM weather ORDER BY updateTime DESC")
    suspend fun getAllWeather(): List<WeatherEntity>

    @Query("DELETE FROM weather WHERE id = :id")
    suspend fun deleteWeather(id: String)

    @Query("DELETE FROM weather")
    suspend fun deleteAllWeather()

    @Query("SELECT COUNT(*) FROM weather")
    suspend fun getWeatherCount(): Int
}