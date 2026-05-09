package com.example.sunnyweather.ui.place

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.example.sunnyweather.R
import com.example.sunnyweather.logic.model.Place
import com.example.sunnyweather.logic.network.Repository
import com.example.sunnyweather.ui.weather.WeatherActivity
import com.example.sunnyweather.ui.weather.WeatherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlaceAdapter(private val fragment: PlaceFragment, private val placeList: List<Place>) :
    RecyclerView.Adapter<PlaceAdapter.ViewHolder>() {

    var onSaveSuccess: (() -> Unit)? = null

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val placeName: TextView = view.findViewById(R.id.placeName)
        val placeAddress: TextView = view.findViewById(R.id.placeAddress)
        val saveBtn: Button = view.findViewById(R.id.saveBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.place_item, parent, false)
        val holder = ViewHolder(view)

        holder.saveBtn.setOnClickListener {
            val position = holder.adapterPosition
            if (position < 0) return@setOnClickListener
            val place = placeList[position]
            // 用协程等待 suspend 函数完成后再提示
            GlobalScope.launch {
                try {
                    android.util.Log.d("SunnyWeather_Save", "Saving city: ${place.name}, lng=${place.location.lng}, lat=${place.location.lat}")
                    Repository.savePlaceToRoom(place)
                    Repository.savePlace(place)
                    android.util.Log.d("SunnyWeather_Save", "City saved successfully: ${place.name}")
                    withContext(Dispatchers.Main) {
                        Toast.makeText(parent.context, "City saved: ${place.name}", Toast.LENGTH_SHORT).show()
                        // 发送广播通知刷新保存的城市列表
                        val intent = android.content.Intent(PlaceFragment.ACTION_SAVE_SUCCESS)
                        parent.context.sendBroadcast(intent)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("SunnyWeather_Save", "Failed to save city: ${e.message}", e)
                    withContext(Dispatchers.Main) {
                        Toast.makeText(parent.context, "Failed to save city: ${place.name}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        holder.itemView.setOnClickListener {
            val position = holder.adapterPosition
            if (position < 0) return@setOnClickListener
            val place = placeList[position]
            val activity = fragment.activity
            if (activity is WeatherActivity) {
                activity.drawerLayout?.closeDrawers()
                val viewModel = ViewModelProvider(activity)[WeatherViewModel::class.java]
                viewModel.locationLng = place.location.lng
                viewModel.locationLat = place.location.lat
                viewModel.placeName = place.name
                activity.refreshWeather()
            } else {
                val intent = Intent(parent.context, WeatherActivity::class.java).apply {
                    putExtra("location_lng", place.location.lng)
                    putExtra("location_lat", place.location.lat)
                    putExtra("place_name", place.name)
                }
                fragment.startActivity(intent)
                fragment.activity?.finish()
            }
        }
        return holder
    }

    override fun getItemCount(): Int = placeList.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val place = placeList[position]
        holder.placeName.text = place.name
        holder.placeAddress.text = place.address
    }
}
