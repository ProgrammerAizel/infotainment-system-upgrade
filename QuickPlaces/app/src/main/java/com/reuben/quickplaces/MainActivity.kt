package com.reuben.quickplaces

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView

class MainActivity : Activity() {
    private lateinit var store: PlaceStore
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = PlaceStore(this)

        val name = EditText(this).apply { hint = "Name (e.g. Home)" }
        val destination = EditText(this).apply { hint = "Address, or lat,lng" }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val add = Button(this).apply {
            text = "Add place"
            setOnClickListener {
                val n = name.text.toString().trim()
                val d = destination.text.toString().trim()
                if (n.isNotEmpty() && d.isNotEmpty()) {
                    store.save(store.load() + Place(n, d))
                    name.text.clear()
                    destination.text.clear()
                    refresh()
                }
            }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            addView(name)
            addView(destination)
            addView(add)
            addView(list)
        }
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            addView(root)
        })
        refresh()
    }

    private fun refresh() {
        list.removeAllViews()
        store.load().forEachIndexed { index, place ->
            list.addView(Button(this).apply {
                text = "${place.name}  (hold to delete)"
                setOnLongClickListener {
                    store.save(store.load().filterIndexed { i, _ -> i != index })
                    refresh()
                    true
                }
            })
        }
    }
}
