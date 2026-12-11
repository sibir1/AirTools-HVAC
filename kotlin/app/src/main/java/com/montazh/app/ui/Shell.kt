package com.montazh.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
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
import com.montazh.app.StripeCard
import com.montazh.app.data.Appointment
import com.montazh.app.data.Client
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
            // На главной своя большая шапка с логотипом.
            if (screen != Screen.Today) AppHeader(openMenu)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (screen) {
                    Screen.Today -> TodayScreen(openMenu)
                    Screen.Projects -> ProjectsScreen(openMenu)
                    Screen.Calendar -> CalendarScreen(openMenu)
                    Screen.Clients -> ClientsScreen(openMenu)
                    is Screen.ClientView -> ClientScreen(screen.id)
                    is Screen.ClientEdit -> ClientEditScreen(screen.id, screen.forNewProject)
                    is Screen.NewProject -> NewProjectScreen(screen.clientId)
                    is Screen.ProjectView -> ProjectScreen(screen.id, screen.appointmentId)
                    is Screen.ProjectEdit -> ProjectEditScreen(screen.id)
                    is Screen.Rooms -> RoomsScreen(screen.projectId)
                    is Screen.Materials -> MaterialsScreen(screen.projectId)
                    is Screen.Photos -> PhotosScreen(screen.projectId)
                    is Screen.Docs -> DocsScreen(screen.projectId)
                    is Screen.Journal -> JournalScreen(screen.projectId)
                    is Screen.MeetingEdit -> MeetingEditScreen(screen)
                    is Screen.MeetingView -> MeetingScreen(screen.id)
                    is Screen.CalendarPick -> CalendarScreen(openMenu, screen)
                    is Screen.VisitEdit -> VisitEditScreen(screen)
                    Screen.Settings -> SettingsScreen(onLanguage)
                    Screen.AllMaterials -> AllMaterialsScreen()
                }
            }
            if (screen.isRoot && screen != Screen.Today) BottomBar(screen)
        }
        SideMenu(menu) { menu = false }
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
            Text(L.t("app_name"), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        // Язык теперь в настройках; место справа оставлено, чтобы название стояло по центру.
        Spacer(Modifier.size(40.dp))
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

/** Из визита — в проект: там отмечают сделанное и делают отчёт. Без проекта — экран визита, где его выбирают. */
fun openReport(a: Appointment) {
    val pid = a.projectId
    if (pid == null) {
        Nav.go(Screen.MeetingView(a.id))
        return
    }
    io {
        // Проект могли удалить: тогда — экран встречи, где выбирают другой объект клиента.
        if (Repo.dao.projectNow(pid) == null) Nav.go(Screen.MeetingView(a.id))
        else Nav.go(Screen.ProjectView(pid, a.id))
    }
}

/** Версия для подписи внизу главной. */
const val APP_VERSION = "2.9.1"

/** Главная: шапка с логотипом и названием, шесть плиток-разделов, подпись разработчика. */
@Composable
fun TodayScreen(onMenu: () -> Unit) {
    val c = LocalAppColors.current
    val appts by watch(Unit, emptyList()) { Repo.dao.appointments() }
    val clients by watch(Unit, emptyList()) { Repo.dao.clients() }
    val projects by watch(Unit, emptyList()) { Repo.dao.projects() }
    val materials by watch(Unit, emptyList()) { Repo.dao.materials() }
    val t = today()
    val todays = appts.count { it.status == 0 && it.date == t }
    val activeIds = projects.filter { it.status != 2 }.map { it.id }.toSet()
    val toBring = materials.count { it.projectId in activeIds && it.left > 0 }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val full = maxHeight
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = full),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            HomeHeader(onMenu, fmtDate(t, weekday = true).replaceFirstChar { it.uppercase() } + " · " + L.f("n_visits", todays))

            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val tiles = listOf(
                    HomeTile(Glyphs.Calendar, c.accentTone, L.t("calendar"), L.f("tile_cal_sub", todays)) { Nav.root(Screen.Calendar) },
                    HomeTile(Glyphs.ListIc, c.amber, L.t("projects"), L.f("tile_proj_sub", projects.count { it.status == 1 })) { Nav.root(Screen.Projects) },
                    HomeTile(Glyphs.Phone, c.done, L.t("clients"), L.f("cli_sub", clients.size)) { Nav.root(Screen.Clients) },
                    HomeTile(Glyphs.Home, c.purple, L.t("tile_new"), L.t("tile_new_sub")) { Nav.go(Screen.NewProject()) },
                    HomeTile(Glyphs.Box, c.amber, L.t("materials"), L.f("tile_mat_sub", toBring)) { Nav.go(Screen.AllMaterials) },
                    HomeTile(Glyphs.Settings, c.idle, L.t("settings"), L.t("tile_set_sub")) { Nav.go(Screen.Settings) },
                )
                tiles.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { HomeTileCard(it, Modifier.weight(1f)) }
                    }
                }
            }

            HomeFooter()
        }
    }
}

@Composable
private fun HomeHeader(onMenu: () -> Unit, dateLine: String) {
    val c = LocalAppColors.current
    Box(Modifier.fillMaxWidth().background(c.navy)) {
        Box(
            Modifier.padding(14.dp).size(40.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.08f))
                .clickable { onMenu() },
            contentAlignment = Alignment.Center,
        ) { Icon(Glyphs.Menu, contentDescription = L.t("menu"), tint = Color.White, modifier = Modifier.size(22.dp)) }
        Column(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 30.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(L.t("app_name"), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, letterSpacing = (-0.5).sp)
            Text(
                L.t("tagline"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFDDE1E6),
                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                dateLine, fontSize = 14.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

private class HomeTile(val icon: ImageVector, val tone: com.montazh.app.Tone, val title: String, val sub: String, val onClick: () -> Unit)

@Composable
private fun HomeTileCard(t: HomeTile, modifier: Modifier) {
    val c = LocalAppColors.current
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).background(c.surface).border(1.dp, c.line, RoundedCornerShape(10.dp))
            .clickable { t.onClick() }.padding(horizontal = 8.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)).background(t.tone.bg), contentAlignment = Alignment.Center) {
            Icon(t.icon, contentDescription = null, tint = t.tone.fg, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(t.title, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(t.sub, fontSize = 12.sp, color = c.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HomeFooter() {
    val c = LocalAppColors.current
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
        Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(L.t("made_by"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Text(L.f("version_line", APP_VERSION), fontSize = 12.sp, color = c.mut, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Логотип: синий квадрат, кондиционер и потоки воздуха. Рисуется в сетке 76×76. */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val k = size.minDimension / 76f
        drawRoundRect(
            Brush.linearGradient(listOf(Color(0xFF4F82C2), Color(0xFF2B5288)), Offset.Zero, Offset(size.width, size.height)),
            cornerRadius = CornerRadius(20 * k),
        )
        drawRoundRect(Color.White, Offset(15 * k, 18 * k), Size(46 * k, 16 * k), CornerRadius(5 * k))
        drawRoundRect(Color(0xFF2B5288), Offset(21 * k, 28 * k), Size(34 * k, 2.6f * k), CornerRadius(1.3f * k))
        listOf(22f, 38f, 54f).forEach { x ->
            val path = Path().apply {
                moveTo(x * k, 42 * k)
                cubicTo((x + 4) * k, 46 * k, (x + 4) * k, 50 * k, x * k, 54 * k)
            }
            drawPath(path, Color.White, style = Stroke(width = 4 * k, cap = StrokeCap.Round))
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
        // Длинная подпись переносится на вторую строку, а не обрезается.
        Text(
            text, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.onAccent, maxLines = 2,
            overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center, lineHeight = 18.sp,
        )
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
