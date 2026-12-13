package com.griffith.fastflow.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class FastingSession(
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val duration: Long,
    val goalDuration: Long,
    val goalAchieved: Boolean
)

class FastFlowDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = """
            CREATE TABLE $TABLE_SESSIONS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_START_TIME INTEGER NOT NULL,
                $COLUMN_END_TIME INTEGER NOT NULL,
                $COLUMN_DURATION INTEGER NOT NULL,
                $COLUMN_GOAL_DURATION INTEGER NOT NULL,
                $COLUMN_GOAL_ACHIEVED INTEGER NOT NULL
            )
        """.trimIndent()
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SESSIONS")
        onCreate(db)
    }

    fun insertSession(session: FastingSession): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_START_TIME, session.startTime)
            put(COLUMN_END_TIME, session.endTime)
            put(COLUMN_DURATION, session.duration)
            put(COLUMN_GOAL_DURATION, session.goalDuration)
            put(COLUMN_GOAL_ACHIEVED, if (session.goalAchieved) 1 else 0)
        }
        val id = db.insert(TABLE_SESSIONS, null, values)
        db.close()
        return id
    }

    fun getAllSessions(): List<FastingSession> {
        val sessions = mutableListOf<FastingSession>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_SESSIONS,
            null,
            null,
            null,
            null,
            null,
            "$COLUMN_START_TIME DESC"
        )

        cursor.use {
            while (it.moveToNext()) {
                val session = FastingSession(
                    id = it.getLong(it.getColumnIndexOrThrow(COLUMN_ID)),
                    startTime = it.getLong(it.getColumnIndexOrThrow(COLUMN_START_TIME)),
                    endTime = it.getLong(it.getColumnIndexOrThrow(COLUMN_END_TIME)),
                    duration = it.getLong(it.getColumnIndexOrThrow(COLUMN_DURATION)),
                    goalDuration = it.getLong(it.getColumnIndexOrThrow(COLUMN_GOAL_DURATION)),
                    goalAchieved = it.getInt(it.getColumnIndexOrThrow(COLUMN_GOAL_ACHIEVED)) == 1
                )
                sessions.add(session)
            }
        }
        db.close()
        return sessions
    }

    companion object {
        private const val DATABASE_NAME = "fastflow.db"
        private const val DATABASE_VERSION = 1
        const val TABLE_SESSIONS = "fasting_sessions"
        const val COLUMN_ID = "id"
        const val COLUMN_START_TIME = "start_time"
        const val COLUMN_END_TIME = "end_time"
        const val COLUMN_DURATION = "duration"
        const val COLUMN_GOAL_DURATION = "goal_duration"
        const val COLUMN_GOAL_ACHIEVED = "goal_achieved"
    }
}