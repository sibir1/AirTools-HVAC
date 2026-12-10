package com.montazh.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.montazh.app.AppRow
import com.montazh.app.Divider1
import com.montazh.app.EmptyBox
import com.montazh.app.GroupCard
import com.montazh.app.IconChip
import com.montazh.app.L
import com.montazh.app.LocalAppColors
import com.montazh.app.Pill
import com.montazh.app.SectionLabel
import com.montazh.app.data.name
import com.montazh.app.data.Appointment
import com.montazh.app.data.Repo

/** Корень приложения: текущий экран, нижняя панель, меню и индикатор загрузки. */
@Composable
fun AppRoot(onLanguage: (String) -> Unit) {
    val c = LocalAppColors.current
    var menu by remember { mutableStateOf(false) }
    val screen = Nav.current
    val openMenu = { menu = true }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize()) {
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

@Composable
private fun BottomBar(current: Screen) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().background(c.surface).padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        Tab(Icons.Default.Home, L.t("today"), current == Screen.Today, Modifier.weight(1f)) { Nav.root(Screen.Today) }
        Tab(Icons.Default.List, L.t("projects"), current == Screen.Projects, Modifier.weight(1f)) { Nav.root(Screen.Projects) }
        Tab(Icons.Default.DateRange, L.t("calendar"), current == Screen.Calendar, Modifier.weight(1f)) { Nav.root(Screen.Calendar) }
        Tab(Icons.Default.Person, L.t("clients"), current == Screen.Clients, Modifier.weight(1f)) { Nav.root(Screen.Clients) }
    }
}

@Composable
private fun Tab(icon: ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable { onClick() }.padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(12.dp))
                .background(if (on) c.accentTone.bg else c.surface)
                .padding(horizontal = 18.dp, vertical = 4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = if (on) c.accent else c.mut, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = if (on) c.accent else c.mut,
            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

/* --------------------------------------------------------------- сегодня */

@Composable
private fun MeetingRow(a: Appointment, clientName: String, place: String, overdue: Boolean) {
    val c = LocalAppColors.current
    val tone = if (overdue) c.blocked else c.accentTone
    AppRow(
        title = clientName.ifBlank { "—" },
        sub = listOf(a.start, a.purpose).filter { it.isNotBlank() }.joinToString(" · "),
        sub2 = place.takeIf { it.isNotBlank() },
        leading = { IconChip(Icons.Default.DateRange, tone) },
        trailing = { if (a.date != today()) Pill(fmtDate(a.date), tone) },
        onClick = {
            val pid = a.projectId
            if (pid != null) Nav.go(Screen.ProjectView(pid)) else Nav.go(Screen.ClientView(a.clientId))
        },
    )
}

@Composable
fun TodayScreen(onMenu: () -> Unit) {
    val c = LocalAppColors.current
    val appts by watch(Unit, emptyList()) { Repo.dao.appointments() }
    val clients by watch(Unit, emptyList()) { Repo.dao.clients() }
    val projects by watch(Unit, emptyList()) { Repo.dao.projects() }
    val cById = clients.associateBy { it.id }
    val pById = projects.associateBy { it.id }
    val t = today()
    val planned = appts.filter { it.status == 0 }
    val todays = planned.filter { it.date == t }.sortedBy { it.start }
    val overdue = planned.filter { it.date < t }
    val week = plusDays(7)
    val upcoming = planned.filter { it.date > t && it.date <= week }

    fun place(a: Appointment): String {
        val p = a.projectId?.let { pById[it] }
        return if (p != null) projectAddress(p) else cById[a.clientId]?.let { clientAddress(it) } ?: ""
    }

    Page(title = fmtDate(t, weekday = true).replaceFirstChar { it.uppercase() }, onMenu = onMenu) {
        SectionLabel(L.t("today"))
        if (todays.isEmpty()) {
            EmptyBox(L.t("no_meetings_today"))
        } else {
            GroupCard {
                todays.forEachIndexed { i, a ->
                    if (i > 0) Divider1()
                    MeetingRow(a, cById[a.clientId]?.name ?: "", place(a), false)
                }
            }
        }
        if (overdue.isNotEmpty()) {
            SectionLabel(L.t("overdue"))
            GroupCard {
                overdue.forEachIndexed { i, a ->
                    if (i > 0) Divider1()
                    MeetingRow(a, cById[a.clientId]?.name ?: "", place(a), true)
                }
            }
        }
        if (upcoming.isNotEmpty()) {
            SectionLabel(L.t("upcoming"))
            GroupCard {
                upcoming.forEachIndexed { i, a ->
                    if (i > 0) Divider1()
                    MeetingRow(a, cById[a.clientId]?.name ?: "", place(a), false)
                }
            }
        }

        val active = projects.filter { it.status == 1 }
        if (active.isNotEmpty()) {
            SectionLabel(com.montazh.app.statusName(1))
            GroupCard {
                active.take(8).forEachIndexed { i, p ->
                    if (i > 0) Divider1()
                    AppRow(
                        title = projectLabel(p),
                        sub = cById[p.clientId]?.name,
                        leading = { IconChip(statusIcon(p.status), c.pstatus(p.status)) },
                        onClick = { Nav.go(Screen.ProjectView(p.id)) },
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarScreen(onMenu: () -> Unit) {
    Page(title = L.t("calendar"), onMenu = onMenu) {
        Spacer(Modifier.height(14.dp))
        EmptyBox(L.t("calendar_soon"))
    }
}
