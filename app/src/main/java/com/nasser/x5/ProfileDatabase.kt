package com.nasser.x5

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ProfileDatabase(context: Context) : SQLiteOpenHelper(context, "nasser_x5.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE dns_profiles (id TEXT PRIMARY KEY, title TEXT NOT NULL, endpoint TEXT NOT NULL, description TEXT NOT NULL, saved_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun save(provider: DnsProvider) {
        val values = ContentValues().apply {
            put("id", provider.id); put("title", provider.title); put("endpoint", provider.endpoint)
            put("description", provider.description); put("saved_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("dns_profiles", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }
    fun all(): List<DnsProvider> {
        val result = mutableListOf<DnsProvider>()
        readableDatabase.rawQuery("SELECT id,title,endpoint,description FROM dns_profiles ORDER BY title", null).use { c ->
            while (c.moveToNext()) result += DnsProvider(c.getString(0), c.getString(1), c.getString(2), c.getString(3))
        }
        return result
    }
}
