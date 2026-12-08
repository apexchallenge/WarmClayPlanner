package com.warmclay.planner.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

private class PlannerDbHelper(context: Context) :
    SQLiteOpenHelper(context, "warmclay_planner.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE users(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, avatar TEXT NOT NULL, color INTEGER NOT NULL, " +
                "created_at INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE schedules(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, user_id INTEGER NOT NULL, " +
                "title TEXT NOT NULL, note TEXT NOT NULL DEFAULT '', " +
                "start_day INTEGER NOT NULL, minute INTEGER, " +
                "priority TEXT NOT NULL, repeat_mode TEXT NOT NULL, created_at INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX idx_schedules_user ON schedules(user_id)")
        db.execSQL(
            "CREATE TABLE statuses(" +
                "schedule_id INTEGER NOT NULL, day INTEGER NOT NULL, status TEXT NOT NULL, " +
                "PRIMARY KEY(schedule_id, day))"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
}

/** 纯本地 SQLite 存储。所有方法都是阻塞调用，请在 IO 线程使用。 */
class PlannerRepository(context: Context) {
    private val helper = PlannerDbHelper(context.applicationContext)

    // ---------- 用户 ----------

    fun users(): List<User> =
        helper.readableDatabase.rawQuery(
            "SELECT id, name, avatar, color FROM users ORDER BY created_at", null
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(User(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3)))
            }
        }

    fun addUser(name: String, avatar: String, colorIndex: Int): Long =
        helper.writableDatabase.insertOrThrow("users", null, ContentValues().apply {
            put("name", name)
            put("avatar", avatar)
            put("color", colorIndex)
            put("created_at", System.currentTimeMillis())
        })

    fun deleteUser(id: Long) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                "DELETE FROM statuses WHERE schedule_id IN (SELECT id FROM schedules WHERE user_id = ?)",
                arrayOf<Any>(id)
            )
            db.delete("schedules", "user_id = ?", arrayOf(id.toString()))
            db.delete("users", "id = ?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // ---------- 日程 ----------

    fun schedules(userId: Long): List<Schedule> =
        helper.readableDatabase.rawQuery(
            "SELECT id, user_id, title, note, start_day, minute, priority, repeat_mode, created_at " +
                "FROM schedules WHERE user_id = ?",
            arrayOf(userId.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        Schedule(
                            id = c.getLong(0),
                            userId = c.getLong(1),
                            title = c.getString(2),
                            note = c.getString(3) ?: "",
                            startDay = c.getLong(4),
                            minuteOfDay = if (c.isNull(5)) null else c.getInt(5),
                            priority = enumOr(c.getString(6), Priority.NORMAL),
                            repeat = enumOr(c.getString(7), Repeat.ONCE),
                            createdAt = c.getLong(8),
                        )
                    )
                }
            }
        }

    /** 新建（id == 0）或更新，返回 id。 */
    fun saveSchedule(s: Schedule): Long {
        val cv = ContentValues().apply {
            put("user_id", s.userId)
            put("title", s.title)
            put("note", s.note)
            put("start_day", s.startDay)
            if (s.minuteOfDay == null) putNull("minute") else put("minute", s.minuteOfDay)
            put("priority", s.priority.name)
            put("repeat_mode", s.repeat.name)
            put("created_at", s.createdAt)
        }
        val db = helper.writableDatabase
        return if (s.id == 0L) {
            db.insertOrThrow("schedules", null, cv)
        } else {
            db.update("schedules", cv, "id = ?", arrayOf(s.id.toString()))
            s.id
        }
    }

    fun deleteSchedule(id: Long) {
        val db = helper.writableDatabase
        db.delete("statuses", "schedule_id = ?", arrayOf(id.toString()))
        db.delete("schedules", "id = ?", arrayOf(id.toString()))
    }

    // ---------- 状态 ----------

    fun statuses(userId: Long): StatusBook {
        val out = HashMap<Long, HashMap<Long, Status>>()
        helper.readableDatabase.rawQuery(
            "SELECT st.schedule_id, st.day, st.status FROM statuses st " +
                "JOIN schedules s ON s.id = st.schedule_id WHERE s.user_id = ?",
            arrayOf(userId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                out.getOrPut(c.getLong(0)) { HashMap() }[c.getLong(1)] = enumOr(c.getString(2), Status.PENDING)
            }
        }
        return out
    }

    fun setStatus(scheduleId: Long, day: Long, status: Status) {
        val db = helper.writableDatabase
        if (status == Status.PENDING) {
            db.delete("statuses", "schedule_id = ? AND day = ?", arrayOf(scheduleId.toString(), day.toString()))
        } else {
            db.insertWithOnConflict("statuses", null, ContentValues().apply {
                put("schedule_id", scheduleId)
                put("day", day)
                put("status", status.name)
            }, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun clearStatuses(scheduleId: Long) {
        helper.writableDatabase.delete("statuses", "schedule_id = ?", arrayOf(scheduleId.toString()))
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}
