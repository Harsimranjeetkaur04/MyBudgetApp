package com.example.mybudget

import android.content.Context
import android.view.LayoutInflater
import android.widget.Button
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog

class ProfileBottomSheet(private val context: Context) {

    fun show(userName: String) {
        val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

        val dialog = BottomSheetDialog(context)
        val view = LayoutInflater.from(context)
            .inflate(R.layout.bottom_sheet_profile, null)

        val nameText = view.findViewById<TextView>(R.id.tvProfileName)
        val emailText = view.findViewById<TextView>(R.id.tvProfileEmail)

        val inviteBtn = view.findViewById<Button>(R.id.btnInvite)
        val logoutBtn = view.findViewById<TextView>(R.id.btnLogout)

        nameText.text = prefs.getString("profile_name", userName)
        emailText.text = prefs.getString("profile_email", "$userName@mybudget.app")

        inviteBtn.setOnClickListener {
            dialog.dismiss()
        }

        logoutBtn.setOnClickListener {
            val userPrefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
            val privacyPrefs = context.getSharedPreferences("privacy_prefs", Context.MODE_PRIVATE)

            AuthManager.logout()

            userPrefs.edit().clear().apply()
            privacyPrefs.edit().clear().apply()

            val intent = android.content.Intent(context, AuthActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                        android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            context.startActivity(intent)
            dialog.dismiss()
        }

        dialog.setContentView(view)
        dialog.show()
    }
}