package com.example.sunnyweather

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context

/**
 * @Description:
 * 需求分析与技术选型： 分析用户对天气预报应用的核心需求（如实时天气、多日预报、城市管理、界面美观等）。
 * 确定以Kotlin为开发语言，采用MVVM架构，并使用Android Jetpack组件库。
 * 系统架构与模块设计： 设计清晰的应用架构，主要包括以下模块：
 * 数据层： 负责从网络API获取天气数据，并使用Room数据库进行本地缓存。
 * 业务逻辑层： 使用Repository模式统一管理数据源，并通过ViewModel向UI层提供数据。
 * 表示层： 使用Activity/Fragment结合Data Binding或View Binding，构建响应式用户界面。
 * 核心功能开发：
 * 天气数据获取与展示： 集成第三方天气API，实现实时天气信息（温度、湿度、风速、天气状况图标）和未来多日（如7天）预报的获取与展示。
 * 城市定位与管理： 利用Android系统定位服务，实现自动定位并获取当前城市天气；提供城市搜索、添加和删除功能。
 * 数据持久化： 实现已添加城市的列表和基础天气信息的本地缓存，在无网络或网络不佳时提供离线浏览功能
 */
class SunnyWeatherApplication : Application() {
    companion object{
        @SuppressLint("StaticFieldLeak")
        lateinit var context: Context
        const val TOKEN = "GGpSMR3KGPHlQ2C6"
    }

    override fun onCreate() {
        super.onCreate()
        context = applicationContext
    }
}