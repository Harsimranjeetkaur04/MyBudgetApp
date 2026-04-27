package com.example.mybudget

import android.content.Context
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import com.google.android.material.bottomsheet.BottomSheetDialog

class EditProfileBottomSheet(private val context: Context) {

    fun show(userName: String) {
        val prefs = context.getSharedPreferences("user_prefs", Context.MODE_PRIVATE)

        val dialog = BottomSheetDialog(context)
        val view = LayoutInflater.from(context)
            .inflate(R.layout.bottom_sheet_edit_profile, null)

        val editName = view.findViewById<EditText>(R.id.editName)
        val editEmail = view.findViewById<EditText>(R.id.editEmail)
        val editBio = view.findViewById<EditText>(R.id.editBio)
        val saveBtn = view.findViewById<Button>(R.id.btnSaveEditProfile)

        editName.setText(prefs.getString("profile_name", userName))
        editEmail.setText(prefs.getString("profile_email", "$userName@mybudget.app"))
        editBio.setText(prefs.getString("profile_bio", "Saving smarter every day 💸"))

        saveBtn.setOnClickListener {
            prefs.edit()
                .putString("profile_name", editName.text.toString())
                .putString("profile_email", editEmail.text.toString())
                .putString("profile_bio", editBio.text.toString())
                .apply()

            dialog.dismiss()
        }

        dialog.setContentView(view)
        dialog.show()
    }
}