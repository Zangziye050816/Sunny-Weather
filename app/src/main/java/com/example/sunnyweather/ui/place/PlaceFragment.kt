package com.example.sunnyweather.ui.place

import android.content.Intent
import android.media.Image
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.View.*
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.sunnyweather.MainActivity
import com.example.sunnyweather.R
import com.example.sunnyweather.logic.model.Place
import com.example.sunnyweather.ui.weather.WeatherActivity
//import kotlinx.android.synthetic.main.fragment_place.*

/**
 * @Description: Place search page
 */
class PlaceFragment : Fragment() {
    var recyclerView: RecyclerView? = null
    var searchPlaceEdit: EditText? = null
    var bgImageView: ImageView? = null
    val viewModel: PlaceViewModel by lazy { ViewModelProvider(this)[PlaceViewModel::class.java] }
    private lateinit var adapter: PlaceAdapter

    // 广播动作：通知保存城市列表需要刷新
    companion object {
        const val ACTION_SAVE_SUCCESS = "com.example.sunnyweather.SAVE_SUCCESS"
    }
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_place, container, false)
        recyclerView = view.findViewById<RecyclerView>(R.id.recyclerView)
        searchPlaceEdit = view.findViewById<EditText>(R.id.searchPlaceEdit)
        bgImageView = view.findViewById<ImageView>(R.id.bgImageView)
        return view
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        if (activity is MainActivity && viewModel.isPlaceSaved()){
            val place = viewModel.getSavedPlace()
            val intent = Intent(context,WeatherActivity::class.java).apply {
                putExtra("location_lng",place.location.lng)
                putExtra("location_lat",place.location.lat)
                putExtra("place_name",place.name)
            }
            startActivity(intent)
            activity?.finish()
            return
        }
        val layoutManager = LinearLayoutManager(activity)
        recyclerView?.layoutManager = layoutManager
        adapter = PlaceAdapter(this, viewModel.placeList)
        // 保存成功后通过广播通知刷新，不需要设置 onSaveSuccess 回调
        recyclerView?.adapter = adapter

        searchPlaceEdit?.addTextChangedListener { editable ->
            val content = editable.toString()
            if (content.isNotEmpty()) {
                viewModel.searchPlaces(content)
            } else {
                recyclerView?.visibility = GONE
                bgImageView?.visibility = VISIBLE
                viewModel.placeList.clear()
                adapter.notifyDataSetChanged()
            }
        }
        viewModel.placeLiveData.observe(this, Observer<Result<List<com.example.sunnyweather.logic.model.Place>>> { result ->
            val places = result.getOrNull()
            if (places != null) {
                recyclerView?.visibility = VISIBLE
                bgImageView?.visibility = GONE
                viewModel.placeList.clear()
                viewModel.placeList.addAll(places)
                adapter.notifyDataSetChanged()
            } else {
                Toast.makeText(activity, "No locations found", Toast.LENGTH_SHORT).show()
                result.exceptionOrNull()?.printStackTrace()
            }
        })
    }
}