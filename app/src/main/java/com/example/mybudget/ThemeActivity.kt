package com.example.mybudget

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class ThemeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_theme)
        val dark = findViewById<CardView>(R.id.cardDarkTheme)
        val light = findViewById<CardView>(R.id.cardLightTheme)

        dark.setOnClickListener {
            ThemeManager.saveTheme(this, "dark")
            ThemeManager.applySavedTheme(this)
            recreate()
        }



        light.setOnClickListener {
            ThemeManager.saveTheme(this, "light")
            ThemeManager.applySavedTheme(this)
            recreate()
        }
    }
}