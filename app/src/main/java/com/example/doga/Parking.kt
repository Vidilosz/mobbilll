package com.example.doga

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Parking(
    val id: Long = 0,
    val plate: String,
    val arrivalTime: Long,
    val departureTime: Long? = null,
    val fee: Int? = null
)

class ParkingDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "parking.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        val createTableQuery = """
            CREATE TABLE parking (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                plate TEXT NOT NULL,
                arrival_time INTEGER NOT NULL,
                departure_time INTEGER,
                fee INTEGER
            )
        """.trimIndent()
        db.execSQL(createTableQuery)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS parking")
        onCreate(db)
    }

    fun addParking(plate: String, arrivalTime: Long): Long {
        val values = ContentValues().apply {
            put("plate", plate.trim().uppercase())
            put("arrival_time", arrivalTime)
            putNull("departure_time")
            putNull("fee")
        }
        return writableDatabase.insert("parking", null, values)
    }

    fun isPlateCurrentlyParked(plate: String): Boolean {
        val cursor = readableDatabase.query(
            "parking",
            arrayOf("id"),
            "UPPER(plate) = ? AND departure_time IS NULL",
            arrayOf(plate.trim().uppercase()),
            null,
            null,
            null
        )
        val exists = cursor.count > 0
        cursor.close()
        return exists
    }

    fun getActiveParkings(): List<Parking> {
        val list = mutableListOf<Parking>()
        val cursor = readableDatabase.query(
            "parking",
            null,
            "departure_time IS NULL",
            null,
            null,
            null,
            "arrival_time DESC"
        )
        with(cursor) {
            while (moveToNext()) {
                val id = getLong(getColumnIndexOrThrow("id"))
                val plate = getString(getColumnIndexOrThrow("plate"))
                val arrivalTime = getLong(getColumnIndexOrThrow("arrival_time"))
                list.add(Parking(id = id, plate = plate, arrivalTime = arrivalTime))
            }
            close()
        }
        return list
    }

    fun getHistoryParkings(): List<Parking> {
        val list = mutableListOf<Parking>()
        val cursor = readableDatabase.query(
            "parking",
            null,
            "departure_time IS NOT NULL",
            null,
            null,
            null,
            "departure_time DESC"
        )
        with(cursor) {
            while (moveToNext()) {
                val id = getLong(getColumnIndexOrThrow("id"))
                val plate = getString(getColumnIndexOrThrow("plate"))
                val arrivalTime = getLong(getColumnIndexOrThrow("arrival_time"))
                val departureTime = if (!isNull(getColumnIndexOrThrow("departure_time"))) {
                    getLong(getColumnIndexOrThrow("departure_time"))
                } else null
                val fee = if (!isNull(getColumnIndexOrThrow("fee"))) {
                    getInt(getColumnIndexOrThrow("fee"))
                } else null

                list.add(
                    Parking(
                        id = id,
                        plate = plate,
                        arrivalTime = arrivalTime,
                        departureTime = departureTime,
                        fee = fee
                    )
                )
            }
            close()
        }
        return list
    }

    fun departCar(id: Long, departureTime: Long, fee: Int): Boolean {
        val values = ContentValues().apply {
            put("departure_time", departureTime)
            put("fee", fee)
        }
        val rows = writableDatabase.update("parking", values, "id = ?", arrayOf(id.toString()))
        return rows > 0
    }

    fun deleteHistoryItem(id: Long): Boolean {
        val rows = writableDatabase.delete(
            "parking",
            "id = ? AND departure_time IS NOT NULL",
            arrayOf(id.toString())
        )
        return rows > 0
    }

    fun getTotalRevenue(): Int {
        val cursor = readableDatabase.rawQuery(
            "SELECT SUM(fee) FROM parking WHERE departure_time IS NOT NULL",
            null
        )
        var total = 0
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            total = cursor.getInt(0)
        }
        cursor.close()
        return total
    }
}

object FeePreferences {
    private const val PREF_NAME = "parking_preferences"
    private const val KEY_HOURLY_RATE = "hourly_rate"
    const val DEFAULT_HOURLY_RATE = 600

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun getHourlyRate(context: Context): Int {
        return getPrefs(context).getInt(KEY_HOURLY_RATE, DEFAULT_HOURLY_RATE)
    }

    fun setHourlyRate(context: Context, rate: Int) {
        getPrefs(context).edit().putInt(KEY_HOURLY_RATE, rate).apply()
    }
}

object TimeUtils {

    fun formatTimeHHmm(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy.MM.dd HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDuration(durationMillis: Long): String {
        val totalMinutes = (durationMillis / 60000).coerceAtLeast(0)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours óra $minutes perc"
            hours > 0 -> "$hours óra"
            else -> "$minutes perc"
        }
    }

    fun calculateFee(arrivalTime: Long, departureTime: Long, hourlyRate: Int): Int {
        val durationMillis = (departureTime - arrivalTime).coerceAtLeast(0)
        val durationMinutes = Math.ceil(durationMillis / 60000.0).toLong()
        val hours = Math.max(1L, Math.ceil(durationMinutes / 60.0).toLong())
        return (hours * hourlyRate).toInt()
    }
}
