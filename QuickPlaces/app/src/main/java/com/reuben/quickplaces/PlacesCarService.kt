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

class PlacesScreen(carContext: CarContext) : Screen(carContext), DefaultLifecycleObserver {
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
        val icon = CarIcon.Builder(
            IconCompat.createWithResource(carContext, R.drawable.ic_place)
        ).build()
        val items = ItemList.Builder().setNoItemsMessage("Add places on your phone")
        store.load().take(6).forEach { place ->
            items.addItem(
                GridItem.Builder()
                    .setTitle(place.name)
                    .setImage(icon)
                    .setOnClickListener { navigate(place) }
                    .build()
            )
        }
        return GridTemplate.Builder()
            .setTitle("Quick Places")
            .setHeaderAction(Action.APP_ICON)
            .setSingleList(items.build())
            .build()
    }

    private fun navigate(place: Place) {
        val coords = Regex("""\s*-?\d+(\.\d+)?\s*,\s*-?\d+(\.\d+)?\s*""")
        val uri = if (coords.matches(place.destination)) {
            "geo:" + place.destination.replace(" ", "")
        } else {
            "geo:0,0?q=" + Uri.encode(place.destination)
        }
        try {
            carContext.startCarApp(Intent(CarContext.ACTION_NAVIGATE, Uri.parse(uri)))
        } catch (e: Exception) {
            CarToast.makeText(carContext, "Could not start navigation", CarToast.LENGTH_LONG).show()
        }
    }
}
