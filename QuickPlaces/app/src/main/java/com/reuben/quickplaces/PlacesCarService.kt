package com.reuben.quickplaces

import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.CarIcon
import androidx.car.app.model.GridItem
import androidx.car.app.model.GridTemplate
import androidx.car.app.model.ItemList
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

class PlacesCarService : CarAppService() {
    override fun createHostValidator(): HostValidator =
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = PlacesScreen(carContext)
    }
}

class PlacesScreen(carContext: CarContext, private val category: String? = null) : Screen(carContext), DefaultLifecycleObserver {
    private val store = PlaceStore(carContext)
    private val listener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> invalidate() }

    init { lifecycle.addObserver(this) }

    override fun onStart(owner: LifecycleOwner) {
        store.prefs.registerOnSharedPreferenceChangeListener(listener)
        invalidate()
    }

    override fun onStop(owner: LifecycleOwner) {
        store.prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    override fun onGetTemplate(): Template {
        val items = ItemList.Builder().setNoItemsMessage("Add places on your phone")
        store.ranked(category).take(6).forEach { place ->
            val tint = when (place.category) {
                "Fuel" -> CarColor.YELLOW
                "Food" -> CarColor.RED
                "Service" -> CarColor.GREEN
                else -> CarColor.BLUE
            }
            val icon = CarIcon.Builder(
                IconCompat.createWithResource(carContext, R.drawable.ic_place)
            ).setTint(tint).build()
            items.addItem(
                GridItem.Builder()
                    .setTitle(place.name)
                    .setImage(icon)
                    .setOnClickListener { navigate(place) }
                    .build()
            )
        }
        val grid = GridTemplate.Builder()
            .setTitle(category ?: "Quick Places")
            .setHeaderAction(if (category == null) Action.APP_ICON else Action.BACK)
            .setSingleList(items.build())
        if (category == null) {
            val types = Action.Builder().setTitle("Categories")
                .setOnClickListener { screenManager.push(CategoryScreen(carContext)) }
                .build()
            grid.setActionStrip(ActionStrip.Builder().addAction(types).build())
        }
        return grid.build()
    }

    private fun navigate(place: Place) {
        val coords = Regex("""\s*-?\d+(\.\d+)?\s*,\s*-?\d+(\.\d+)?\s*""")
        val uri = if (coords.matches(place.destination)) {
            "geo:" + place.destination.replace(" ", "")
        } else {
            "geo:0,0?q=" + Uri.encode(place.destination)
        }
        store.used(place)
        try {
            carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, Uri.parse(uri)))
        } catch (e: Exception) {
            CarToast.makeText(carContext, "Could not start navigation", CarToast.LENGTH_LONG).show()
        }
    }
}

class CategoryScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val rows = ItemList.Builder()
        CATEGORIES.forEach { c ->
            rows.addItem(Row.Builder().setTitle(c).setBrowsable(true)
                .setOnClickListener { screenManager.push(PlacesScreen(carContext, c)) }
                .build())
        }
        return ListTemplate.Builder().setTitle("Categories")
            .setHeaderAction(Action.BACK).setSingleList(rows.build()).build()
    }
}
