package com.example.sunnyweather.ui.weather

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.sunnyweather.R
import com.example.sunnyweather.logic.model.WeatherEntity

class SavedCityAdapter(
    private val onCityClick: (WeatherEntity) -> Unit,
    private val onDeleteClick: (WeatherEntity) -> Unit
) : RecyclerView.Adapter<SavedCityAdapter.ViewHolder>() {

    private val cityList = mutableListOf<WeatherEntity>()

    fun setCities(cities: List<WeatherEntity>) {
        cityList.clear()
        cityList.addAll(cities)
        notifyDataSetChanged()
    }

    fun filter(keyword: String) {
        // 由外部传入已筛选列表
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_saved_city, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val city = cityList[position]
        holder.cityName.text = city.placeName
        holder.itemView.setOnClickListener { onCityClick(city) }
        holder.deleteBtn.setOnClickListener { onDeleteClick(city) }
    }

    override fun getItemCount() = cityList.size

    class ViewHolder(itemView: android.view.View) : RecyclerView.ViewHolder(itemView) {
        val cityName: TextView = itemView.findViewById(R.id.cityName)
        val deleteBtn: ImageButton = itemView.findViewById(R.id.deleteBtn)
    }
}
