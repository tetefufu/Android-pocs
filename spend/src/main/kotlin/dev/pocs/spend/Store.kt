package dev.pocs.spend

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.MutableStateFlow

/** A row with a null value is a bank notification that was not recognised as a spend. */
data class Row(val id: Long, val bank: String, val description: String, val value: String?, val time: Long, val raw: String)

class Store private constructor(context: Context) : SQLiteOpenHelper(context, "spend.db", null, 1) {
    val changes = MutableStateFlow(0)

    override fun onCreate(db: SQLiteDatabase) = db.execSQL(
        "CREATE TABLE spend(id INTEGER PRIMARY KEY, bank TEXT NOT NULL, description TEXT NOT NULL, " +
            "value TEXT, time INTEGER NOT NULL, raw TEXT NOT NULL)"
    )

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** Skips re-posts: the same text from the same bank within two minutes. */
    @Synchronized
    fun add(bank: String, description: String, value: String?, time: Long, raw: String) {
        val duplicate = readableDatabase.rawQuery(
            "SELECT 1 FROM spend WHERE bank=? AND raw=? AND ABS(time-?)<120000",
            arrayOf(bank, raw, time.toString())
        ).use { it.moveToFirst() }
        if (duplicate) return
        writableDatabase.insert("spend", null, ContentValues().apply {
            put("bank", bank)
            put("description", description)
            put("value", value)
            put("time", time)
            put("raw", raw)
        })
        changes.value++
    }

    fun rows(): List<Row> = readableDatabase.rawQuery(
        "SELECT id,bank,description,value,time,raw FROM spend ORDER BY time DESC", null
    ).use { c ->
        buildList {
            while (c.moveToNext()) add(
                Row(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getLong(4), c.getString(5))
            )
        }
    }

    companion object {
        @Volatile private var instance: Store? = null
        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: Store(context.applicationContext).also { instance = it }
        }
    }
}
