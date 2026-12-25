package com.reuben.quickplaces

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Place(val name: String, val destination: String)

class PlaceStore(context: Context) {
    val prefs = context.getSharedPreferences("places", Context.MODE_PRIVATE)

    fun load(): List<Place> {
        val array = JSONArray(prefs.getString("list", "[]"))
        return List(array.length()) {
            val o = array.getJSONObject(it)
            Place(o.getString("name"), o.getString("destination"))
        }
    }

    fun save(places: List<Place>) {
        val array = JSONArray()
        places.forEach {
            array.put(JSONObject().put("name", it.name).put("destination", it.destination))
        }
        prefs.edit().putString("list", array.toString()).apply()
    }
}
