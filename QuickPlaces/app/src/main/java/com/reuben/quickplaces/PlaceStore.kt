package com.reuben.quickplaces

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs

val CATEGORIES = listOf("Favourite", "Fuel", "Food", "Service", "Other")
const val PARKED = "My parked car"

data class Place(
    val name: String,
    val destination: String,
    val category: String = "Favourite",
    val hours: List<Int> = emptyList()
)

class PlaceStore(context: Context) {
    val prefs = context.getSharedPreferences("places", Context.MODE_PRIVATE)

    fun load(): List<Place> {
        val a = JSONArray(prefs.getString("list", "[]"))
        return List(a.length()) { i ->
            val o = a.getJSONObject(i)
            val h = o.optJSONArray("hours") ?: JSONArray()
            Place(o.getString("name"), o.getString("destination"),
                o.optString("category", "Favourite"), List(h.length()) { h.getInt(it) })
        }
    }

    private fun save(places: List<Place>) {
        val a = JSONArray()
        places.forEach {
            a.put(JSONObject().put("name", it.name).put("destination", it.destination)
                .put("category", it.category).put("hours", JSONArray(it.hours)))
        }
        prefs.edit().putString("list", a.toString()).apply()
    }

    fun put(place: Place) = save(load().filter { it.name != place.name } + place)
    fun delete(name: String) = save(load().filter { it.name != name })

    private fun now() = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    fun used(place: Place) = put(place.copy(hours = (place.hours + now()).takeLast(30)))

    /** Places usually visited around this hour come first. */
    fun ranked(category: String? = null): List<Place> {
        val hour = now()
        return load().filter { category == null || it.category == category }
            .sortedByDescending { p ->
                p.hours.size + 3 * p.hours.count { minOf(abs(it - hour), 24 - abs(it - hour)) <= 2 }
            }
    }
}
