package com.warmclay.planner

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.warmclay.planner.data.PlannerRepository
import com.warmclay.planner.data.Repeat
import com.warmclay.planner.data.Schedule
import com.warmclay.planner.data.ScheduleDraft
import com.warmclay.planner.data.Status
import com.warmclay.planner.data.StatusBook
import com.warmclay.planner.data.SysEvent
import com.warmclay.planner.data.SystemCalendar
import com.warmclay.planner.data.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

class PlannerViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = PlannerRepository(app)
    private val prefs = app.getSharedPreferences("warmclay_prefs", Context.MODE_PRIVATE)

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _users = MutableStateFlow<List<User>>(emptyList())
    val users: StateFlow<List<User>> = _users.asStateFlow()

    private val _currentUserId = MutableStateFlow<Long?>(null)
    val currentUserId: StateFlow<Long?> = _currentUserId.asStateFlow()

    private val _schedules = MutableStateFlow<List<Schedule>>(emptyList())
    val schedules: StateFlow<List<Schedule>> = _schedules.asStateFlow()

    private val _statuses = MutableStateFlow<StatusBook>(emptyMap())
    val statuses: StateFlow<StatusBook> = _statuses.asStateFlow()

    /** 「今天」直接取自手机本机时钟。 */
    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _visibleMonth = MutableStateFlow(YearMonth.now())
    val visibleMonth: StateFlow<YearMonth> = _visibleMonth.asStateFlow()

    private val _sysEvents = MutableStateFlow<Map<LocalDate, List<SysEvent>>>(emptyMap())
    val sysEvents: StateFlow<Map<LocalDate, List<SysEvent>>> = _sysEvents.asStateFlow()

    private val _sysEnabled = MutableStateFlow(prefs.getBoolean(KEY_SYS, true))
    val sysCalendarEnabled: StateFlow<Boolean> = _sysEnabled.asStateFlow()

    /** 用户拒绝过授权（用于在设置里提示去系统设置开启）。 */
    private val _sysDenied = MutableStateFlow(false)
    val sysCalendarDenied: StateFlow<Boolean> = _sysDenied.asStateFlow()

    private var sysJob: Job? = null

    init {
        viewModelScope.launch {
            reloadUsers()
            _loaded.value = true
            loadSysEvents()
        }
    }

    private suspend fun <T> io(block: () -> T): T = withContext(Dispatchers.IO) { block() }

    // ---------------- 用户 ----------------

    private suspend fun reloadUsers() {
        val list = io { repo.users() }
        _users.value = list
        val saved = prefs.getLong(KEY_USER, -1L)
        _currentUserId.value = list.firstOrNull { it.id == saved }?.id
        reloadSchedules()
    }

    private suspend fun reloadSchedules() {
        val uid = _currentUserId.value
        if (uid == null) {
            _schedules.value = emptyList()
            _statuses.value = emptyMap()
            return
        }
        val (list, book) = io { repo.schedules(uid) to repo.statuses(uid) }
        _schedules.value = list
        _statuses.value = book
    }

    private fun persistCurrent(id: Long?) {
        prefs.edit().apply { if (id == null) remove(KEY_USER) else putLong(KEY_USER, id) }.apply()
        _currentUserId.value = id
    }

    fun addUser(name: String, avatar: String, colorIndex: Int) {
        viewModelScope.launch {
            val id = io { repo.addUser(name.trim(), avatar, colorIndex) }
            persistCurrent(id)
            backToToday()
            reloadUsers()
        }
    }

    fun switchUser(id: Long) {
        viewModelScope.launch {
            persistCurrent(id)
            backToToday()
            reloadUsers()
        }
    }

    fun deleteUser(id: Long) {
        viewModelScope.launch {
            io { repo.deleteUser(id) }
            if (_currentUserId.value == id) {
                persistCurrent(io { repo.users() }.firstOrNull()?.id)
            }
            reloadUsers()
        }
    }

    // ---------------- 日期 ----------------

    fun selectDate(d: LocalDate) {
        _selectedDate.value = d
        val ym = YearMonth.from(d)
        if (ym != _visibleMonth.value) {
            _visibleMonth.value = ym
            loadSysEvents()
        }
    }

    fun shiftMonth(delta: Long) {
        _visibleMonth.value = _visibleMonth.value.plusMonths(delta)
        loadSysEvents()
    }

    fun backToToday() = selectDate(_today.value)

    /** 回到前台时调用：跨过零点则刷新「今天」，并重读系统日历。 */
    fun refreshClock() {
        val now = LocalDate.now()
        if (now != _today.value) {
            val wasOnToday = _selectedDate.value == _today.value
            _today.value = now
            if (wasOnToday) selectDate(now)
        }
        loadSysEvents()
    }

    // ---------------- 日程 ----------------

    fun saveSchedule(d: ScheduleDraft) {
        val uid = _currentUserId.value ?: return
        viewModelScope.launch {
            val existing = d.id?.let { id -> _schedules.value.firstOrNull { it.id == id } }
            io {
                val s = Schedule(
                    id = d.id ?: 0L,
                    userId = uid,
                    title = d.title.trim(),
                    note = d.note.trim(),
                    startDay = d.date.toEpochDay(),
                    minuteOfDay = d.minuteOfDay,
                    priority = d.priority,
                    repeat = d.repeat,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                )
                val id = repo.saveSchedule(s)
                val saved = s.copy(id = id)
                if (saved.repeat == Repeat.ONCE) repo.clearStatuses(id)
                if (saved.occursOn(d.statusDay)) repo.setStatus(id, d.statusDay.toEpochDay(), d.status)
                Unit
            }
            if (d.repeat == Repeat.ONCE) selectDate(d.date)
            reloadSchedules()
        }
    }

    fun deleteSchedule(id: Long) {
        _schedules.value = _schedules.value.filterNot { it.id == id }
        viewModelScope.launch {
            io { repo.deleteSchedule(id) }
            reloadSchedules()
        }
    }

    fun setStatus(scheduleId: Long, day: LocalDate, status: Status) {
        val key = day.toEpochDay()
        val book = _statuses.value.toMutableMap()
        val inner = (book[scheduleId] ?: emptyMap()).toMutableMap()
        if (status == Status.PENDING) inner.remove(key) else inner[key] = status
        book[scheduleId] = inner
        _statuses.value = book
        viewModelScope.launch { io { repo.setStatus(scheduleId, key, status) } }
    }

    // ---------------- 系统日历（只读） ----------------

    fun hasCalendarPermission(): Boolean = SystemCalendar.hasPermission(getApplication<Application>())

    /** 首次进入首页时是否应弹出授权请求（只自动问一次）。 */
    fun consumeFirstCalendarAsk(): Boolean {
        if (!_sysEnabled.value || hasCalendarPermission() || prefs.getBoolean(KEY_ASKED, false)) return false
        prefs.edit().putBoolean(KEY_ASKED, true).apply()
        return true
    }

    fun onCalendarPermissionResult(granted: Boolean) {
        _sysDenied.value = !granted
        setSysCalendarEnabled(granted)
    }

    fun setSysCalendarEnabled(on: Boolean) {
        _sysEnabled.value = on
        prefs.edit().putBoolean(KEY_SYS, on).apply()
        loadSysEvents()
    }

    fun loadSysEvents() {
        sysJob?.cancel()
        if (!_sysEnabled.value || !hasCalendarPermission()) {
            _sysEvents.value = emptyMap()
            return
        }
        val ym = _visibleMonth.value
        val from = ym.atDay(1).minusDays(7)
        val to = ym.atEndOfMonth().plusDays(8)
        val app: Application = getApplication()
        sysJob = viewModelScope.launch {
            _sysEvents.value = io { SystemCalendar.load(app, from, to) }
        }
    }

    private companion object {
        const val KEY_USER = "current_user"
        const val KEY_SYS = "sys_calendar_enabled"
        const val KEY_ASKED = "sys_calendar_asked"
    }
}
