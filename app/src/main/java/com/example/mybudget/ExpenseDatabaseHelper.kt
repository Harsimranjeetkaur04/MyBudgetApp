package com.example.mybudget

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ExpenseDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "expenses.db"
        private const val DATABASE_VERSION = 3// Incremented to trigger onUpgrade

        const val TABLE_NAME = "expenses"
        const val COLUMN_ID = "id"
        const val COLUMN_CATEGORY = "category"
        const val COLUMN_AMOUNT = "amount"
        const val COLUMN_TIMESTAMP = "timestamp" // New column
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_NAME (
                $COLUMN_ID TEXT PRIMARY KEY,
                $COLUMN_CATEGORY TEXT,
                $COLUMN_AMOUNT INTEGER,
                $COLUMN_TIMESTAMP INTEGER
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    // This handles adding the column for existing users
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_TIMESTAMP INTEGER DEFAULT 0")
        }
    }

    fun insertExpense(id: String, category: String, amount: Int): Boolean {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_ID, id)
            put(COLUMN_CATEGORY, category)
            put(COLUMN_AMOUNT, amount)
            put(COLUMN_TIMESTAMP, System.currentTimeMillis())
        }
        val result = db.insert(TABLE_NAME, null, values)
        db.close()
        return result != -1L
    }

    fun getAllExpenses(): List<Expense> {
        val expenses = mutableListOf<Expense>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_NAME ORDER BY $COLUMN_TIMESTAMP DESC", null) // Sort by time

        if (cursor.moveToFirst()) {
            do {
                val id = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ID))
                val category = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY))
                val amount = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_AMOUNT))
                val time = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP))

                expenses.add(Expense(id, category, amount, time))
            } while (cursor.moveToNext())
        }
        cursor.close()
        return expenses
    }
    // Inside ExpenseDatabaseHelper.kt
    fun deleteExpenseById(id: String): Boolean {
        val db = writableDatabase
        val result = db.delete(
            TABLE_NAME,
            "$COLUMN_ID = ?",
            arrayOf(id)
        )
        db.close()
        return result > 0
    }
}