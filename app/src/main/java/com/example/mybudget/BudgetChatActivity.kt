package com.example.mybudget

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.IOException
class BudgetChatActivity : AppCompatActivity() {

    private lateinit var userInput: EditText
    private lateinit var sendBtn: Button
    private lateinit var chatResponse: TextView

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_budget_chat)

        userInput = findViewById(R.id.userInput)
        sendBtn = findViewById(R.id.sendBtn)
        chatResponse = findViewById(R.id.chatResponse)

        val currentTheme = getSharedPreferences("app_settings", MODE_PRIVATE)
            .getString("theme_mode", "dark")

        if (currentTheme == "light") {
            chatResponse.setTextColor(getColor(R.color.light_text))
            userInput.setTextColor(getColor(R.color.light_text))
            userInput.setHintTextColor(getColor(R.color.light_subtext))
        }

        findViewById<TextView>(R.id.chipHostel).setOnClickListener {
            userInput.setText("How should I manage hostel expenses for ₹6000 this month?")
        }

        findViewById<TextView>(R.id.chipTrip).setOnClickListener {
            userInput.setText("Help me split a ₹4000 trip budget for 3 friends")
        }

        sendBtn.setOnClickListener {
            val question = userInput.text.toString()
            if (question.isNotBlank()) {
                askAi(question)
            }
        }
    }

    private fun askAi(question: String) {
        val apiKey = BuildConfig.GEMINI_API_KEY

        val json = JSONObject().apply {
            put("contents", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put(
                                "text",
                                """
                        You are MyBudget AI, a smart finance coach for students.
                        Only answer money, savings, and budgeting questions.
                        Keep replies within 3 short lines.
                        IMPORTANT:
                        If the user mentions an amount and number of days,
                        calculate a simple daily budget and split into:
                        essentials, transport, emergency, and flexible spend.
                        Do not give one word solutions. Act as a real finance buddy.
                        Give practical advice on saving, splitting, budgeting, and spending wisely.
                        User question: $question
                        """.trimIndent()
                            )
                        })
                    })
                })
            })

            put("generationConfig", JSONObject().apply {
                put("temperature", 0.4)
                put("maxOutputTokens", 80)
            })
        }

        val body = RequestBody.create(
            "application/json".toMediaTypeOrNull(),
            json.toString()
        )

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent?key=$apiKey")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                runOnUiThread {
                    chatResponse.text = "❌ Network error: ${e.message}"
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string() ?: ""

                try {
                    val text = JSONObject(result)
                        .getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text")

                    runOnUiThread {
                        chatResponse.text = " $text"
                    }

                } catch (e: Exception) {
                    runOnUiThread {
                        chatResponse.text = "❌ Gemini parse issue:\n$result"
                    }
                }
            }
        })
    }
}