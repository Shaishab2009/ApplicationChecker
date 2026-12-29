package com.appchecker.bangla

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AppDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "app_checker_v2.db"
        private const val DB_VERSION = 2
        private const val TABLE = "apps"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                package_name TEXT PRIMARY KEY,
                app_name TEXT NOT NULL,
                risk_level TEXT NOT NULL,
                trust_score INTEGER NOT NULL,
                source TEXT NOT NULL,
                extra_count INTEGER NOT NULL,
                verdict TEXT NOT NULL DEFAULT 'UNKNOWN',
                last_scanned INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE RENAME TO apps_old")
            onCreate(db)
            db.execSQL(
                """
                INSERT INTO $TABLE (package_name, app_name, risk_level, trust_score, source, extra_count, verdict, last_scanned)
                SELECT package_name, app_name, risk_level, MAX(0, 100 - risk_score), source, extra_count, verdict, last_scanned
                FROM apps_old
                """.trimIndent()
            )
            db.execSQL("DROP TABLE IF EXISTS apps_old")
        } else {
            db.execSQL("DROP TABLE IF EXISTS $TABLE")
            onCreate(db)
        }
    }

    fun upsertScan(result: AppScanResult) {
        val db = writableDatabase
        val existing = getVerdict(result.packageName)
        val cv = ContentValues().apply {
            put("package_name", result.packageName)
            put("app_name", result.appName)
            put("risk_level", result.riskLevel.name)
            put("trust_score", result.trustScore)
            put("source", result.installSourceType.name)
            put("extra_count", result.extraCount)
            put("verdict", existing.code)
            put("last_scanned", System.currentTimeMillis())
        }
        db.insertWithOnConflict(TABLE, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun setVerdict(packageName: String, verdict: UserVerdict) {
        val cv = ContentValues().apply {
            put("verdict", verdict.code)
        }
        writableDatabase.update(TABLE, cv, "package_name = ?", arrayOf(packageName))
    }

    fun getVerdict(packageName: String): UserVerdict {
        val cursor = readableDatabase.rawQuery(
            "SELECT verdict FROM $TABLE WHERE package_name = ?",
            arrayOf(packageName)
        )
        return cursor.use {
            if (it.moveToFirst()) UserVerdict.fromCode(it.getString(0)) else UserVerdict.UNKNOWN
        }
    }

    fun getAllRecords(): List<DbAppRecord> {
        val list = mutableListOf<DbAppRecord>()
        val cursor = readableDatabase.rawQuery(
            "SELECT package_name, app_name, risk_level, trust_score, source, extra_count, verdict, last_scanned FROM $TABLE ORDER BY trust_score ASC",
            null
        )
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    DbAppRecord(
                        packageName = it.getString(0),
                        appName = it.getString(1),
                        riskLevel = it.getString(2),
                        trustScore = it.getInt(3),
                        source = it.getString(4),
                        extraCount = it.getInt(5),
                        verdict = UserVerdict.fromCode(it.getString(6)),
                        lastScanned = it.getLong(7)
                    )
                )
            }
        }
        return list
    }

    fun clearAll() {
        writableDatabase.delete(TABLE, null, null)
    }
}
