package com.reuben.quickplaces

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.widget.*

class MainActivity : Activity() {
    private lateinit var store: PlaceStore
    private lateinit var list: LinearLayout
    private lateinit var name: EditText
    private lateinit var destination: EditText
    private lateinit var category: Spinner

    private val card = Color.parseColor("#1B2130")
    private val accent = Color.parseColor("#3D7BFF")
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun round(color: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(16).toFloat()
    }

    private fun label(t: String, size: Float, color: Int = Color.WHITE) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color)
    }

    private fun button(t: String, color: Int, action: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; textSize = 16f; setTextColor(Color.WHITE)
        background = round(color); setOnClickListener { action() }
    }

    private fun field(h: String) = EditText(this).apply {
        hint = h; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
    }

    private fun LinearLayout.add(v: android.view.View, top: Int = 8) =
        addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })

    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = PlaceStore(this)
        name = field("Name, e.g. Home")
        destination = field("lat,lng or address")
        category = Spinner(this).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, CATEGORIES)
        }
        list = column()

        val form = column().apply {
            background = round(card)
            setPadding(dp(16), dp(12), dp(16), dp(16))
            add(name); add(destination); add(category)
            add(button("Use my current location", Color.parseColor("#2C3448")) {
                locate { destination.setText(it) }
            })
            add(button("Save place", accent) { savePlace() })
        }
        val root = column().apply {
            setPadding(dp(20), dp(24), dp(20), dp(24))
            add(label("Quick Places", 30f).apply { typeface = Typeface.DEFAULT_BOLD })
            add(label("One tap from your car screen", 14f, Color.GRAY), 2)
            add(button("🅿  I parked here", Color.parseColor("#1F9D6A")) {
                locate { store.put(Place(PARKED, it, "Other")); refresh() }
            }, 16)
            add(form, 16)
            add(label("Your places", 20f), 24)
            add(list)
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0E121B"))
            fitsSystemWindows = true
            addView(root)
        })
        if (savedInstanceState == null) receive(intent)
        refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        receive(intent)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    /** Fills the form from text shared by Maps or WhatsApp. */
    private fun receive(intent: Intent) {
        val shared = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val coords = Regex("""(-?\d{1,2}\.\d{3,}),\s*\+?(-?\d{1,3}\.\d{3,})""")
            .find(Uri.decode(shared))
        val title = shared.lines().firstOrNull { it.isNotBlank() && !it.contains("http") }
        name.setText(title?.take(30) ?: "")
        destination.setText(coords?.let { "${it.groupValues[1]},${it.groupValues[2]}" } ?: title ?: "")
        if (destination.text.isEmpty()) toast("This link has no location in it. Add lat,lng yourself.")
    }

    private fun savePlace() {
        val n = name.text.toString().trim()
        val d = destination.text.toString().trim()
        if (n.isEmpty() || d.isEmpty()) return toast("Enter a name and a location")
        store.put(Place(n, d, category.selectedItem as String))
        name.text.clear(); destination.text.clear()
        refresh()
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_LONG).show()

    private fun locate(done: (String) -> Unit) {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION), 1)
            return toast("Allow precise location, then tap again")
        }
        val manager = getSystemService(LocationManager::class.java)
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) return toast("Turn on location first")
        toast("Getting location…")
        @Suppress("DEPRECATION")
        manager.requestSingleUpdate(LocationManager.GPS_PROVIDER, object : LocationListener {
            override fun onLocationChanged(l: Location) = done("${l.latitude},${l.longitude}")
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Needed before Android 11")
            override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
        }, mainLooper)
    }

    private fun refresh() {
        list.removeAllViews()
        store.ranked().forEach { p ->
            list.add(column().apply {
                background = round(card)
                setPadding(dp(16), dp(14), dp(16), dp(14))
                add(label(p.name, 18f), 0)
                add(label("${p.category} · ${p.destination}", 13f, Color.GRAY), 2)
                setOnClickListener {
                    name.setText(p.name); destination.setText(p.destination)
                    category.setSelection(CATEGORIES.indexOf(p.category).coerceAtLeast(0))
                    toast("Edit above, then save")
                }
                setOnLongClickListener {
                    AlertDialog.Builder(context).setTitle("Delete ${p.name}?")
                        .setPositiveButton("Delete") { _, _ -> store.delete(p.name); refresh() }
                        .setNegativeButton("Keep", null).show()
                    true
                }
            }, 10)
        }
    }
}
