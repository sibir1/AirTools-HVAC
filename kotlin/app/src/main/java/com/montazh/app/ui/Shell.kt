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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.montazh.app.EmojiChip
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

/** Корень приложения: шапка, текущий экран, меню и индикатор загрузки. */
@Composable
fun AppRoot(onLanguage: (String) -> Unit) {
    val c = LocalAppColors.current
    var menu by remember { mutableStateOf(false) }
    val screen = Nav.current
    val openMenu = { menu = true }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c.bgTop, c.bg, c.bg)))) {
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

/** Шапка как в ClimaSnap: меню, значок, название, язык. */
@Composable
private fun AppHeader(onMenu: () -> Unit) {
    val c = LocalAppColors.current
    Column(Modifier.fillMaxWidth().background(c.surface.copy(alpha = 0.94f))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(16.dp)).background(c.navy).clickable { onMenu() },
                contentAlignment = Alignment.Center,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { Box(Modifier.width(20.dp).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(Color.White)) }
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White)
                    .border(2.dp, c.accentTone.bg, CircleShape)
                    .clickable { Nav.root(Screen.Today) },
                contentAlignment = Alignment.Center,
            ) { Text("❄️", fontSize = 22.sp) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).clickable { Nav.root(Screen.Today) }) {
                Text("AirTools", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = c.ink, maxLines = 1)
                Text(
                    L.t("brand_sub"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = c.accent,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(c.navy).clickable { onMenu() }.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    L.lang.uppercase().let { if (it == "UK") "UA" else it },
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.navy,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
                Text("⌄", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.navyMut, modifier = Modifier.padding(horizontal = 8.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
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
    val cById = clients.associateBy { it.id }
    val pById = projects.associateBy { it.id }
    val t = today()
    val tomorrow = plusDays(1)
    val planned = appts.filter { it.status == 0 }
    val todays = planned.filter { it.date == t }.sortedBy { it.start.ifBlank { "00:00" } }
    val overdue = planned.filter { it.date < t }.sortedByDescending { it.date }
    val upcoming = planned.filter { it.date > t && it.date <= plusDays(7) }.sortedBy { it.date + it.start }
    val first = todays.firstOrNull()

    Page(title = "", onMenu = onMenu) {
        Text(
            fmtDate(t, weekday = true).replaceFirstChar { it.uppercase() },
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.mut,
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 10.dp),
        )

        // Главный блок: текущий или следующий выезд.
        NowCard(first, first?.let { cById[it.clientId] }, first?.projectId?.let { pById[it] })

        Spacer(Modifier.height(14.dp))
        BigNavCard(
            "📅", c.accentTone.bg, c.accent2, L.t("calendar"),
            L.f("cal_sub", todays.size, planned.count { it.date == tomorrow }),
        ) { Nav.go(Screen.Calendar) }
        Spacer(Modifier.height(12.dp))
        BigNavCard(
            "📁", c.purple.bg, Color(0xFF6D5DF0), L.t("projects"),
            L.f("proj_sub", projects.count { it.status == 1 }, projects.count { it.status == 0 }),
            badge = overdue.size,
        ) { Nav.go(Screen.Projects) }
        Spacer(Modifier.height(12.dp))
        BigNavCard("👥", c.amber.bg, Color(0xFFF0A020), L.t("clients"), L.f("cli_sub", clients.size)) {
            Nav.go(Screen.Clients)
        }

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

@Composable
private fun NowCard(a: Appointment?, client: Client?, project: Project?) {
    val c = LocalAppColors.current
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.navy)
            .clickable(enabled = a != null) { a?.let { Nav.go(Screen.MeetingView(it.id)) } }
            .padding(20.dp),
    ) {
        if (a == null) {
            Text(L.t("no_visits_today"), fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = c.onNavy)
            Spacer(Modifier.height(16.dp))
            WhiteButton("📅  " + L.t("schedule_visit"), Modifier.fillMaxWidth()) { Nav.go(Screen.MeetingEdit()) }
            return@Column
        }
        val started = a.start.isBlank() || (Logic.minutes(a.start) ?: 0) <= (Logic.minutes(nowTime()) ?: 0)
        val head = listOf(
            if (started) L.t("now_visit") else L.t("next_today"),
            timeRange(a), a.purpose,
        ).filter { it.isNotBlank() }.joinToString(" · ")
        Text(head, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.navyMut)
        Text(
            client?.name?.ifBlank { null } ?: project?.let { projectLabel(it) } ?: "—",
            fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold, color = c.onNavy,
            modifier = Modifier.padding(top = 6.dp),
        )
        val place = placeOf(a, client, project)
        if (place.isNotBlank()) Text(place, fontSize = 16.sp, color = c.navyMut, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            WhiteButton("✅  " + L.t("visit_report"), Modifier.weight(1f)) { openReport(a) }
            NavyIcon("🧭") {
                if (place.isBlank()) Platform.api.toast(L.t("no_address")) else Platform.api.waze(place)
            }
            NavyIcon("📞") {
                val ph = client?.phone ?: ""
                if (ph.isBlank()) Platform.api.toast(L.t("no_phone")) else Platform.api.dial(ph)
            }
        }
    }
}

@Composable
fun WhiteButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.defaultMinSize(minHeight = 56.dp).clip(RoundedCornerShape(18.dp)).background(Color.White)
            .clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F1A2E), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun NavyIcon(emoji: String, onClick: () -> Unit) {
    Box(
        Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.12f)).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = 24.sp) }
}

/** Большая карточка-раздел, как «חישוב / כלים / פרויקטים» в ClimaSnap. */
@Composable
fun BigNavCard(emoji: String, chipBg: Color, stripe: Color, title: String, sub: String, badge: Int = 0, onClick: () -> Unit) {
    val c = LocalAppColors.current
    StripeCard(stripe, onClick = onClick) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box {
                EmojiChip(emoji, chipBg, 72)
                if (badge > 0) {
                    Box(
                        Modifier.align(Alignment.TopEnd).size(28.dp).clip(CircleShape).background(Color.White).padding(3.dp)
                            .clip(CircleShape).background(c.work.fg),
                        contentAlignment = Alignment.Center,
                    ) { Text("$badge", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White) }
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = c.ink)
                Text(sub, fontSize = 15.sp, color = c.mut, modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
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

/** Строка выезда: время, клиент, адрес, цель и одна кнопка справа. */
@Composable
fun VisitLine(a: Appointment, client: Client?, project: Project?, showDate: Boolean, report: Boolean) {
    val c = LocalAppColors.current
    val tone = meetingStatusTone(a, c)
    val place = placeOf(a, client, project)
    Row(
        Modifier.fillMaxWidth().clickable { Nav.go(Screen.MeetingView(a.id)) }.padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(5.dp).height(52.dp).clip(RoundedCornerShape(3.dp)).background(tone.fg))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.width(66.dp)) {
            Text(a.start.ifBlank { "—" }, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = c.ink)
            if (showDate) Text(fmtDate(a.date), fontSize = 13.sp, color = c.mut, maxLines = 1)
        }
        Column(Modifier.weight(1f)) {
            Text(
                client?.name?.ifBlank { null } ?: project?.let { projectLabel(it) } ?: "—",
                fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (place.isNotBlank()) Text(place, fontSize = 14.sp, color = c.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (a.purpose.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Pill(a.purpose, tone)
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                .background(if (report) c.done.bg else c.accentTone.bg)
                .clickable {
                    if (report) openReport(a)
                    else if (place.isBlank()) Platform.api.toast(L.t("no_address")) else Platform.api.waze(place)
                },
            contentAlignment = Alignment.Center,
        ) { Text(if (report) "✅" else "🧭", fontSize = 24.sp) }
    }
}
