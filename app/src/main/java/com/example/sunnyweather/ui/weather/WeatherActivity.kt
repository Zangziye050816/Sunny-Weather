package com.example.sunnyweather.ui.weather

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.sunnyweather.R
import com.example.sunnyweather.SunnyWeatherApplication
import com.example.sunnyweather.ui.place.PlaceFragment
import com.example.sunnyweather.logic.database.WeatherDatabase
import com.example.sunnyweather.logic.model.Weather
import com.example.sunnyweather.logic.model.getSky
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class WeatherActivity : AppCompatActivity() {

    var swipeRefresh: SwipeRefreshLayout? = null
    var navBtn: ImageButton? = null
    var drawerLayout: DrawerLayout? = null
    var placeName: TextView? = null
    var currentTemp: TextView? = null
    var currentSky: TextView? = null
    var currentAQI: TextView? = null
    var coldRiskText: TextView? = null
    var dressingText: TextView? = null
    var ultravioletText: TextView? = null
    var carWashingText: TextView? = null
    var nowLayout: RelativeLayout? = null
    var forecastLayout: LinearLayout? = null
    var weatherLayout: ScrollView? = null
    val viewModel: WeatherViewModel by lazy { ViewModelProvider(this)[WeatherViewModel::class.java] }

    private lateinit var savedCityAdapter: SavedCityAdapter
    private val allCities = mutableListOf<com.example.sunnyweather.logic.model.WeatherEntity>()

    // 广播接收器：接收保存城市成功的广播，刷新列表
    private var saveSuccessReceiver: android.content.BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 21) {
            val decorView = window.decorView
            decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            window.statusBarColor = Color.TRANSPARENT
        }
        setContentView(R.layout.activity_weather)
        if (viewModel.locationLng.isEmpty()) {
            viewModel.locationLng = intent.getStringExtra("location_lng") ?: ""
        }
        if (viewModel.locationLat.isEmpty()) {
            viewModel.locationLat = intent.getStringExtra("location_lat") ?: ""
        }
        if (viewModel.placeName.isEmpty()) {
            viewModel.placeName = intent.getStringExtra("place_name") ?: ""
        }
        placeName = findViewById(R.id.placeName)
        currentTemp = findViewById(R.id.currentTemp)
        currentSky = findViewById(R.id.currentSky)
        currentAQI = findViewById(R.id.currentAQI)
        carWashingText = findViewById(R.id.carWashingText)
        ultravioletText = findViewById(R.id.ultravioletText)
        dressingText = findViewById(R.id.dressingText)
        coldRiskText = findViewById(R.id.coldRiskText)
        nowLayout = findViewById(R.id.nowLayout)
        weatherLayout = findViewById(R.id.weatherLayout)
        forecastLayout = findViewById(R.id.forecastLayout)
        drawerLayout = findViewById(R.id.drawerLayout)
        swipeRefresh = findViewById(R.id.swipeRefresh)

        setupSavedCityList()

        viewModel.weatherLiveData.observe(this, Observer<Result<Weather>> { result ->
            val weather = result.getOrNull()
            if (weather != null) {
                showWeatherInfo(weather)
                loadSavedCities()
            } else {
                val exception = result.exceptionOrNull()
                val errorMsg = if (exception != null) {
                    "Failed to get weather: ${exception.message}"
                } else {
                    "Unable to get weather info"
                }
                Toast.makeText(this@WeatherActivity, "Failed to get weather", Toast.LENGTH_SHORT).show()
                exception?.printStackTrace()
            }
            swipeRefresh?.isRefreshing = false
        })
        navBtn = findViewById(R.id.navBtn)
        swipeRefresh?.setColorSchemeResources(R.color.colorPrimary)
        loadSavedCities()
        loadCachedWeatherIfAvailable()
        refreshWeather()
        swipeRefresh?.setOnRefreshListener {
            refreshWeather()
        }
        navBtn?.setOnClickListener {
            drawerLayout?.openDrawer(GravityCompat.START)
        }
        drawerLayout?.addDrawerListener(object : DrawerLayout.DrawerListener {
            override fun onDrawerStateChanged(newState: Int) {}
            override fun onDrawerSlide(drawerView: View, slideOffset: Float) {}
            override fun onDrawerOpened(drawerView: View) {
                loadSavedCities()
            }
            override fun onDrawerClosed(drawerView: View) {
                val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                manager.hideSoftInputFromWindow(drawerView.windowToken, InputMethodManager.HIDE_NOT_ALWAYS)
            }
        })

        // 注册保存成功广播接收器（Android 13+ 需要指定 RECEIVER_NOT_EXPORTED）
        try {
            saveSuccessReceiver = object : android.content.BroadcastReceiver() {
                override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
                    android.util.Log.d("SunnyWeather_Save", "Received save success broadcast, refreshing list")
                    loadSavedCities()
                }
            }
            registerReceiver(
                saveSuccessReceiver,
                android.content.IntentFilter(PlaceFragment.ACTION_SAVE_SUCCESS),
                android.content.Context.RECEIVER_NOT_EXPORTED
            )
        } catch (e: Exception) {
            android.util.Log.e("SunnyWeather_Save", "Failed to register receiver: ${e.message}", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // 注销广播接收器
        saveSuccessReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (e: Exception) {
                android.util.Log.e("SunnyWeather_Save", "Failed to unregister receiver: ${e.message}", e)
            }
        }
    }

    private fun setupSavedCityList() {
        val savedCityList = findViewById<RecyclerView>(R.id.savedCityList)
        val filterEdit = findViewById<EditText>(R.id.filterEdit)
        savedCityList.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(this)
        savedCityAdapter = SavedCityAdapter(
            onCityClick = { city ->
                viewModel.locationLng = city.lng
                viewModel.locationLat = city.lat
                viewModel.placeName = city.placeName
                refreshWeather()
                drawerLayout?.closeDrawers()
            },
            onDeleteClick = { city ->
                deleteSavedCity(city)
            }
        )
        savedCityList.adapter = savedCityAdapter

        filterEdit.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterCities(s.toString())
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    fun loadSavedCities() {
        val db = WeatherDatabase.getInstance(this)
        GlobalScope.launch(Dispatchers.IO) {
            val cities = db.weatherDao().getAllWeather()
            Log.d("SunnyWeather_Save", "loadSavedCities: found ${cities.size} cities in DB: ${cities.map { it.placeName }}")
            allCities.clear()
            allCities.addAll(cities)
            withContext(Dispatchers.Main) {
                savedCityAdapter.setCities(cities)
                Log.d("SunnyWeather_Save", "loadSavedCities: setCities called with ${cities.size} cities")
            }
        }
    }

    private fun filterCities(keyword: String) {
        if (keyword.isEmpty()) {
            savedCityAdapter.setCities(allCities)
        } else {
            val filtered = allCities.filter {
                it.placeName.contains(keyword, ignoreCase = true)
            }
            savedCityAdapter.setCities(filtered)
        }
    }

    private fun deleteSavedCity(city: com.example.sunnyweather.logic.model.WeatherEntity) {
        val db = WeatherDatabase.getInstance(this)
        GlobalScope.launch(Dispatchers.IO) {
            db.weatherDao().deleteWeather(city.id)
            withContext(Dispatchers.Main) {
                Toast.makeText(this@WeatherActivity, "Deleted: ${city.placeName}", Toast.LENGTH_SHORT).show()
                loadSavedCities()
            }
        }
    }

    fun refreshWeather() {
        viewModel.refreshWeather(viewModel.locationLng, viewModel.locationLat, viewModel.placeName)
        swipeRefresh?.isRefreshing = true
    }

    private fun loadCachedWeatherIfAvailable() {
        GlobalScope.launch(Dispatchers.IO) {
            val cachedWeather = viewModel.getCachedWeather(viewModel.locationLng, viewModel.locationLat)
            if (cachedWeather != null) {
                withContext(Dispatchers.Main) {
                    showWeatherInfo(cachedWeather)
                    Toast.makeText(this@WeatherActivity, "Using offline cached data", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showWeatherInfo(weather: Weather) {
        placeName?.text = viewModel.placeName
        val realtime = weather.realtime
        val daily = weather.daily
        val currentTempText = "${realtime.temperature.toInt()} ℃"
        currentTemp?.text = currentTempText
        currentSky?.text = getSky(realtime.skycon).info
        val currentPM25Text = "AQI: ${realtime.airQuality.aqi.chn.toInt()}"
        currentAQI?.text = currentPM25Text
        nowLayout?.setBackgroundResource(getSky(realtime.skycon).bg)
        forecastLayout?.removeAllViews()
        val days = daily.skycon.size
        for (i in 0 until days) {
            val skycon = daily.skycon[i]
            val temperature = daily.temperature[i]
            val view = LayoutInflater.from(this).inflate(R.layout.forecast_item, forecastLayout, false)
            val dateInfo = view.findViewById<TextView>(R.id.dateInfo)
            val skyIcon = view.findViewById<ImageView>(R.id.skyIcon)
            val skyInfo = view.findViewById<TextView>(R.id.skyInfo)
            val temperatureInfo = view.findViewById<TextView>(R.id.temperatureInfo)
            val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            dateInfo.text = simpleDateFormat.format(skycon.date)
            val sky = getSky(skycon.value)
            skyIcon.setImageResource(sky.icon)
            skyInfo.text = sky.info
            val tempText = "${temperature.min.toInt()} ~ ${temperature.max.toInt()} ℃"
            temperatureInfo.text = tempText
            forecastLayout?.addView(view)
        }
        val lifeIndex = daily.lifeIndex
        if (lifeIndex.coldRisk.isNotEmpty()) {
            coldRiskText?.text = lifeIndex.coldRisk[0].desc
        }
        if (lifeIndex.dressing.isNotEmpty()) {
            dressingText?.text = lifeIndex.dressing[0].desc
        }
        if (lifeIndex.ultraviolet.isNotEmpty()) {
            ultravioletText?.text = lifeIndex.ultraviolet[0].desc
        }
        if (lifeIndex.carWashing.isNotEmpty()) {
            carWashingText?.text = lifeIndex.carWashing[0].desc
        }
        weatherLayout?.visibility = View.VISIBLE
        android.util.Log.d("SunnyWeather_Save", "showWeatherInfo: weatherLayout set to VISIBLE")
    }
}
