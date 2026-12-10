package com.montazh.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Actions(
    val back: () -> Unit,
    val openMenu: () -> Unit,
    val openProject: (String) -> Unit,
    val openWork: (String, String) -> Unit,
    val openPhotos: (String, String, Boolean) -> Unit,
    val openVisit: (String, String) -> Unit,
    val openCalendar: () -> Unit,
    val pickTime: (String, (String) -> Unit) -> Unit,
    val toPhoneCalendar: (Project, Visit) -> Unit,
    val newProject: () -> Unit,
    val pickContact: () -> Unit,
    val takePhoto: (Int) -> Unit,
    val pickPhotos: (Int) -> Unit,
    val pickPdf: () -> Unit,
    val openDoc: (Draw) -> Unit,
    val pickDate: (String, (String) -> Unit) -> Unit,
    val editProject: (String) -> Unit,
    val dial: (Project) -> Unit,
    val whatsapp: (Project) -> Unit,
    val mail: (Project) -> Unit,
    val waze: (Project) -> Unit,
    val toast: (String) -> Unit,
    val dueChanged: (Project, Work) -> Unit,
)

object Busy {
    var on by mutableStateOf(false)
        private set
    var text by mutableStateOf("")
        private set

    fun start(label: String) {
        text = label
        on = true
    }

    fun stop() {
        on = false
    }
}

@Composable
fun ConfirmDialog(title: String, body: String?, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val c = LocalAppColors.current
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = if (body == null) null else ({ Text(body) }),
        confirmButton = { TextButton(onClick = onConfirm) { Text(L.t("delete")) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(L.t("cancel")) } },
        containerColor = c.surface,
        titleContentColor = c.ink,
        textContentColor = c.ink,
    )
}

@Composable
fun BusyOverlay() {
    val c = LocalAppColors.current
    Box(
        Modifier.fillMaxSize().background(Color(0x99070C12)).clickable(enabled = false) { },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.clip(RoundedCornerShape(18.dp)).background(c.surface).padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(color = c.accent)
            Spacer(Modifier.height(14.dp))
            Text(Busy.text, color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

object NewForm {
    var fn by mutableStateOf("")
    var ln by mutableStateOf("")
    var phone by mutableStateOf("")
    var email by mutableStateOf("")
    var city by mutableStateOf("")
    var addr by mutableStateOf("")
    var model by mutableStateOf("")
    fun clear() {
        fn = ""; ln = ""; phone = ""; email = ""; city = ""; addr = ""; model = ""
    }

    fun from(p: Project) {
        fn = p.fn; ln = p.ln; phone = p.phone; email = p.email
        city = p.city; addr = p.addr; model = p.model
    }

    fun into(p: Project) {
        p.fn = fn.trim(); p.ln = ln.trim(); p.phone = phone.trim(); p.email = email.trim()
        p.city = city.trim(); p.addr = addr.trim(); p.model = model.trim()
    }
}

private fun statusIcon(i: Int): ImageVector = when (i) {
    1 -> Icons.Default.PlayArrow
    2 -> Icons.Default.Refresh
    3 -> Icons.Default.Check
    else -> Icons.Default.List
}

fun shortDate(iso: String): String =
    if (iso.length == 10) iso.substring(8) + "." + iso.substring(5, 7) else iso

private fun today(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun nowTime(): String =
    SimpleDateFormat("HH:mm", Locale.US).format(Date())

private fun plusDays(n: Int): String {
    val c = java.util.Calendar.getInstance()
    c.add(java.util.Calendar.DAY_OF_MONTH, n)
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
}

private fun stageIcon(stage: Int): ImageVector = when (stage) {
    1 -> Icons.Default.Email
    2 -> Icons.Default.ThumbUp
    3 -> Icons.Default.Build
    4 -> Icons.Default.Check
    else -> Icons.Default.Search
}

private fun visitIcon(kind: Int): ImageVector = when (kind) {
    1 -> Icons.Default.Build
    2 -> Icons.Default.Refresh
    3 -> Icons.Default.Settings
    else -> Icons.Default.Search
}

@Composable
private fun Screen(content: @Composable BoxScope.() -> Unit) {
    val c = LocalAppColors.current
    Box(Modifier.fillMaxSize().background(c.bg), content = content)
}

@Composable
private fun TopBar(backLabel: String?, actions: Actions) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (backLabel != null) {
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).clickable { actions.back() }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = L.t("back"), tint = c.accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(4.dp))
                Text(backLabel, color = c.accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Text(
                SimpleDateFormat("EEEE, d MMMM", Locale(L.lang)).format(Date()),
                color = c.mut, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onClick = actions.openMenu) {
            Icon(Icons.Default.Menu, contentDescription = L.t("menu"), tint = c.ink)
        }
    }
}

/* ---------------------------------------------------------------- Главная */

@Composable
fun HomeScreen(rev: Int, actions: Actions) {
    val c = LocalAppColors.current
    val list = Store.sorted()
    val t = today()
    var waiting = 0
    var active = 0
    val due = mutableListOf<Pair<Project, Work>>()
    Store.db.p.forEach { p ->
        var a = false
        p.works.forEach { w ->
            if (w.s == 2) {
                waiting++
                if (w.due.isNotBlank() && w.due <= t) due.add(p to w)
            }
            if (w.s == 1) a = true
        }
        if (a) active++
    }

    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 110.dp)
        ) {
            TopBar(null, actions)
            Text(L.t("projects"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.ink)

            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat(Store.db.p.size, L.t("total"), Modifier.weight(1f))
                Stat(active, L.t("in_work"), Modifier.weight(1f))
                Stat(waiting, L.t("waiting"), Modifier.weight(1f))
            }

            val agenda = Store.agenda().filter { it.second.date <= plusDays(14) }
            if (agenda.isNotEmpty()) {
                SectionLabel(L.t("visits"))
                GroupCard {
                    agenda.take(6).forEachIndexed { i, (p, v) ->
                        if (i > 0) Divider1()
                        VisitRow(p, v) { actions.openVisit(p.id, v.id) }
                    }
                }
            }

            if (due.isNotEmpty()) {
                SectionLabel(L.t("can_today"))
                GroupCard {
                    due.forEachIndexed { i, (p, w) ->
                        if (i > 0) Divider1()
                        AppRow(
                            title = w.n,
                            sub = p.title,
                            leading = { IconChip(Icons.Default.Refresh, c.active) },
                            onClick = { actions.openWork(p.id, w.id) },
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(L.t("all_projects"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.mut, modifier = Modifier.weight(1f).padding(start = 4.dp))
                if (Store.db.p.isNotEmpty()) {
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    ToneDropdown(
                        options = listOf(L.t("by_date"), L.t("by_first"), L.t("by_last"), L.t("by_city")),
                        selected = Store.sort,
                        tone = Tone(c.ink, c.surface),
                        modifier = Modifier.width(160.dp),
                    ) { Store.setSort(ctx, it) }
                }
            }

            if (list.isEmpty()) {
                EmptyBox(L.t("no_projects"))
            } else {
                GroupCard {
                    list.forEachIndexed { i, p ->
                        if (i > 0) Divider1()
                        val w = p.works.firstOrNull { it.s == 2 }
                        AppRow(
                            title = p.title,
                            sub = p.place,
                            sub2 = when {
                                w != null -> "${L.t("st2")}: ${reasonName(w.r)}"
                                p.works.isEmpty() -> L.t("no_works")
                                else -> "${L.t("done")} ${p.done} ${L.t("of")} ${p.works.size}"
                            },
                            leading = { IconChip(stageIcon(p.stage), c.stage(p.stage), 44) },
                            trailing = { Pill(stageName(p.stage), c.stage(p.stage)) },
                            onClick = { actions.openProject(p.id) },
                        )
                    }
                }
            }
        }

        Box(
            Modifier.align(Alignment.BottomEnd).padding(20.dp)
                .size(60.dp).clip(RoundedCornerShape(20.dp)).background(c.accent)
                .clickable { actions.newProject() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Add, contentDescription = L.t("new_project"), tint = c.onAccent, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun SectionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val c = LocalAppColors.current
    val fg = if (selected) c.onAccent else c.accent
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(if (selected) c.accent else c.surface)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            label, fontSize = 11.sp,
            color = if (selected) c.onAccent else c.mut,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ContactButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(c.surface).clickable { onClick() }
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = c.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = c.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun dayLabel(date: String): String = when (date) {
    today() -> L.t("today")
    plusDays(1) -> L.t("tomorrow")
    else -> if (date < today()) L.t("overdue") else shortDate(date)
}

@Composable
fun VisitRow(p: Project, v: Visit, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val tone = if (v.date < today()) c.blocked else if (v.date == today()) c.active else c.accentTone
    AppRow(
        title = p.title,
        sub = listOf(visitKind(v.kind), v.time).filter { it.isNotBlank() }.joinToString(", "),
        sub2 = p.place,
        leading = { IconChip(visitIcon(v.kind), tone) },
        trailing = { Pill(dayLabel(v.date), tone) },
        onClick = onClick,
    )
}

/* -------------------------------------------------------------- Календарь */

@Composable
fun CalendarScreen(rev: Int, actions: Actions) {
    val c = LocalAppColors.current
    val all = Store.agenda()
    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp)
        ) {
            TopBar(L.t("projects"), actions)
            Text(L.t("calendar"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.ink)

            val groups = listOf(
                L.t("overdue") to all.filter { it.second.date < today() },
                L.t("today") to all.filter { it.second.date == today() },
                L.t("tomorrow") to all.filter { it.second.date == plusDays(1) },
                L.t("upcoming") to all.filter { it.second.date > plusDays(1) },
            )
            var shown = 0
            groups.forEach { (title, items) ->
                if (items.isNotEmpty()) {
                    shown += items.size
                    SectionLabel(title)
                    GroupCard {
                        items.forEachIndexed { i, (p, v) ->
                            if (i > 0) Divider1()
                            VisitRow(p, v) { actions.openVisit(p.id, v.id) }
                        }
                    }
                }
            }
            if (shown == 0) {
                Spacer(Modifier.height(18.dp))
                EmptyBox(L.t("no_visits"))
            }
        }
    }
}

@Composable
private fun Stat(value: Int, label: String, modifier: Modifier) {
    val c = LocalAppColors.current
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(c.surface).padding(12.dp)
    ) {
        Text("$value", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.ink)
        Text(label, fontSize = 12.sp, color = c.mut, maxLines = 1)
    }
}

/* ------------------------------------------------------------ Новый проект */

@Composable
fun NewProjectScreen(actions: Actions, onCreate: (Project) -> Unit) {
    val c = LocalAppColors.current
    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp)
        ) {
            TopBar(L.t("projects"), actions)
            Text(L.t("new_project"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Spacer(Modifier.height(16.dp))
            GhostButton(L.t("choose_contact"), Modifier.fillMaxWidth()) { actions.pickContact() }
            Spacer(Modifier.height(14.dp))
            Field(L.t("first_name"), NewForm.fn) { NewForm.fn = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("last_name"), NewForm.ln) { NewForm.ln = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("phone"), NewForm.phone) { NewForm.phone = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("email"), NewForm.email) { NewForm.email = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("city"), NewForm.city) { NewForm.city = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("address"), NewForm.addr) { NewForm.addr = it }
            Spacer(Modifier.height(14.dp))
            Text(L.t("works_inside"), fontSize = 13.sp, color = c.mut, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(L.t("cancel"), Modifier.weight(1f)) { actions.back() }
                PrimaryButton(L.t("create"), Modifier.weight(1f)) {
                    if (NewForm.fn.isBlank() && NewForm.ln.isBlank()) {
                        actions.toast(L.t("enter_name"))
                    } else {
                        val p = Project()
                        NewForm.into(p)
                        p.visits.add(Visit(date = today(), time = nowTime(), kind = 0, done = true))
                        Store.db.p.add(0, p)
                        Store.log(p, L.t("project_created"))
                        Store.log(p, "${L.t("ev_visit")}: ${visitKind(0)}")
                        Store.save()
                        NewForm.clear()
                        onCreate(p)
                    }
                }
            }
        }
    }
}

@Composable
fun EditProjectScreen(project: Project, actions: Actions) {
    val c = LocalAppColors.current
    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp)
        ) {
            TopBar(project.title, actions)
            Text(L.t("edit_client"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Spacer(Modifier.height(16.dp))
            GhostButton(L.t("choose_contact"), Modifier.fillMaxWidth()) { actions.pickContact() }
            Spacer(Modifier.height(14.dp))
            Field(L.t("first_name"), NewForm.fn) { NewForm.fn = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("last_name"), NewForm.ln) { NewForm.ln = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("phone"), NewForm.phone) { NewForm.phone = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("email"), NewForm.email) { NewForm.email = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("city"), NewForm.city) { NewForm.city = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("address"), NewForm.addr) { NewForm.addr = it }
            Spacer(Modifier.height(10.dp))
            Field(L.t("equipment"), NewForm.model) { NewForm.model = it }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(L.t("cancel"), Modifier.weight(1f)) { actions.back() }
                PrimaryButton(L.t("save"), Modifier.weight(1f)) {
                    if (NewForm.fn.isBlank() && NewForm.ln.isBlank()) {
                        actions.toast(L.t("enter_name"))
                    } else {
                        NewForm.into(project)
                        Store.save()
                        actions.back()
                    }
                }
            }
        }
    }
}

/* ----------------------------------------------------------------- Проект */

@Composable
fun ProjectScreen(project: Project, rev: Int, tab: Int, onTab: (Int) -> Unit, actions: Actions) {
    val c = LocalAppColors.current
    var confirmDelete by remember { mutableStateOf(false) }
    var newWork by remember { mutableStateOf("") }
    var newWorkStatus by remember { mutableStateOf(0) }
    var matName by remember { mutableStateOf("") }
    var matQty by remember { mutableStateOf("") }
    var askInstall by remember { mutableStateOf(false) }

    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp)
        ) {
            TopBar(L.t("projects"), actions)

            GroupCard {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Gauge(project.percent, 104)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                project.title,
                                fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.ink,
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(6.dp))
                            Box(
                                Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                                    .background(c.idle.bg)
                                    .clickable { actions.editProject(project.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Default.Create, contentDescription = L.t("edit"),
                                    tint = c.idle.fg, modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        if (project.place.isNotBlank()) Text(project.place, fontSize = 13.sp, color = c.mut)
                        if (project.model.isNotBlank()) Text(project.model, fontSize = 13.sp, color = c.mut)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ContactButton(Icons.Default.Phone, L.t("call"), Modifier.weight(1f)) { actions.dial(project) }
                ContactButton(Icons.Default.Send, L.t("whatsapp"), Modifier.weight(1f)) { actions.whatsapp(project) }
                ContactButton(Icons.Default.Email, L.t("email"), Modifier.weight(1f)) { actions.mail(project) }
                ContactButton(Icons.Default.LocationOn, L.t("waze"), Modifier.weight(1f)) { actions.waze(project) }
            }

            SectionLabel(L.t("stage"))
            ToneDropdown(
                options = (0..4).map { stageName(it) },
                selected = project.stage,
                tone = c.stage(project.stage),
                big = true,
            ) { st ->
                project.stage = st
                Store.log(project, "${L.t("ev_stage")}: ${stageName(st)}")
                Store.save()
                if (st == 2 && project.visits.none { !it.done && it.kind == 1 }) askInstall = true
            }

            VisitsBlock(project, actions)

            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionButton(Icons.Default.List, L.t("works"), tab == 0, Modifier.weight(1f)) { onTab(0) }
                SectionButton(Icons.Default.ShoppingCart, L.t("materials"), tab == 1, Modifier.weight(1f)) { onTab(1) }
                SectionButton(Icons.Default.Email, L.t("documents"), tab == 2, Modifier.weight(1f)) { onTab(2) }
                SectionButton(Icons.Default.Info, L.t("log"), tab == 3, Modifier.weight(1f)) { onTab(3) }
            }

            when (tab) {
                1 -> MaterialsTab(project, rev, matName, matQty, { matName = it }, { matQty = it }, actions)
                2 -> DrawingsTab(project, rev, actions)
                3 -> LogTab(project, rev)
                else -> {
                    if (project.works.isEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        EmptyBox(L.t("add_first_work"))
                    } else {
                        SectionLabel(L.t("works"))
                        GroupCard {
                            project.works.forEachIndexed { i, w ->
                                if (i > 0) Divider1()
                                val tone = c.status(w.s)
                                AppRow(
                                    title = w.n,
                                    sub = if (w.s == 2) {
                                        "${L.t("st2")}: ${reasonName(w.r)}" +
                                            if (w.due.isNotBlank()) ", ${L.t("until")} ${shortDate(w.due)}" else ""
                                    } else statusName(w.s),
                                    sub2 = "${L.t("photos")} ${w.ph.size}" +
                                        if (w.mat.isNotEmpty()) ", ${L.t("materials")} ${w.mat.count { it.s >= 2 }} ${L.t("of")} ${w.mat.size}" else "",
                                    leading = { IconChip(statusIcon(w.s), tone) },
                                    trailing = { Pill(statusName(w.s), tone) },
                                    onClick = { actions.openWork(project.id, w.id) },
                                )
                            }
                        }
                    }

                    SectionLabel(L.t("add_work"))
                    GroupCard {
                        Column(Modifier.padding(14.dp)) {
                            Field(L.t("new_work"), newWork) { newWork = it }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ToneDropdown(
                                    options = (0..3).map { statusName(it) },
                                    selected = newWorkStatus,
                                    tone = c.status(newWorkStatus),
                                    modifier = Modifier.weight(1f),
                                    big = true,
                                ) { newWorkStatus = it }
                                PrimaryButton(L.t("add")) {
                                    val n = newWork.trim()
                                    if (n.isEmpty()) {
                                        actions.toast(L.t("enter_work"))
                                    } else {
                                        project.works.add(Work(n = n, s = newWorkStatus))
                                        Store.log(project, "${L.t("ev_work_added")}: $n")
                                        Store.save()
                                        newWork = ""
                                        newWorkStatus = 0
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))
                    GhostButton(
                        if (confirmDelete) L.t("del_project_q") else L.t("del_project"),
                        Modifier.fillMaxWidth(), danger = true,
                    ) {
                        if (!confirmDelete) confirmDelete = true
                        else {
                            Store.deleteProject(project)
                            actions.back()
                        }
                    }
                }
            }
        }

        if (askInstall) {
            AlertDialog(
                onDismissRequest = { askInstall = false },
                title = { Text(L.t("ask_install_date")) },
                confirmButton = {
                    TextButton(onClick = {
                        askInstall = false
                        actions.pickDate(plusDays(1)) { d ->
                            project.visits.add(Visit(date = d, time = "09:00", kind = 1))
                            Store.log(project, "${L.t("ev_visit")}: ${visitKind(1)} — $d")
                            Store.save()
                        }
                    }) { Text(L.t("yes")) }
                },
                dismissButton = {
                    TextButton(onClick = { askInstall = false }) { Text(L.t("no")) }
                },
                containerColor = c.surface,
                titleContentColor = c.ink,
                textContentColor = c.ink,
            )
        }
    }
}

/* ------------------------------------------------------------------ Визиты */

@Composable
private fun VisitsBlock(project: Project, actions: Actions) {
    val c = LocalAppColors.current
    SectionLabel(L.t("visits"))
    GroupCard {
        project.visits.sortedBy { it.date + it.time }.forEachIndexed { i, v ->
            if (i > 0) Divider1()
            val tone = if (v.done) c.done else if (v.date < today()) c.blocked else c.accentTone
            AppRow(
                title = visitKind(v.kind),
                sub = listOf(v.date, v.time).filter { it.isNotBlank() }.joinToString(", "),
                sub2 = if (v.done) L.t("visit_done") else null,
                leading = { IconChip(visitIcon(v.kind), tone) },
                trailing = {
                    if (v.ph.isNotEmpty()) Pill("${L.t("photos")} ${v.ph.size}", c.idle)
                },
                onClick = { actions.openVisit(project.id, v.id) },
            )
        }
        if (project.visits.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(L.t("no_visits"), color = c.mut, fontSize = 14.sp)
            }
        }
        Divider1()
        AppRow(
            title = L.t("add_visit"),
            leading = { IconChip(Icons.Default.Add, c.accentTone) },
            onClick = {
                actions.pickDate(plusDays(1)) { d ->
                    val v = Visit(date = d, time = "09:00", kind = if (project.stage >= 2) 1 else 0)
                    project.visits.add(v)
                    Store.log(project, "${L.t("ev_visit")}: ${visitKind(v.kind)} — $d")
                    Store.save()
                }
            },
        )
    }
}

@Composable
fun VisitScreen(project: Project, visit: Visit, rev: Int, actions: Actions) {
    val c = LocalAppColors.current
    var confirmDelete by remember { mutableStateOf(false) }
    var askNext by remember { mutableStateOf(false) }
    var note by remember(visit.id) { mutableStateOf(visit.note) }

    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp)
        ) {
            TopBar(project.title, actions)
            Text(visitKind(visit.kind), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.ink)
            if (project.place.isNotBlank()) {
                Text(project.place, fontSize = 13.sp, color = c.mut, modifier = Modifier.padding(top = 4.dp))
            }

            SectionLabel(L.t("visit_kind"))
            ToneDropdown(
                options = (0..3).map { visitKind(it) },
                selected = visit.kind,
                tone = c.accentTone,
                big = true,
            ) { visit.kind = it; Store.save() }

            SectionLabel(L.t("date"))
            GroupCard {
                AppRow(
                    title = visit.date.ifBlank { "—" },
                    leading = { IconChip(Icons.Default.DateRange, c.idle) },
                    onClick = { actions.pickDate(visit.date.ifBlank { today() }) { visit.date = it; Store.save() } },
                )
                Divider1()
                AppRow(
                    title = visit.time.ifBlank { "—" },
                    sub = L.t("time"),
                    leading = { IconChip(Icons.Default.Refresh, c.idle) },
                    onClick = { actions.pickTime(visit.time.ifBlank { "09:00" }) { visit.time = it; Store.save() } },
                )
                Divider1()
                AppRow(
                    title = L.t("to_phone_calendar"),
                    leading = { IconChip(Icons.Default.Send, c.accentTone) },
                    onClick = { actions.toPhoneCalendar(project, visit) },
                )
            }

            SectionLabel(L.t("visit_done"))
            GroupCard {
                AppRow(
                    title = if (visit.done) L.t("visit_done") else L.t("no"),
                    leading = {
                        IconChip(
                            if (visit.done) Icons.Default.Check else Icons.Default.List,
                            if (visit.done) c.done else c.idle,
                        )
                    },
                    onClick = {
                        visit.done = !visit.done
                        Store.save()
                        if (visit.done && project.works.any { it.s != 3 }) askNext = true
                    },
                )
            }

            SectionLabel(L.t("photos_of_visit"))
            GroupCard {
                AppRow(
                    title = L.t("photos"),
                    sub = (0..2).joinToString(", ") { "${tagName(it)} ${visit.ph.count { p -> p.tg == it }}" },
                    leading = { IconChip(Icons.Default.Edit, c.accentTone) },
                    onClick = { actions.openPhotos(project.id, visit.id, true) },
                )
            }

            SectionLabel(L.t("notes"))
            Field(L.t("notes_hint"), note, singleLine = false, minLines = 3) {
                note = it
                visit.note = it
                Store.save()
            }

            Spacer(Modifier.height(28.dp))
            GhostButton(
                if (confirmDelete) L.t("del_visit_q") else L.t("delete"),
                Modifier.fillMaxWidth(), danger = true,
            ) {
                if (!confirmDelete) confirmDelete = true
                else {
                    visit.ph.forEach { Store.photoFile(it).delete() }
                    project.visits.remove(visit)
                    Store.save()
                    actions.back()
                }
            }
        }

        if (askNext) {
            AlertDialog(
                onDismissRequest = { askNext = false },
                title = { Text(L.t("ask_next_visit")) },
                confirmButton = {
                    TextButton(onClick = {
                        askNext = false
                        actions.pickDate(plusDays(1)) { d ->
                            project.visits.add(Visit(date = d, time = "09:00", kind = 2))
                            Store.log(project, "${L.t("ev_visit")}: ${visitKind(2)} — $d")
                            Store.save()
                        }
                    }) { Text(L.t("yes")) }
                },
                dismissButton = { TextButton(onClick = { askNext = false }) { Text(L.t("no")) } },
                containerColor = c.surface,
                titleContentColor = c.ink,
                textContentColor = c.ink,
            )
        }
    }
}

@Composable
private fun MarkChip(text: String, on: Boolean, tone: Tone, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (on) tone.bg else Color.Transparent)
            .clickable { onClick() }
            .defaultMinSize(minHeight = 40.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(18.dp).clip(RoundedCornerShape(6.dp))
                .background(if (on) tone.fg else c.idle.bg),
            contentAlignment = Alignment.Center,
        ) {
            if (on) Icon(Icons.Default.Check, contentDescription = null, tint = c.surface, modifier = Modifier.size(13.dp))
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (on) tone.fg else c.mut,
            maxLines = 1,
        )
    }
}

@Composable
private fun MaterialRow(m: Mat, onChange: (Int) -> Unit, onDelete: () -> Unit) {
    val c = LocalAppColors.current
    val delivered = m.s >= 2
    val used = m.s == 3
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (used) c.done.bg else if (delivered) c.accentTone.bg else c.idle.bg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.ShoppingCart, contentDescription = null,
                    tint = if (used) c.done.fg else if (delivered) c.accentTone.fg else c.idle.fg,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    m.n, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    color = if (used) c.mut else c.ink,
                )
                Text("× ${m.q}", fontSize = 13.sp, color = c.mut)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Close, contentDescription = L.t("del_material"), tint = c.mut, modifier = Modifier.size(18.dp))
            }
        }
        Row(Modifier.padding(start = 50.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MarkChip(L.t("delivered"), delivered, c.accentTone) { onChange(if (delivered) 0 else 2) }
            MarkChip(L.t("used"), used, c.done) { onChange(if (used) 2 else 3) }
        }
    }
}

@Composable
private fun MaterialsTab(
    project: Project,
    rev: Int,
    name: String,
    qty: String,
    onName: (String) -> Unit,
    onQty: (String) -> Unit,
    actions: Actions,
) {
    val withMat = project.works.filter { it.mat.isNotEmpty() }
    val left = project.mat.count { it.s < 2 } + withMat.sumOf { w -> w.mat.count { it.s < 2 } }
    val total = project.mat.size + withMat.sumOf { it.mat.size }

    SectionLabel(L.t("proj_materials"))
    GroupCard {
        Column(Modifier.padding(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(L.t("what_bring"), name, Modifier.weight(2f)) { onName(it) }
                Field(L.t("qty"), qty, Modifier.weight(1f)) { onQty(it) }
            }
            Spacer(Modifier.height(10.dp))
            PrimaryButton(L.t("add_material"), Modifier.fillMaxWidth()) {
                val n = name.trim()
                if (n.isEmpty()) {
                    actions.toast(L.t("enter_material"))
                } else {
                    project.mat.add(Mat(n = n, q = qty.trim().ifBlank { "1" }))
                    Store.log(project, "${L.t("ev_material")}: $n")
                    Store.save()
                    onName(""); onQty("")
                }
            }
        }
    }

    if (total > 0) SectionLabel("${L.t("left_deliver")}: $left")

    if (project.mat.isNotEmpty()) {
        SectionLabel(L.t("general_materials"))
        GroupCard {
            project.mat.toList().forEachIndexed { i, m ->
                if (i > 0) Divider1()
                MaterialRow(m, { m.s = it; Store.save() }, { project.mat.remove(m); Store.save() })
            }
        }
    }

    withMat.forEach { w ->
        SectionLabel(w.n)
        GroupCard {
            w.mat.toList().forEachIndexed { i, m ->
                if (i > 0) Divider1()
                MaterialRow(m, { m.s = it; Store.save() }, { w.mat.remove(m); Store.save() })
            }
        }
    }

    if (total == 0) {
        Spacer(Modifier.height(14.dp))
        EmptyBox(L.t("no_materials"))
    }
}

@Composable
private fun DrawingsTab(project: Project, rev: Int, actions: Actions) {
    val c = LocalAppColors.current
    var toDelete by remember { mutableStateOf<Draw?>(null) }
    SectionLabel(L.t("documents"))
    GhostButton(L.t("add_document"), Modifier.fillMaxWidth()) { actions.pickPdf() }
    Spacer(Modifier.height(12.dp))
    if (project.draws.isEmpty()) {
        EmptyBox(L.t("no_documents"))
    } else {
        GroupCard {
            project.draws.toList().forEachIndexed { i, d ->
                if (i > 0) Divider1()
                AppRow(
                    title = d.name,
                    sub = docKind(d.kind),
                    leading = { IconChip(Icons.Default.Email, if (d.kind == 2) c.done else c.accentTone) },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ToneDropdown(
                                options = (0..5).map { docKind(it) },
                                selected = d.kind,
                                tone = if (d.kind == 2) c.done else c.idle,
                                modifier = Modifier.width(150.dp),
                            ) { d.kind = it; Store.save() }
                            IconButton(onClick = { toDelete = d }) {
                                Icon(Icons.Default.Close, contentDescription = L.t("delete"), tint = c.mut, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    onClick = { actions.openDoc(d) },
                )
            }
        }
    }

    val target = toDelete
    if (target != null) {
        ConfirmDialog(L.t("del_file_q"), target.name, { toDelete = null }) {
            Store.docFile(target).delete()
            project.draws.remove(target)
            Store.save()
            toDelete = null
        }
    }
}

@Composable
private fun LogTab(project: Project, rev: Int) {
    val c = LocalAppColors.current
    if (project.log.isEmpty()) {
        Spacer(Modifier.height(18.dp))
        EmptyBox(L.t("log_empty"))
        return
    }
    SectionLabel(L.t("log"))
    val fmt = SimpleDateFormat("d MMM, HH:mm", Locale(L.lang))
    GroupCard {
        project.log.forEachIndexed { i, n ->
            if (i > 0) Divider1()
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text(fmt.format(Date(n.t)), fontSize = 12.sp, color = c.mut, fontWeight = FontWeight.Medium)
                Text(n.x, fontSize = 14.sp, color = c.ink)
            }
        }
    }
}

/* ------------------------------------------------------------------ Работа */

@Composable
fun WorkScreen(project: Project, work: Work, rev: Int, actions: Actions) {
    val c = LocalAppColors.current
    var confirmDelete by remember { mutableStateOf(false) }
    var matName by remember { mutableStateOf("") }
    var matQty by remember { mutableStateOf("") }
    var note by remember(work.id) { mutableStateOf(work.note) }
    var askMaterials by remember { mutableStateOf(false) }

    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp)
        ) {
            TopBar(project.title, actions)
            Text(work.n, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.ink)
            if (project.place.isNotBlank()) {
                Text(project.place, fontSize = 13.sp, color = c.mut, modifier = Modifier.padding(top = 4.dp))
            }

            SectionLabel(L.t("status"))
            ToneDropdown(
                options = (0..3).map { statusName(it) },
                selected = work.s,
                tone = c.status(work.s),
                big = true,
            ) {
                work.s = it
                Store.log(project, "${work.n}: ${statusName(it)}")
                Store.save()
                actions.dueChanged(project, work)
                if (work.mat.isNotEmpty()) askMaterials = true
            }

            if (work.s == 2) {
                SectionLabel(L.t("why_waiting"))
                GroupCard {
                    Column(Modifier.padding(14.dp)) {
                        ToneDropdown(
                            options = (0..5).map { reasonName(it) },
                            selected = work.r,
                            tone = c.blocked,
                            big = true,
                            placeholder = L.t("choose_reason"),
                        ) {
                            work.r = it
                            Store.log(project, "${work.n}: ${L.t("st2")} — ${reasonName(it)}")
                            Store.save()
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(L.t("when_continue"), fontSize = 13.sp, color = c.mut)
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(c.idle.bg)
                                .clickable {
                                    actions.pickDate(work.due) {
                                        work.due = it
                                        Store.save()
                                        actions.dueChanged(project, work)
                                    }
                                }
                                .defaultMinSize(minHeight = 50.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                work.due.ifBlank { "—" },
                                color = c.idle.fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.Default.DateRange, contentDescription = null, tint = c.idle.fg, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            SectionLabel(L.t("work_materials"))
            if (work.mat.isNotEmpty()) {
                GroupCard {
                    work.mat.toList().forEachIndexed { i, m ->
                        if (i > 0) Divider1()
                        MaterialRow(m, { m.s = it; Store.save() }, { work.mat.remove(m); Store.save() })
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            GroupCard {
                Column(Modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(L.t("what_bring"), matName, Modifier.weight(2f)) { matName = it }
                        Field(L.t("qty"), matQty, Modifier.weight(1f)) { matQty = it }
                    }
                    Spacer(Modifier.height(10.dp))
                    PrimaryButton(L.t("add_material"), Modifier.fillMaxWidth()) {
                        val n = matName.trim()
                        if (n.isEmpty()) {
                            actions.toast(L.t("enter_material"))
                        } else {
                            work.mat.add(Mat(n = n, q = matQty.trim().ifBlank { "1" }))
                            Store.log(project, "${work.n}: ${L.t("ev_material")} — $n")
                            Store.save()
                            matName = ""; matQty = ""
                        }
                    }
                }
            }

            SectionLabel(L.t("photos"))
            GroupCard {
                AppRow(
                    title = L.t("photos"),
                    sub = (0..2).joinToString(", ") { "${tagName(it)} ${work.ph.count { p -> p.tg == it }}" },
                    leading = { IconChip(Icons.Default.Edit, c.accentTone) },
                    onClick = { actions.openPhotos(project.id, work.id, false) },
                )
            }

            SectionLabel(L.t("notes"))
            Field(L.t("notes_hint"), note, singleLine = false, minLines = 4) {
                note = it
                work.note = it
                Store.save()
            }

            Spacer(Modifier.height(28.dp))
            GhostButton(
                if (confirmDelete) L.t("del_work_q") else L.t("del_work"),
                Modifier.fillMaxWidth(), danger = true,
            ) {
                if (!confirmDelete) confirmDelete = true
                else {
                    Store.log(project, "${L.t("ev_work_deleted")}: ${work.n}")
                    Store.deleteWork(project, work)
                    actions.back()
                }
            }
        }

        if (askMaterials) {
            val toDeliver = work.mat.count { it.s < 2 }
            val notUsed = work.mat.count { it.s < 3 }
            AlertDialog(
                onDismissRequest = { askMaterials = false },
                title = { Text(L.t("check_materials")) },
                text = {
                    Text("${L.t("to_deliver")}: $toDeliver\n${L.t("not_used")}: $notUsed")
                },
                confirmButton = {
                    TextButton(onClick = { askMaterials = false }) { Text(L.t("ok")) }
                },
                containerColor = c.surface,
                titleContentColor = c.ink,
                textContentColor = c.ink,
            )
        }
    }
}

/* -------------------------------------------------------------- Фотографии */

@Composable
fun PhotosScreen(project: Project, owner: String, photos: MutableList<Photo>, rev: Int, actions: Actions) {
    val c = LocalAppColors.current
    var preview by remember { mutableStateOf<Photo?>(null) }
    var confirmPhoto by remember { mutableStateOf(false) }

    Screen {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 40.dp)
        ) {
            TopBar(owner, actions)
            Text(L.t("photos"), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Text(project.title, fontSize = 13.sp, color = c.mut, modifier = Modifier.padding(top = 4.dp))

            (0..2).forEach { tag ->
                val tone = when (tag) {
                    1 -> c.active
                    2 -> c.done
                    else -> c.accentTone
                }
                val shots = photos.filter { it.tg == tag }
                if (tag > 0) {
                    Spacer(Modifier.height(20.dp))
                    Divider1()
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(tone.fg))
                    Spacer(Modifier.width(10.dp))
                    Text(tagName(tag), fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = tone.fg, modifier = Modifier.weight(1f))
                    Text(
                        "${shots.size}",
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(tone.bg).padding(horizontal = 12.dp, vertical = 3.dp),
                        color = tone.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(10.dp))
                    SquareButton(Icons.Default.Add, L.t("camera")) { actions.takePhoto(tag) }
                    Spacer(Modifier.width(8.dp))
                    SquareButton(Icons.Default.List, L.t("gallery")) { actions.pickPhotos(tag) }
                }
                if (shots.isEmpty()) {
                    EmptyBox(L.t("add_first_photo"))
                } else {
                    PhotoGrid(shots) { preview = it }
                }
            }
        }

        val shown = preview
        if (shown != null) {
            Box(Modifier.fillMaxSize().background(Color(0xFF07090C))) {
                Column(Modifier.fillMaxSize().padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        IconButton(onClick = { preview = null }) {
                            Icon(Icons.Default.Close, contentDescription = L.t("close"), tint = Color.White)
                        }
                    }
                    val bmp = remember(shown.id) { loadBitmap(Store.photoFile(shown), 1600) }
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (bmp != null) {
                            Image(bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                        }
                    }
                    GhostButton(L.t("delete"), Modifier.fillMaxWidth(), danger = true) {
                        confirmPhoto = true
                    }
                }
            }
            if (confirmPhoto) {
                ConfirmDialog(L.t("del_photo_q"), L.t("del_undone"), { confirmPhoto = false }) {
                    Store.photoFile(shown).delete()
                    photos.remove(shown)
                    Store.save()
                    confirmPhoto = false
                    preview = null
                }
            }
        }
    }
}

@Composable
private fun SquareButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    val c = LocalAppColors.current
    Box(
        Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)).background(c.surface).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = c.ink, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PhotoGrid(shots: List<Photo>, onOpen: (Photo) -> Unit) {
    shots.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { p ->
                val bmp = remember(p.id) { loadBitmap(Store.photoFile(p), 400) }
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(13.dp))
                        .background(LocalAppColors.current.idle.bg)
                        .clickable { onOpen(p) },
                ) {
                    if (bmp != null) {
                        Image(bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/* -------------------------------------------------------------------- Меню */

@Composable
fun LanguageMenu(onClose: () -> Unit, onCalendar: () -> Unit, onPick: (String) -> Unit) {
    val c = LocalAppColors.current
    Box(Modifier.fillMaxSize().background(Color(0x80070C12)).clickable { onClose() }) {
        Column(
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(300.dp)
                .background(c.bg).clickable(enabled = false) { }.padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(L.t("menu"), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = c.ink, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = L.t("close"), tint = c.ink)
                }
            }
            GroupCard {
                AppRow(
                    title = L.t("calendar"),
                    leading = { IconChip(Icons.Default.DateRange, c.accentTone) },
                    onClick = onCalendar,
                )
            }
            SectionLabel(L.t("language"))
            GroupCard {
                L.codes.forEachIndexed { i, code ->
                    if (i > 0) Divider1()
                    AppRow(
                        title = L.names[i],
                        leading = null,
                        trailing = {
                            if (L.lang == code) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(20.dp))
                            }
                        },
                        onClick = { onPick(code) },
                    )
                }
            }
        }
    }
}
