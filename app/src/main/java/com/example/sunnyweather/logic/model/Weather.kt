package com.example.sunnyweather.logic.model

/**
 * @Description:
 */
data class Weather(val realtime: RealtimeResponse.Realtime,val daily: DailyResponse.Daily)
