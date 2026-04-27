package com.example.mybudget

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

class SettingsBottomSheet(private val context: Context) {

    fun show() {
        val dialog = BottomSheetDialog(context)
        val view = LayoutInflater.from(context)
            .inflate(R.layout.bottom_sheet_settings, null)

        val editProfile = view.findViewById<View>(R.id.settingEditProfile)
        val theme = view.findViewById<View>(R.id.settingTheme)
        val currency = view.findViewById<View>(R.id.settingCurrency)
        val logout = view.findViewById<View>(R.id.settingLogout)
        val btnReset = view.findViewById<MaterialButton>(R.id.btnResetApp)
        btnReset.setOnClickListener {
            (context as? HomeDashBoard)?.performFullReset()
            dialog.dismiss() // Close the sheet immediately when clicked
        }

        editProfile.setOnClickListener {
            EditProfileBottomSheet(context).show("User")
        }

        theme.setOnClickListener {
            val intent = Intent(context, ThemeActivity::class.java)
            context.startActivity(intent)
            dialog.dismiss() // Clean UI: close settings before moving to the next screen
        }

        currency.setOnClickListener {
            Toast.makeText(context, "Currency preferences 💱", Toast.LENGTH_SHORT).show()
        }




        logout.setOnClickListener {
            AuthManager.logout()
            val intent = Intent(context, AuthActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            context.startActivity(intent)
            dialog.dismiss()
        }

        dialog.setContentView(view)
        dialog.show()
    }
}