package com.warmclay.planner.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * 只读访问手机系统日历（CalendarContract）。
 * 不写入、不联网；未授权时返回空结果。
 */
object SystemCalendar {

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    /** 读取 [from, toExclusive) 区间内的事件，按本地日期分组。 */
    fun load(context: Context, from: LocalDate, toExclusive: LocalDate): Map<LocalDate, List<SysEvent>> {
        if (!hasPermission(context)) return emptyMap()
        val zone = ZoneId.systemDefault()
        val dayMs = 86_400_000L
        val beginMs = from.atStartOfDay(zone).toInstant().toEpochMilli() - dayMs
        val endMs = toExclusive.atStartOfDay(zone).toInstant().toEpochMilli() + dayMs

        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, beginMs)
            ContentUris.appendId(it, endMs)
        }.build()

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
        )

        val result = HashMap<LocalDate, MutableList<SysEvent>>()
        try {
            context.contentResolver.query(
                uri, projection,
                "${CalendarContract.Instances.VISIBLE} = 1", null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { c ->
                while (c.moveToNext()) {
                    val ev = SysEvent(
                        id = c.getLong(0),
                        title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "（无标题）",
                        begin = c.getLong(2),
                        end = c.getLong(3),
                        allDay = c.getInt(4) == 1,
                        color = c.getInt(5),
                        calendarName = c.getString(6) ?: "",
                    )
                    // 全天事件以 UTC 零点存储；定时事件按本地时区换算
                    val first: LocalDate
                    val last: LocalDate
                    if (ev.allDay) {
                        first = Instant.ofEpochMilli(ev.begin).atZone(ZoneOffset.UTC).toLocalDate()
                        val endEx = Instant.ofEpochMilli(ev.end).atZone(ZoneOffset.UTC).toLocalDate()
                        last = if (endEx.isAfter(first)) endEx.minusDays(1) else first
                    } else {
                        first = Instant.ofEpochMilli(ev.begin).atZone(zone).toLocalDate()
                        val e = Instant.ofEpochMilli(maxOf(ev.begin, ev.end - 1)).atZone(zone).toLocalDate()
                        last = if (e.isBefore(first)) first else e
                    }
                    var d = if (first.isBefore(from)) from else first
                    while (!d.isAfter(last) && d.isBefore(toExclusive)) {
                        result.getOrPut(d) { mutableListOf() }.add(ev)
                        d = d.plusDays(1)
                    }
                }
            }
        } catch (_: SecurityException) {
            return emptyMap()
        } catch (_: Exception) {
            return emptyMap()
        }
        return result
    }
}
