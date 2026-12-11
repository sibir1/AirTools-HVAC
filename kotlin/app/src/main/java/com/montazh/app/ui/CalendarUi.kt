package com.montazh.app.ui

import androidx.compose.material3.TextButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.montazh.app.AppRow
import com.montazh.app.Divider1
import com.montazh.app.EmptyBox
import com.montazh.app.Field
import com.montazh.app.GhostButton
import com.montazh.app.GroupCard
import com.montazh.app.IconChip
import com.montazh.app.L
import com.montazh.app.LocalAppColors
import com.montazh.app.Pill
import com.montazh.app.PrimaryButton
import com.montazh.app.SectionLabel
import com.montazh.app.Tone
import com.montazh.app.ToneDropdown
import com.montazh.app.data.Appointment
import com.montazh.app.data.Client
import com.montazh.app.data.Logic
import com.montazh.app.data.Project
import com.montazh.app.data.Repo
import com.montazh.app.data.name
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/* ------------------------------------------------------------- помощники */

fun meetingStatusTone(a: Appointment, c: com.montazh.app.AppColors): Tone = when {
    a.status == 2 -> c.idle
    a.status == 1 -> c.done
    a.date < today() -> c.blocked
    a.date == today() -> c.active
    else -> c.accentTone
}

fun meetingStatusName(a: Appointment): String = when (a.status) {
    1 -> L.t("held")
    2 -> L.t("cancelled")
    else -> L.t("planned")
}

private fun meetingIcon(a: Appointment): ImageVector = when (a.status) {
    1 -> Icons.Default.Check
    2 -> Icons.Default.Close
    else -> Icons.Default.DateRange
}

fun timeRange(a: Appointment): String =
    listOf(a.start, a.end).filter { it.isNotBlank() }.joinToString("–")

/** Строка встречи: время, клиент, адрес, цель. */
@Composable
fun MeetingRow(a: Appointment, client: Client?, project: Project?, showDate: Boolean) {
    // Та же строка, что на главной: время, клиент, адрес, цель и кнопка справа.
    VisitLine(a, client, project, showDate, report = a.status == 0 && a.date <= today())
}

/* -------------------------------------------------------------- календарь */

private enum class CalMode { Month, Week, Day }

private fun calOf(iso: String): Calendar = Calendar.getInstance().apply {
    time = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: java.util.Date()
}

private fun isoOf(c: Calendar): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)

private fun shiftDays(iso: String, n: Int): String = isoOf(calOf(iso).apply { add(Calendar.DAY_OF_MONTH, n) })

/** Воскресенье той недели, в которой лежит день. */
private fun weekStart(iso: String): String {
    val c = calOf(iso)
    c.add(Calendar.DAY_OF_MONTH, -(c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY))
    return isoOf(c)
}

private fun fmt(iso: String, pattern: String): String =
    SimpleDateFormat(pattern, Locale(L.lang)).format(calOf(iso).time)

/** Цвет выезда по его цели: одна цель — один цвет, как в AirJob. */
private val EventColors = listOf(
    androidx.compose.ui.graphics.Color(0xFF2343E0),
    androidx.compose.ui.graphics.Color(0xFFC2185B),
    androidx.compose.ui.graphics.Color(0xFFD84315),
    androidx.compose.ui.graphics.Color(0xFF00796B),
    androidx.compose.ui.graphics.Color(0xFF6A3FC1),
    androidx.compose.ui.graphics.Color(0xFF0277BD),
)

private fun eventColor(a: Appointment): androidx.compose.ui.graphics.Color =
    if (a.status == 2) androidx.compose.ui.graphics.Color(0xFF9AA2AD)
    else EventColors[Math.floorMod(a.purpose.trim().lowercase().hashCode(), EventColors.size)]

private val DoneGreen = androidx.compose.ui.graphics.Color(0xFF22A45D)

private fun startMin(a: Appointment): Int = Logic.minutes(a.start) ?: 7 * 60
private fun endMin(a: Appointment): Int {
    val s = startMin(a)
    val e = Logic.minutes(a.end) ?: (s + 60)
    return if (e <= s) s + 60 else e
}

/** Раскладка пересекающихся выездов по колонкам: индекс колонки и число колонок в группе. */
private fun layoutDay(list: List<Appointment>): Map<String, Pair<Int, Int>> {
    val sorted = list.sortedBy { startMin(it) }
    val out = mutableMapOf<String, Pair<Int, Int>>()
    var group = mutableListOf<Appointment>()
    var groupEnd = -1
    val ends = mutableListOf<Int>()
    val colOf = mutableMapOf<String, Int>()
    fun flush() {
        val n = (group.maxOfOrNull { colOf[it.id] ?: 0 } ?: 0) + 1
        group.forEach { out[it.id] = (colOf[it.id] ?: 0) to n }
        group = mutableListOf(); ends.clear()
    }
    for (a in sorted) {
        val s = startMin(a)
        if (group.isNotEmpty() && s >= groupEnd) flush()
        var col = ends.indexOfFirst { it <= s }
        if (col < 0) { col = ends.size; ends.add(endMin(a)) } else ends[col] = endMin(a)
        colOf[a.id] = col
        group.add(a)
        groupEnd = maxOf(groupEnd, endMin(a))
    }
    if (group.isNotEmpty()) flush()
    return out
}

@Composable
fun CalendarScreen(onMenu: () -> Unit, pick: Screen.CalendarPick? = null) {
    val c = LocalAppColors.current
    val appts by watch(Unit, emptyList()) { Repo.dao.appointments() }
    val clients by watch(Unit, emptyList()) { Repo.dao.clients() }
    val projects by watch(Unit, emptyList()) { Repo.dao.projects() }
    // Выбор времени (запланировать, перенести) открывается на неделе.
    var mode by remember { mutableStateOf(if (pick != null) CalMode.Week else CalMode.Day) }
    var selected by remember { mutableStateOf(today()) }
    val cById = clients.associateBy { it.id }
    val pById = projects.associateBy { it.id }
    val byDay = appts.groupBy { it.date }
    // Нажатие на свободное время: обычный календарь — назначение на этот час; выбор времени —
    // назначение уже с клиентом и проектом, а календарь выбора заменяется формой, чтобы «назад» вёл к проекту.
    val onSlot: (String, String) -> Unit = { iso, hhmm ->
        if (pick?.rescheduleId != null) {
            Nav.replace(Screen.MeetingEdit(id = pick.rescheduleId, date = iso, start = hhmm))
        } else if (pick != null) {
            Nav.replace(Screen.MeetingEdit(clientId = pick.clientId, projectId = pick.projectId, date = iso, start = hhmm))
        } else {
            Nav.go(Screen.MeetingEdit(date = iso, start = hhmm))
        }
    }
    fun nameOf(a: Appointment) = cById[a.clientId]?.name?.ifBlank { null }
        ?: a.projectId?.let { pById[it] }?.let { projectLabel(it) } ?: "—"

    val ws = weekStart(selected)
    val title = when (mode) {
        CalMode.Month, CalMode.Day -> fmt(selected, "LLLL yyyy").replaceFirstChar { it.uppercase() }
        CalMode.Week -> fmt(ws, "d MMM") + " – " + fmt(shiftDays(ws, 6), "d MMM")
    }
    val count = when (mode) {
        CalMode.Day -> byDay[selected].orEmpty().size
        CalMode.Week -> (0..6).sumOf { byDay[shiftDays(ws, it)].orEmpty().size }
        CalMode.Month -> appts.count { it.date.startsWith(selected.substring(0, 7)) }
    }
    fun step(n: Int) {
        selected = when (mode) {
            CalMode.Day -> shiftDays(selected, n)
            CalMode.Week -> shiftDays(selected, 7 * n)
            CalMode.Month -> isoOf(calOf(selected.substring(0, 7) + "-01").apply { add(Calendar.MONTH, n) })
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // Шапка календаря: месяц, режим, «Сегодня».
            Column(Modifier.fillMaxWidth().background(c.navy).padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = c.onNavy,
                        maxLines = 1, modifier = Modifier.weight(1f),
                    )
                    Text(
                        L.t("go_today"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.onNavy,
                        modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, c.navyMut, RoundedCornerShape(50))
                            .clickable { selected = today() }.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                        .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f)).padding(3.dp),
                ) {
                    listOf(CalMode.Month to "cal_month", CalMode.Week to "cal_week", CalMode.Day to "cal_day").forEach { (m, k) ->
                        val on = m == mode
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(6.dp))
                                .background(if (on) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable { mode = m }.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(L.t(k), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (on) c.navy else c.navyMut)
                        }
                    }
                }
            }

            if (pick != null) {
                val who = pick.clientId?.let { cById[it]?.name }?.ifBlank { null }
                Row(
                    Modifier.fillMaxWidth().background(c.accentTone.bg).padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        when {
                            pick.rescheduleId != null && who != null -> L.f("pick_new_time_for", who)
                            who != null -> L.f("pick_time_for", who)
                            else -> L.t("pick_time")
                        },
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.accent, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { Nav.back() }) { Text(L.t("cancel"), color = c.accent, fontWeight = FontWeight.Bold) }
                }
            }

            // Строка «‹ период ›» со счётчиком.
            Row(
                Modifier.fillMaxWidth().background(c.surface).padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { step(-1) }) {
                    Icon(Icons.Default.KeyboardArrowLeft, contentDescription = null, tint = c.accent,
                        modifier = Modifier.graphicsLayer { scaleX = if (L.rtl) -1f else 1f })
                }
                Text(
                    when (mode) {
                        CalMode.Day -> fmt(selected, "EEEE, d MMMM").replaceFirstChar { it.uppercase() }
                        CalMode.Week -> title
                        CalMode.Month -> title
                    },
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.ink, modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center, maxLines = 1,
                )
                Text(
                    L.f("n_visits", count), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.accent,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(c.accentTone.bg)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
                IconButton(onClick = { step(1) }) {
                    Icon(Icons.Default.KeyboardArrowRight, contentDescription = null, tint = c.accent,
                        modifier = Modifier.graphicsLayer { scaleX = if (L.rtl) -1f else 1f })
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))

            when (mode) {
                CalMode.Day -> {
                    WeekStrip(ws, selected, byDay) { selected = it }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                    TimeGrid(listOf(selected), byDay, ::nameOf, wide = true, onSlot = onSlot)
                }
                CalMode.Week -> {
                    WeekHeader(ws, selected) { selected = it; mode = CalMode.Day }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                    TimeGrid((0..6).map { shiftDays(ws, it) }, byDay, ::nameOf, wide = false, onSlot = onSlot)
                }
                CalMode.Month -> MonthBoard(selected, byDay, ::nameOf) { selected = it; mode = CalMode.Day }
            }
            Spacer(Modifier.height(96.dp))
        }
        if (pick == null) Fab(L.t("schedule_visit"), { Nav.go(Screen.MeetingEdit(date = selected)) }, Modifier.align(Alignment.BottomEnd))
    }
}

/** Названия дней недели с воскресенья. */
private fun weekdayNames(): List<String> {
    val n = DateFormatSymbols(Locale(L.lang)).shortWeekdays
    return (Calendar.SUNDAY..Calendar.SATURDAY).map { n.getOrNull(it) ?: "" }
}

@Composable
private fun WeekStrip(ws: String, selected: String, byDay: Map<String, List<Appointment>>, onPick: (String) -> Unit) {
    val c = LocalAppColors.current
    val names = weekdayNames()
    val t = today()
    Row(Modifier.fillMaxWidth().background(c.surface).padding(horizontal = 8.dp, vertical = 10.dp)) {
        (0..6).forEach { i ->
            val iso = shiftDays(ws, i)
            val on = iso == selected
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onPick(iso) }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(names[i], fontSize = 12.sp, color = c.mut, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.size(40.dp).clip(CircleShape)
                        .background(if (on) c.accent else androidx.compose.ui.graphics.Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        iso.takeLast(2).trimStart('0'), fontSize = 18.sp,
                        fontWeight = if (on || iso == t) FontWeight.ExtraBold else FontWeight.Medium,
                        color = when { on -> c.onAccent; iso == t -> c.accent; else -> c.ink },
                    )
                }
                Spacer(Modifier.height(4.dp))
                val n = byDay[iso].orEmpty().count { it.status != 2 }.coerceAtMost(4)
                Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(n) { Box(Modifier.size(6.dp).clip(CircleShape).background(c.accent)) }
                }
            }
        }
    }
}

@Composable
private fun WeekHeader(ws: String, selected: String, onPick: (String) -> Unit) {
    val c = LocalAppColors.current
    val names = weekdayNames()
    val t = today()
    Row(Modifier.fillMaxWidth().background(c.surface).padding(vertical = 8.dp)) {
        Spacer(Modifier.width(AxisW))
        (0..6).forEach { i ->
            val iso = shiftDays(ws, i)
            Column(
                Modifier.weight(1f).clickable { onPick(iso) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(names[i], fontSize = 11.sp, color = c.mut, maxLines = 1)
                Box(
                    Modifier.padding(top = 2.dp).size(30.dp).clip(CircleShape)
                        .background(if (iso == t) c.accent else androidx.compose.ui.graphics.Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        iso.takeLast(2).trimStart('0'), fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        color = if (iso == t) c.onAccent else c.ink,
                    )
                }
            }
        }
    }
}

private val AxisW = 52.dp
private val HourH = 64.dp

/** Сетка времени на один день (крупно) или на неделю (семь узких колонок). */
@Composable
private fun TimeGrid(
    days: List<String>, byDay: Map<String, List<Appointment>>, nameOf: (Appointment) -> String, wide: Boolean,
    onSlot: (String, String) -> Unit,
) {
    val c = LocalAppColors.current
    val all = days.flatMap { byDay[it].orEmpty() }
    val from = minOf(7, (all.minOfOrNull { startMin(it) } ?: 420) / 60)
    val to = maxOf(21, ((all.maxOfOrNull { endMin(it) } ?: 0) + 59) / 60).coerceAtMost(24)
    val hours = to - from
    val t = today()
    val nowM = Logic.minutes(nowTime()) ?: 0

    Row(Modifier.fillMaxWidth().background(c.surface).height(HourH * hours)) {
        // Ось часов.
        Box(Modifier.width(AxisW).fillMaxHeight()) {
            for (h in from until to) {
                Text(
                    h.toString().padStart(2, '0') + ":00", fontSize = 12.sp, color = c.mut,
                    modifier = Modifier.offset(y = HourH * (h - from) - 1.dp).padding(horizontal = 6.dp),
                )
            }
        }
        days.forEach { iso ->
            val density = androidx.compose.ui.platform.LocalDensity.current
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxHeight()
                    .background(if (!wide && iso == t) c.accentTone.bg.copy(alpha = 0.5f) else androidx.compose.ui.graphics.Color.Transparent)
                    // Нажатие на свободное время — назначить выезд на этот день и час (с шагом 30 минут).
                    .pointerInput(iso, from) {
                        detectTapGestures { pos ->
                            val hourPx = with(density) { HourH.toPx() }
                            val m = (from * 60 + (pos.y / hourPx * 60).toInt()).coerceIn(0, 23 * 60 + 30) / 30 * 30
                            val hhmm = "%02d:%02d".format(m / 60, m % 60)
                            onSlot(iso, hhmm)
                        }
                    },
            ) {
                // Линии часов и получасов.
                for (h in 0 until hours) {
                    Box(Modifier.offset(y = HourH * h).fillMaxWidth().height(1.dp).background(c.line))
                    Box(Modifier.offset(y = HourH * h + HourH / 2).fillMaxWidth().height(1.dp).background(c.line.copy(alpha = 0.45f)))
                }
                if (!wide) Box(Modifier.fillMaxHeight().width(1.dp).background(c.line))
                val list = byDay[iso].orEmpty()
                val lay = layoutDay(list)
                val w = maxWidth
                list.forEach { a ->
                    val (col, n) = lay[a.id] ?: (0 to 1)
                    val top = HourH * ((startMin(a) - from * 60) / 60f)
                    val h = HourH * ((endMin(a) - startMin(a)) / 60f)
                    val colW = (w - 4.dp) / n
                    EventBlock(
                        a, nameOf(a), wide,
                        Modifier.offset(x = 2.dp + colW * col, y = top + 1.dp).width(colW - 2.dp).height(h - 2.dp),
                    )
                }
                if (iso == t && nowM / 60 in from until to) {
                    val y = HourH * ((nowM - from * 60) / 60f)
                    Box(Modifier.offset(y = y - 1.dp).fillMaxWidth().height(2.dp).background(c.blocked.fg))
                    Box(Modifier.offset(x = (-4).dp, y = y - 5.dp).size(10.dp).clip(CircleShape).background(c.blocked.fg))
                }
            }
        }
    }
}

@Composable
private fun EventBlock(a: Appointment, name: String, wide: Boolean, modifier: Modifier) {
    val col = eventColor(a)
    val white = androidx.compose.ui.graphics.Color.White
    Box(
        modifier.clip(RoundedCornerShape(6.dp)).background(col).clickable { Nav.go(Screen.MeetingView(a.id)) },
    ) {
        Column(Modifier.padding(start = 6.dp, end = if (a.status == 1) 9.dp else 6.dp, top = 4.dp, bottom = 2.dp)) {
            Text(
                (if (wide) timeRange(a) else a.start).ifBlank { "—" }, fontSize = if (wide) 15.sp else 11.sp, fontWeight = FontWeight.Bold,
                color = white, maxLines = 1, lineHeight = if (wide) 18.sp else 13.sp,
            )
            Text(
                name, fontSize = if (wide) 16.sp else 11.sp, fontWeight = FontWeight.Bold, color = white,
                lineHeight = if (wide) 20.sp else 13.sp, maxLines = if (wide) 1 else 4,
                textDecoration = if (a.status == 2) TextDecoration.LineThrough else null,
            )
            if (wide && a.purpose.isNotBlank()) {
                Text(a.purpose, fontSize = 14.sp, color = white.copy(alpha = 0.85f), maxLines = 1)
            }
            if (a.status == 1) Icon(Icons.Default.Check, contentDescription = L.t("held"), tint = white, modifier = Modifier.size(if (wide) 18.dp else 14.dp))
        }
        if (a.status == 1) Box(Modifier.align(Alignment.CenterEnd).width(4.dp).fillMaxHeight().background(DoneGreen))
    }
}

/** Месяц: в каждом дне до трёх цветных меток со временем и именем. */
@Composable
private fun MonthBoard(selected: String, byDay: Map<String, List<Appointment>>, nameOf: (Appointment) -> String, onPick: (String) -> Unit) {
    val c = LocalAppColors.current
    val first = selected.substring(0, 7) + "-01"
    val start = weekStart(first)
    val month = selected.substring(0, 7)
    val t = today()
    val names = weekdayNames()
    Column(Modifier.fillMaxWidth().background(c.surface)) {
        Row(Modifier.fillMaxWidth().background(c.bg).padding(vertical = 8.dp)) {
            names.forEach { Text(it, fontSize = 12.sp, color = c.mut, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1) }
        }
        for (w in 0 until 6) {
            Row(Modifier.fillMaxWidth().height(116.dp)) {
                for (d in 0 until 7) {
                    val iso = shiftDays(start, w * 7 + d)
                    val inMonth = iso.startsWith(month)
                    val list = byDay[iso].orEmpty().sortedBy { it.start }
                    Column(
                        Modifier.weight(1f).fillMaxHeight()
                            .background(if (iso == selected) c.accentTone.bg else if (inMonth) c.surface else c.bg)
                            .border(0.5.dp, c.line)
                            .clickable { onPick(iso) }
                            .padding(3.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Box(
                            Modifier.size(26.dp).clip(CircleShape).background(if (iso == t) c.accent else androidx.compose.ui.graphics.Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                iso.takeLast(2).trimStart('0'), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                color = when { iso == t -> c.onAccent; inMonth -> c.ink; else -> c.mut },
                            )
                        }
                        list.take(3).forEach { a ->
                            Row(
                                Modifier.padding(top = 3.dp).fillMaxWidth().clip(RoundedCornerShape(4.dp))
                                    .background(eventColor(a).copy(alpha = if (inMonth) 1f else 0.45f))
                                    .padding(horizontal = 3.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (a.status == 1) Icon(Icons.Default.Check, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(10.dp))
                                Text(
                                    a.start.ifBlank { nameOf(a) }, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    color = androidx.compose.ui.graphics.Color.White, maxLines = 1,
                                )
                            }
                        }
                        if (list.size > 3) {
                            Text("+${list.size - 3}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = c.accent, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

/* ---------------------------------------------------- назначить / перенести */

@Composable
fun MeetingEditScreen(s: Screen.MeetingEdit) {
    val c = LocalAppColors.current
    val clients by watch(Unit, emptyList()) { Repo.dao.clients() }
    val appts by watch(Unit, emptyList()) { Repo.dao.appointments() }
    var base by remember { mutableStateOf<Appointment?>(null) }
    var clientId by remember { mutableStateOf(s.clientId) }
    var projectId by remember { mutableStateOf(s.projectId) }
    var date by remember { mutableStateOf(s.date ?: today()) }
    var start by remember { mutableStateOf(s.start ?: "09:00") }
    var end by remember { mutableStateOf(Logic.plusMinutes(s.start ?: "09:00", 60)) }
    var purpose by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var q by remember { mutableStateOf("") }
    var conflicts by remember { mutableStateOf<List<Appointment>>(emptyList()) }
    var endError by remember { mutableStateOf(false) }

    LaunchedEffect(s.id) {
        val id = s.id ?: return@LaunchedEffect
        Repo.dao.appointmentNow(id)?.let { a ->
            base = a; clientId = a.clientId; projectId = a.projectId; date = a.date
            start = a.start; end = a.end; purpose = a.purpose; note = a.note
            // Перенос из календаря: новый день и начало, длительность прежняя.
            if (s.date != null && s.start != null) {
                val dur = (Logic.minutes(a.end) ?: 0) - (Logic.minutes(a.start) ?: 0)
                date = s.date
                start = s.start
                end = Logic.plusMinutes(s.start, if (dur > 0) dur else 60)
            }
        }
    }
    val cl = clients.firstOrNull { it.id == clientId }
    val clientProjects by watch(clientId, emptyList()) { Repo.dao.projectsOf(clientId ?: "") }

    fun store() {
        val cid = clientId ?: return
        val a = (base ?: Appointment(clientId = cid, date = date)).copy(
            clientId = cid, projectId = projectId, date = date, start = start.trim(), end = end.trim(),
            purpose = purpose.trim(), note = note.trim(), status = if (base?.status == 2) 0 else (base?.status ?: 0),
        )
        io {
            Repo.dao.save(a)
            Platform.api.remind(
                "meet:" + a.id, L.t("reminder_title"),
                listOf(a.start, cl?.name ?: "", a.purpose).filter { it.isNotBlank() }.joinToString(" · "),
                a.date, a.start,
            )
            Nav.back()
        }
    }

    fun trySave() {
        if (clientId == null) { Platform.api.toast(L.t("pick_client")); return }
        // Сначала интервал, потом пересечения.
        if (Logic.badRange(start, end)) { endError = true; return }
        val clash = appts.filter {
            it.id != base?.id && it.status == 0 && it.date == date && Logic.overlaps(start, end, it.start, it.end)
        }
        if (clash.isNotEmpty()) conflicts = clash else store()
    }

    Page(
        title = if (s.id == null) L.t("new_meeting") else L.t("edit_meeting"),
        backLabel = L.t("back"),
        overlay = {
            if (conflicts.isNotEmpty()) {
                val byId = clients.associateBy { it.id }
                ConfirmDialog(
                    title = L.t("overlap_title"),
                    body = conflicts.joinToString("\n") { a ->
                        listOf(timeRange(a), byId[a.clientId]?.name ?: "", a.purpose).filter { it.isNotBlank() }.joinToString("  ")
                    },
                    confirm = L.t("save_anyway"),
                    dismiss = L.t("other_time"),
                    onCancel = { conflicts = emptyList() },
                ) {
                    conflicts = emptyList()
                    store()
                }
            }
        },
    ) {
        // Клиент.
        SectionLabel(L.t("client"))
        if (cl != null) {
            GroupCard {
                AppRow(
                    title = cl.name.ifBlank { "—" },
                    sub = cl.phone,
                    leading = { IconChip(Icons.Default.Person, c.accentTone) },
                    trailing = {
                        if (s.id == null && s.clientId == null) {
                            Text(L.t("edit"), color = c.accent, fontSize = 14.sp)
                        }
                    },
                    onClick = if (s.id == null && s.clientId == null) ({ clientId = null; projectId = null }) else null,
                )
            }
        } else {
            SearchField(q, L.t("search_clients")) { q = it }
            Spacer(Modifier.height(8.dp))
            val shown = clients.filter { Logic.matches(q, it.first, it.last, it.phone) }.take(12)
            GroupCard {
                shown.forEachIndexed { i, x ->
                    if (i > 0) Divider1()
                    AppRow(
                        title = x.name.ifBlank { "—" },
                        sub = x.phone,
                        leading = { IconChip(Icons.Default.Person, c.idle) },
                        onClick = { clientId = x.id; projectId = null },
                    )
                }
                if (shown.isNotEmpty()) Divider1()
                AppRow(
                    title = L.t("new_client"),
                    leading = { IconChip(Icons.Default.Person, c.accentTone) },
                    onClick = { Nav.go(Screen.ClientEdit(null)) },
                )
            }
        }

        // Проект (необязательно).
        if (clientId != null && clientProjects.isNotEmpty()) {
            SectionLabel(L.t("project"))
            val options = listOf(L.t("no_project")) + clientProjects.map { projectLabel(it) }
            val sel = clientProjects.indexOfFirst { it.id == projectId }.let { if (it < 0) 0 else it + 1 }
            ToneDropdown(options = options, selected = sel, tone = c.idle, big = true) { i ->
                projectId = if (i == 0) null else clientProjects[i - 1].id
            }
        }

        // Когда.
        SectionLabel(L.t("date"))
        GhostButton(fmtDate(date, weekday = true), Modifier.fillMaxWidth()) {
            Platform.api.pickDate(date) { date = it }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(L.t("start"), fontSize = 12.sp, color = c.mut, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                GhostButton(start.ifBlank { "—" }, Modifier.fillMaxWidth()) {
                    Platform.api.pickTime(start.ifBlank { "09:00" }) { t ->
                        val len = (Logic.minutes(end) ?: 0) - (Logic.minutes(start) ?: 0)
                        start = t
                        end = Logic.plusMinutes(t, if (len > 0) len else 60)
                        endError = false
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(L.t("end"), fontSize = 12.sp, color = c.mut, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                GhostButton(end.ifBlank { "—" }, Modifier.fillMaxWidth(), danger = endError) {
                    Platform.api.pickTime(end.ifBlank { Logic.plusMinutes(start, 60) }) { end = it; endError = false }
                }
            }
        }

        if (endError) {
            Text(
                L.t("bad_end"), fontSize = 14.sp, color = c.blocked.fg,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp, end = 4.dp),
            )
        }

        // Цель.
        SectionLabel(L.t("purpose"))
        QuickChips(
            listOf(L.t("p_measure"), L.t("p_install"), L.t("p_finish"), L.t("p_service")),
            selected = purpose,
        ) { purpose = it }
        Spacer(Modifier.height(10.dp))
        Field(L.t("purpose"), purpose) { purpose = it }
        Spacer(Modifier.height(10.dp))
        Field(L.t("note"), note, singleLine = false, minLines = 2) { note = it }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(L.t("cancel"), Modifier.weight(1f)) { Nav.back() }
            PrimaryButton(L.t("save"), Modifier.weight(1f)) { trySave() }
        }
    }
}

/* ----------------------------------------------------------------- встреча */

@Composable
fun MeetingScreen(id: String) {
    val c = LocalAppColors.current
    val appt by watch(id, null) { Repo.dao.appointment(id) }
    val a = appt
    val client by watch(a?.clientId, null) { Repo.dao.client(a?.clientId ?: "") }
    val project by watch(a?.projectId, null) { Repo.dao.project(a?.projectId ?: "") }
    val clientProjects by watch(a?.clientId, emptyList()) { Repo.dao.projectsOf(a?.clientId ?: "") }
    var askCancel by remember { mutableStateOf(false) }
    var askProject by remember { mutableStateOf(false) }

    // Отчёт делается в проекте: из визита открываем проект. Проведённый визит открывает свой отчёт.
    fun openResult(meeting: Appointment, projectId: String) {
        io {
            val existing = Repo.dao.visitFor(meeting.id)
            if (existing != null) Nav.go(Screen.VisitEdit(existing.id, existing.projectId, meeting.id))
            else Nav.go(Screen.ProjectView(projectId, meeting.id))
        }
    }

    Page(
        title = a?.purpose?.ifBlank { null } ?: L.t("meeting"),
        backLabel = L.t("back"),
        overlay = {
            if (askCancel && a != null) {
                ConfirmDialog(L.t("cancel_meeting") + "?", L.t("cancel_meeting_q"), confirm = L.t("cancel_meeting"), dismiss = L.t("back"), onCancel = { askCancel = false }) {
                    askCancel = false
                    io {
                        Repo.dao.save(a.copy(status = 2))
                        Platform.api.remind("meet:" + a.id, "", "", "", "")
                    }
                }
            }
            if (askProject && a != null) {
                val options = clientProjects.map { projectLabel(it) } + L.t("create_project")
                ChoiceDialog(L.t("choose_project_q"), options, { askProject = false }) { i ->
                    askProject = false
                    if (i < clientProjects.size) {
                        val p = clientProjects[i]
                        io {
                            Repo.dao.save(a.copy(projectId = p.id))
                            openResult(a, p.id)
                        }
                    } else {
                        // Новый проект создаётся сразу с адресом клиента — детали можно дописать потом.
                        val cl = client
                        val p = Project(
                            clientId = a.clientId,
                            city = cl?.city ?: "", street = cl?.street ?: "",
                            house = cl?.house ?: "", apt = cl?.apt ?: "",
                            title = if (cl == null || (cl.city.isBlank() && cl.street.isBlank())) (cl?.name ?: L.t("project")) else "",
                        )
                        io {
                            Repo.dao.save(p)
                            Repo.dao.save(a.copy(projectId = p.id))
                            openResult(a, p.id)
                        }
                    }
                }
            }
        },
    ) {
        if (a == null) return@Page
        val tone = meetingStatusTone(a, c)
        Text(
            listOf(fmtDate(a.date, weekday = true), timeRange(a)).filter { it.isNotBlank() }.joinToString(", "),
            fontSize = 17.sp, color = c.ink, fontWeight = FontWeight.SemiBold,
            textDecoration = if (a.status == 2) TextDecoration.LineThrough else null,
            modifier = Modifier.padding(top = 4.dp),
        )
        Spacer(Modifier.height(6.dp))
        Pill(meetingStatusName(a), tone)

        val cl = client
        val p = project
        if (cl != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                cl.name.ifBlank { "—" }, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.ink,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { Nav.go(Screen.ClientView(cl.id)) },
            )
            if (cl.phone.isNotBlank()) Text(cl.phone, fontSize = 15.sp, color = c.mut)
        }
        val place = p?.let { projectAddress(it) }?.ifBlank { null } ?: cl?.let { clientAddress(it) } ?: ""
        if (place.isNotBlank()) Text(place, fontSize = 15.sp, color = c.mut)
        if (p != null && p.access.isNotBlank()) Text(p.access, fontSize = 15.sp, color = c.ink, modifier = Modifier.padding(top = 4.dp))
        if (a.note.isNotBlank()) Text(a.note, fontSize = 15.sp, color = c.ink, modifier = Modifier.padding(top = 6.dp))

        Spacer(Modifier.height(14.dp))
        ContactActions(cl?.phone ?: "", cl?.email ?: "", place)

        Spacer(Modifier.height(18.dp))
        if (a.status != 2) {
            PrimaryButton(if (a.status == 1) L.t("open_result") else L.t("open_project"), Modifier.fillMaxWidth()) {
                val pid = a.projectId
                if (pid == null) {
                    askProject = true
                } else {
                    io {
                        // Объект удалён, а встреча осталась — предлагаем выбрать другой объект клиента.
                        if (Repo.dao.projectNow(pid) == null) {
                            Repo.dao.save(a.copy(projectId = null))
                            askProject = true
                        } else {
                            openResult(a, pid)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        if (p != null && a.status == 1) {
            GhostButton(L.t("open_project"), Modifier.fillMaxWidth()) { Nav.go(Screen.ProjectView(p.id)) }
            Spacer(Modifier.height(10.dp))
        }
        if (a.status == 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(L.t("reschedule"), Modifier.weight(1f)) { Nav.go(Screen.CalendarPick(clientId = a.clientId, projectId = a.projectId, rescheduleId = a.id)) }
                GhostButton(L.t("cancel_meeting"), Modifier.weight(1f), danger = true) { askCancel = true }
            }
        }
        if (a.status == 2) {
            GhostButton(L.t("reschedule"), Modifier.fillMaxWidth()) { Nav.go(Screen.CalendarPick(clientId = a.clientId, projectId = a.projectId, rescheduleId = a.id)) }
        }
        Spacer(Modifier.width(1.dp))
    }
}
