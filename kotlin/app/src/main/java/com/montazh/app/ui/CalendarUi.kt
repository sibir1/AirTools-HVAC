package com.montazh.app.ui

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
    val c = LocalAppColors.current
    val tone = meetingStatusTone(a, c)
    val place = project?.let { projectAddress(it) }?.ifBlank { null } ?: client?.let { clientAddress(it) } ?: ""
    AppRow(
        title = listOf(timeRange(a), client?.name ?: "").filter { it.isNotBlank() }.joinToString("  "),
        sub = listOf(place, a.purpose).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { null },
        leading = { IconChip(meetingIcon(a), tone) },
        trailing = {
            when {
                a.status != 0 -> Pill(meetingStatusName(a), tone)
                showDate -> Pill(fmtDate(a.date), tone)
            }
        },
        onClick = { Nav.go(Screen.MeetingView(a.id)) },
    )
}

/* -------------------------------------------------------------- календарь */

@Composable
fun CalendarScreen(onMenu: () -> Unit) {
    val c = LocalAppColors.current
    val appts by watch(Unit, emptyList()) { Repo.dao.appointments() }
    val clients by watch(Unit, emptyList()) { Repo.dao.clients() }
    val projects by watch(Unit, emptyList()) { Repo.dao.projects() }
    var selected by remember { mutableStateOf(today()) }
    var month by remember { mutableStateOf(today().substring(0, 7)) }

    val cById = clients.associateBy { it.id }
    val pById = projects.associateBy { it.id }
    val busyDays = appts.filter { it.status == 0 }.map { it.date }.toSet()

    Page(
        title = L.t("calendar"),
        onMenu = onMenu,
        bottomPad = 110,
        overlay = {
            Fab(L.t("new_meeting"), { Nav.go(Screen.MeetingEdit(date = selected)) }, Modifier.align(Alignment.BottomEnd))
        },
    ) {
        Spacer(Modifier.height(10.dp))
        GroupCard {
            Column(Modifier.padding(12.dp)) {
                MonthHeader(
                    month,
                    onPrev = { month = shiftMonth(month, -1) },
                    onNext = { month = shiftMonth(month, 1) },
                    onToday = { selected = today(); month = today().substring(0, 7) },
                )
                Spacer(Modifier.height(8.dp))
                MonthGrid(month, selected, busyDays) { selected = it }
            }
        }

        SectionLabel(fmtDate(selected, weekday = true))
        val day = appts.filter { it.date == selected }.sortedBy { it.start }
        if (day.isEmpty()) {
            EmptyBox(L.t("no_meetings_day"))
        } else {
            GroupCard {
                day.forEachIndexed { i, a ->
                    if (i > 0) Divider1()
                    MeetingRow(a, cById[a.clientId], a.projectId?.let { pById[it] }, showDate = false)
                }
            }
        }
    }
}

private fun shiftMonth(ym: String, n: Int): String {
    val cal = Calendar.getInstance()
    cal.time = SimpleDateFormat("yyyy-MM", Locale.US).parse(ym) ?: return ym
    cal.add(Calendar.MONTH, n)
    return SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
}

@Composable
private fun MonthHeader(ym: String, onPrev: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    val c = LocalAppColors.current
    val title = SimpleDateFormat("LLLL yyyy", Locale(L.lang))
        .format(SimpleDateFormat("yyyy-MM", Locale.US).parse(ym) ?: java.util.Date())
        .replaceFirstChar { it.uppercase() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) {
            Icon(Icons.Default.ArrowBack, contentDescription = null, tint = c.ink)
        }
        Text(
            title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.ink,
            modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = c.ink)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Text(
            L.t("go_today"), color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { onToday() }
                .padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

/** Сетка месяца: неделя с воскресенья, как принято в Израиле. */
@Composable
private fun MonthGrid(ym: String, selected: String, busy: Set<String>, onPick: (String) -> Unit) {
    val c = LocalAppColors.current
    val cal = Calendar.getInstance()
    cal.time = SimpleDateFormat("yyyy-MM", Locale.US).parse(ym) ?: java.util.Date()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    val firstDow = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY // 0..6
    val days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val names = DateFormatSymbols(Locale(L.lang)).shortWeekdays // [1]=воскресенье
    val t = today()

    Row(Modifier.fillMaxWidth()) {
        (Calendar.SUNDAY..Calendar.SATURDAY).forEach { d ->
            Text(
                names.getOrNull(d) ?: "",
                modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                fontSize = 12.sp, color = c.mut,
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    val cells = firstDow + days
    val rows = (cells + 6) / 7
    for (r in 0 until rows) {
        Row(Modifier.fillMaxWidth()) {
            for (col in 0 until 7) {
                val n = r * 7 + col - firstDow + 1
                if (n < 1 || n > days) {
                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                } else {
                    val iso = "$ym-" + n.toString().padStart(2, '0')
                    val isSel = iso == selected
                    val isToday = iso == t
                    Box(
                        Modifier.weight(1f).aspectRatio(1f).padding(2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) c.accent else c.surface)
                            .then(
                                if (isToday && !isSel) Modifier.border(1.5.dp, c.accent, RoundedCornerShape(12.dp))
                                else Modifier
                            )
                            .clickable { onPick(iso) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$n", fontSize = 15.sp,
                            fontWeight = if (isToday || isSel) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSel) c.onAccent else c.ink,
                        )
                        if (iso in busy) {
                            Box(
                                Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).size(5.dp)
                                    .clip(CircleShape).background(if (isSel) c.onAccent else c.accent)
                            )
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
    var start by remember { mutableStateOf("09:00") }
    var end by remember { mutableStateOf("10:00") }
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

    fun openResult(meeting: Appointment, projectId: String) {
        io {
            val existing = Repo.dao.visitFor(meeting.id)
            Nav.go(Screen.VisitEdit(existing?.id, projectId, meeting.id))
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
            PrimaryButton(if (a.status == 1) L.t("open_result") else L.t("record_result"), Modifier.fillMaxWidth()) {
                val pid = a.projectId
                if (pid != null) openResult(a, pid) else askProject = true
            }
            Spacer(Modifier.height(10.dp))
        }
        if (p != null) {
            GhostButton(L.t("open_project"), Modifier.fillMaxWidth()) { Nav.go(Screen.ProjectView(p.id)) }
            Spacer(Modifier.height(10.dp))
        }
        if (a.status == 0) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(L.t("reschedule"), Modifier.weight(1f)) { Nav.go(Screen.MeetingEdit(id = a.id)) }
                GhostButton(L.t("cancel_meeting"), Modifier.weight(1f), danger = true) { askCancel = true }
            }
        }
        if (a.status == 2) {
            GhostButton(L.t("reschedule"), Modifier.fillMaxWidth()) { Nav.go(Screen.MeetingEdit(id = a.id)) }
        }
        Spacer(Modifier.width(1.dp))
    }
}
