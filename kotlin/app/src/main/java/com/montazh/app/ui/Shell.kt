package com.montazh.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.montazh.app.Glyphs
import com.montazh.app.L
import com.montazh.app.LocalAppColors
import com.montazh.app.Pill
import com.montazh.app.SectionLabel
import com.montazh.app.StripeCard
import com.montazh.app.data.Appointment
import com.montazh.app.data.Client
import com.montazh.app.data.Logic
import com.montazh.app.data.Project
import com.montazh.app.data.Repo
import com.montazh.app.data.name
import com.montazh.app.data.left

/** Корень приложения: шапка, экран, нижняя панель, меню и индикатор загрузки. */
@Composable
fun AppRoot(onLanguage: (String) -> Unit) {
    val c = LocalAppColors.current
    var menu by remember { mutableStateOf(false) }
    val screen = Nav.current
    val openMenu = { menu = true }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(openMenu)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (screen) {
                    Screen.Today -> TodayScreen(openMenu)
                    Screen.Projects -> ProjectsScreen(openMenu)
                    Screen.Calendar -> CalendarScreen(openMenu)
                    Screen.Clients -> ClientsScreen(openMenu)
                    is Screen.ClientView -> ClientScreen(screen.id)
                    is Screen.ClientEdit -> ClientEditScreen(screen.id, screen.forNewProject)
                    is Screen.NewProject -> NewProjectScreen(screen.clientId)
                    is Screen.ProjectView -> ProjectScreen(screen.id)
                    is Screen.ProjectEdit -> ProjectEditScreen(screen.id)
                    is Screen.Rooms -> RoomsScreen(screen.projectId)
                    is Screen.Materials -> MaterialsScreen(screen.projectId)
                    is Screen.Photos -> PhotosScreen(screen.projectId)
                    is Screen.Docs -> DocsScreen(screen.projectId)
                    is Screen.Journal -> JournalScreen(screen.projectId)
                    is Screen.MeetingEdit -> MeetingEditScreen(screen)
                    is Screen.MeetingView -> MeetingScreen(screen.id)
                    is Screen.VisitEdit -> VisitEditScreen(screen)
                }
            }
            if (screen.isRoot) BottomBar(screen)
        }
        if (menu) {
            SideMenu(onClose = { menu = false }) { code ->
                onLanguage(code)
                menu = false
            }
        }
        Busy.text?.let { BusyOverlay(it) }
    }
}

/** Графитовая полоса сверху: меню, название, язык. */
@Composable
private fun AppHeader(onMenu: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().background(c.navy).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.08f)).clickable { onMenu() },
            contentAlignment = Alignment.Center,
        ) { Icon(Glyphs.Menu, contentDescription = L.t("menu"), tint = Color.White, modifier = Modifier.size(22.dp)) }
        Box(Modifier.weight(1f).clickable { Nav.root(Screen.Today) }, contentAlignment = Alignment.Center) {
            Text("AirTools", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.08f)).clickable { onMenu() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                L.lang.uppercase().let { if (it == "UK") "UA" else it },
                fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White,
            )
        }
    }
}

@Composable
private fun BottomBar(current: Screen) {
    val c = LocalAppColors.current
    Column(Modifier.fillMaxWidth().background(c.surface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Tab(Glyphs.Home, L.t("today"), current == Screen.Today, Modifier.weight(1f)) { Nav.root(Screen.Today) }
            Tab(Glyphs.ListIc, L.t("projects"), current == Screen.Projects, Modifier.weight(1f)) { Nav.root(Screen.Projects) }
            Tab(Glyphs.Calendar, L.t("calendar"), current == Screen.Calendar, Modifier.weight(1f)) { Nav.root(Screen.Calendar) }
            Tab(Glyphs.People, L.t("clients"), current == Screen.Clients, Modifier.weight(1f)) { Nav.root(Screen.Clients) }
        }
    }
}

@Composable
private fun Tab(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val col = if (on) c.accent else c.mut
    Column(modifier.clickable { onClick() }.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = label, tint = col, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = col,
            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/* --------------------------------------------------------------- главная */

private fun placeOf(a: Appointment, client: Client?, project: Project?): String =
    project?.let { projectAddress(it) }?.ifBlank { null } ?: client?.let { clientAddress(it) } ?: ""

/** Открыть отчёт по выезду: сразу форма, если проект известен, иначе экран выезда. */
fun openReport(a: Appointment) {
    val pid = a.projectId
    if (pid != null) Nav.go(Screen.VisitEdit(null, pid, a.id)) else Nav.go(Screen.MeetingView(a.id))
}

@Composable
fun TodayScreen(onMenu: () -> Unit) {
    val c = LocalAppColors.current
    val appts by watch(Unit, emptyList()) { Repo.dao.appointments() }
    val clients by watch(Unit, emptyList()) { Repo.dao.clients() }
    val projects by watch(Unit, emptyList()) { Repo.dao.projects() }
    val materials by watch(Unit, emptyList()) { Repo.dao.materials() }
    val cById = clients.associateBy { it.id }
    val pById = projects.associateBy { it.id }
    val t = today()
    val planned = appts.filter { it.status == 0 }
    val todays = planned.filter { it.date == t }.sortedBy { it.start.ifBlank { "00:00" } }
    val overdue = planned.filter { it.date < t }.sortedByDescending { it.date }
    val upcoming = planned.filter { it.date > t && it.date <= plusDays(7) }.sortedBy { it.date + it.start }
    val activeIds = projects.filter { it.status != 2 }.map { it.id }.toSet()
    val toBring = materials.count { it.projectId in activeIds && it.left > 0 }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Продолжение шапки: дата, заголовок и цифры дня.
        Column(Modifier.fillMaxWidth().background(c.navy).padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 20.dp)) {
            Text(fmtDate(t, weekday = true).replaceFirstChar { it.uppercase() }, fontSize = 14.sp, color = c.navyMut)
            Text(L.t("today"), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = c.onNavy)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kpi("${todays.size}", L.t("kpi_visits"), Modifier.weight(1f)) { Nav.root(Screen.Calendar) }
                Kpi("${projects.count { it.status == 1 }}", L.t("kpi_active"), Modifier.weight(1f)) { Nav.root(Screen.Projects) }
                Kpi("$toBring", L.t("kpi_bring"), Modifier.weight(1f)) { Nav.root(Screen.Projects) }
                Kpi("${overdue.size}", L.t("kpi_noreport"), Modifier.weight(1f), alert = overdue.isNotEmpty()) {}
            }
        }

        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 32.dp)) {
            val first = todays.firstOrNull()
            NowCard(first, first?.let { cById[it.clientId] }, first?.projectId?.let { pById[it] })

            val later = todays.drop(1)
            if (later.isNotEmpty()) {
                SectionLabel(L.t("later_today"))
                VisitList(later, cById, pById, showDate = false, report = false)
            }
            if (overdue.isNotEmpty()) {
                SectionLabel(L.t("need_report"))
                VisitList(overdue, cById, pById, showDate = true, report = true)
            }
            if (upcoming.isNotEmpty()) {
                SectionLabel(L.t("upcoming"))
                VisitList(upcoming, cById, pById, showDate = true, report = false)
            }
        }
    }
}

@Composable
private fun Kpi(value: String, label: String, modifier: Modifier, alert: Boolean = false, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Column(
        modifier.clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.07f)).clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(value, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = if (alert) Color(0xFFF28B82) else c.onNavy)
        Text(label, fontSize = 12.sp, color = c.navyMut, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Текущий или следующий выезд: рамка с синей полосой, кнопка отчёта, Waze, звонок. */
@Composable
private fun NowCard(a: Appointment?, client: Client?, project: Project?) {
    val c = LocalAppColors.current
    StripeCard(c.accent, onClick = a?.let { { Nav.go(Screen.MeetingView(it.id)) } }) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            if (a == null) {
                Text(L.t("no_visits_today"), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = c.ink)
                Spacer(Modifier.height(12.dp))
                ActionButton(Glyphs.Calendar, L.t("schedule_visit"), Modifier.fillMaxWidth()) { Nav.go(Screen.MeetingEdit()) }
                return@Column
            }
            val started = a.start.isBlank() || (Logic.minutes(a.start) ?: 0) <= (Logic.minutes(nowTime()) ?: 0)
            val head = listOf(if (started) L.t("now_visit") else L.t("next_today"), a.purpose)
                .filter { it.isNotBlank() }.joinToString(" · ").uppercase()
            Text(head, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.mut, letterSpacing = 0.4.sp)
            if (a.start.isNotBlank()) {
                Text(timeRange(a).replace("–", " – "), fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = c.ink)
            }
            Text(
                client?.name?.ifBlank { null } ?: project?.let { projectLabel(it) } ?: "—",
                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.ink, modifier = Modifier.padding(top = 2.dp),
            )
            val place = placeOf(a, client, project)
            if (place.isNotBlank()) Text(place, fontSize = 14.sp, color = c.mut)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton(Glyphs.Check, L.t("visit_report"), Modifier.weight(1f)) { openReport(a) }
                SquareIcon(Glyphs.Pin) {
                    if (place.isBlank()) Platform.api.toast(L.t("no_address")) else Platform.api.waze(place)
                }
                SquareIcon(Glyphs.Phone) {
                    val ph = client?.phone ?: ""
                    if (ph.isBlank()) Platform.api.toast(L.t("no_phone")) else Platform.api.dial(ph)
                }
            }
        }
    }
}

/** Синяя кнопка с иконкой. */
@Composable
fun ActionButton(icon: ImageVector, text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        modifier.defaultMinSize(minHeight = 50.dp).clip(RoundedCornerShape(8.dp)).background(c.accent)
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.onAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SquareIcon(icon: ImageVector, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Box(
        Modifier.size(50.dp).clip(RoundedCornerShape(8.dp)).background(c.idle.bg).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = c.ink, modifier = Modifier.size(22.dp)) }
}

@Composable
private fun VisitList(list: List<Appointment>, cById: Map<String, Client>, pById: Map<String, Project>, showDate: Boolean, report: Boolean) {
    val c = LocalAppColors.current
    StripeCard(null) {
        list.forEachIndexed { i, a ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
            VisitLine(a, cById[a.clientId], a.projectId?.let { pById[it] }, showDate, report)
        }
    }
}

/** Строка выезда: время, клиент, адрес, метка цели или «не закрыт». */
@Composable
fun VisitLine(a: Appointment, client: Client?, project: Project?, showDate: Boolean, report: Boolean) {
    val c = LocalAppColors.current
    val place = placeOf(a, client, project)
    Row(
        Modifier.fillMaxWidth().clickable { if (report) openReport(a) else Nav.go(Screen.MeetingView(a.id)) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(62.dp)) {
            Text(
                if (showDate && report) fmtDate(a.date) else a.start.ifBlank { "—" },
                fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = c.ink, maxLines = 1,
            )
            if (showDate && !report) Text(fmtDate(a.date), fontSize = 12.sp, color = c.mut, maxLines = 1)
        }
        Column(Modifier.weight(1f)) {
            Text(
                client?.name?.ifBlank { null } ?: project?.let { projectLabel(it) } ?: "—",
                fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (place.isNotBlank()) Text(place, fontSize = 13.sp, color = c.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        when {
            report -> Pill(L.t("not_closed"), c.blocked)
            a.status == 1 -> Pill(L.t("held"), c.done)
            a.status == 2 -> Pill(L.t("cancelled"), c.idle)
            a.purpose.isNotBlank() -> Pill(a.purpose, c.accentTone)
        }
    }
}
