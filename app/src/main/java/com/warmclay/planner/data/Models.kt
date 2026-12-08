package com.warmclay.planner.data

import java.time.LocalDate

/** 执行状态：默认「待开始」。 */
enum class Status(val label: String) {
    PENDING("待开始"),
    DOING("进行中"),
    DONE("已完成"),
}

/** 优先级（对应原需求：紧急 / 不紧急 / 非当日必须）。 */
enum class Priority(val label: String, val hint: String) {
    URGENT("紧急", "今天必须完成"),
    NORMAL("常规", "今天完成为宜"),
    FLEXIBLE("可延后", "非当日必须"),
}

/** 重复方式。工作日 = 周一至周五。 */
enum class Repeat(val label: String, val hint: String) {
    ONCE("单次", "只在选定日期"),
    WEEKDAYS("工作日", "每周一至周五"),
    DAILY("每天", "每周七天"),
}

data class User(
    val id: Long,
    val name: String,
    val avatar: String,
    val colorIndex: Int,
)

data class Schedule(
    val id: Long,
    val userId: Long,
    val title: String,
    val note: String,
    /** 单次：发生日期；重复：开始日期。存储为 epochDay。 */
    val startDay: Long,
    /** 一天中的分钟数，null 表示不定时。 */
    val minuteOfDay: Int?,
    val priority: Priority,
    val repeat: Repeat,
    val createdAt: Long,
) {
    fun occursOn(day: LocalDate): Boolean {
        val e = day.toEpochDay()
        return when (repeat) {
            Repeat.ONCE -> e == startDay
            Repeat.WEEKDAYS -> e >= startDay && day.dayOfWeek.value <= 5
            Repeat.DAILY -> e >= startDay
        }
    }
}

/** 某个日程在某一天的一次具体发生（重复日程每天的状态各自独立）。 */
data class Occurrence(
    val schedule: Schedule,
    val day: LocalDate,
    val status: Status,
)

/** 系统日历中的事件（只读）。 */
data class SysEvent(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val color: Int,
    val calendarName: String,
)

/** scheduleId -> (epochDay -> Status)，未记录的视为「待开始」。 */
typealias StatusBook = Map<Long, Map<Long, Status>>

fun occurrencesOn(day: LocalDate, schedules: List<Schedule>, book: StatusBook): List<Occurrence> =
    schedules.filter { it.occursOn(day) }.map {
        Occurrence(it, day, book[it.id]?.get(day.toEpochDay()) ?: Status.PENDING)
    }

/** 排序：未完成在前 → 优先级 → 时间 → 创建先后。 */
val occurrenceOrder: Comparator<Occurrence> = compareBy<Occurrence>(
    { it.status == Status.DONE },
    { it.schedule.priority.ordinal },
    { it.schedule.minuteOfDay ?: Int.MAX_VALUE },
    { it.schedule.createdAt },
)

/** 编辑表单提交的数据。 */
data class ScheduleDraft(
    val id: Long?,
    val title: String,
    val note: String,
    val date: LocalDate,
    val minuteOfDay: Int?,
    val priority: Priority,
    val repeat: Repeat,
    val status: Status,
    /** 状态作用的那一天（单次 = date；重复 = 当前查看的日期）。 */
    val statusDay: LocalDate,
)
