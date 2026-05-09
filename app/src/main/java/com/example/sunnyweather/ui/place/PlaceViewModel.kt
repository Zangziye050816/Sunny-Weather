package com.example.sunnyweather.ui.place

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModel
import com.example.sunnyweather.logic.model.Place
import com.example.sunnyweather.logic.network.Repository

/**
 * @Description:逻辑层和ui层之间的一个桥梁
 */
class PlaceViewModel : ViewModel() {
    private val searchLiveData = MutableLiveData<String>()
    val placeList = ArrayList<Place>()
    private val _placeLiveData = MutableLiveData<Result<List<Place>>>()
    val placeLiveData: LiveData<Result<List<Place>>> = _placeLiveData

    init {
        searchLiveData.observeForever { query ->
            Repository.searchPlaces(query).observeForever { result ->
                _placeLiveData.value = result
            }
        }
    }

    fun searchPlaces(query: String) {
        searchLiveData.value = query
    }

    fun savePlace(place: Place) = Repository.savePlace(place)

    fun getSavedPlace() = Repository.getSavedPlace()

    fun isPlaceSaved() = Repository.isPlaceSaved()

}