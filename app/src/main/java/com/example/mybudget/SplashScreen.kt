package com.example.mybudget

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity

class SplashScreen : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({

            val prefs = getSharedPreferences("user_prefs", MODE_PRIVATE)
            val onboardingDone = prefs.getBoolean("onboarding_done", false)
            val currentUser = AuthManager.getCurrentUser()

            when {
                !onboardingDone -> {
                    startActivity(Intent(this, GetStarted::class.java))
                }

                currentUser != null -> {
                    startActivity(Intent(this, HomeDashBoard::class.java))
                }

                else -> {
                    startActivity(Intent(this, AuthActivity::class.java))
                }
            }

            finish()

        }, 1000)
    }
}