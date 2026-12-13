package com.montazh.app.ui

import androidx.compose.ui.text.style.TextOverflow
import com.montazh.app.StripeCard
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.montazh.app.ToneDropdown
import com.montazh.app.data.left
import com.montazh.app.data.name
import com.montazh.app.data.Appointment
import com.montazh.app.data.Client
import com.montazh.app.data.Logic
import com.montazh.app.data.Project
import com.montazh.app.data.Repo
import com.montazh.app.data.Deletes
import com.montazh.app.data.TaskItem
import com.montazh.app.data.now
import com.montazh.app.objTypeName
import com.montazh.app.statusName

/* ------------------------------------------------------------- помощники */

fun projectAddress(p: Project): String =
    Logic.address(p.city, p.street, p.house, p.apt, L.t("apt_short"))

/** Как назвать проект в списке: название, иначе адрес с квартирой. */
fun projectLabel(p: Project): String = p.title.ifBlank { projectAddress(p) }.ifBlank { "—" }

fun statusIcon(s: Int): ImageVector = when (s) {
    1 -> Icons.Default.Build
    2 -> Icons.Default.Check
    else -> Icons.Default.PlayArrow
}

/** Ближайший запланированный выезд: одно правило для списка проектов и карточки объекта. */
fun nextAppointment(list: List<Appointment>, today: String = today(), now: String = nowTime()): Appointment? =
    list.filter { it.status == 0 && com.montazh.app.data.Logic.isAhead(it.date, it.start, today, now) }
        .minByOrNull { it.date + " " + it.start.ifBlank { "00:00" } }

fun whenLabel(a: Appointment): String =
    listOf(fmtDate(a.date, weekday = true), a.start).filter { it.isNotBlank() }.joinToString(", ")

/* ------------------------------------------------------------- список */

@Composable
fun ProjectsScreen(onMenu: () -> Unit) {
    val c = LocalAppColors.current
    val projects by watch(Unit, null) { Repo.dao.projects() }
    val clients by watch(Unit, emptyList()) { Repo.dao.clients() }
    val appointments by watch(Unit, emptyList()) { Repo.dao.appointments() }
    var q by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(0) }
    var showAddr by remember { mutableStateOf(false) }
    var fCity by remember { mutableStateOf("") }
    var fStreet by remember { mutableStateOf("") }
    var fHouse by remember { mutableStateOf("") }
    var fApt by remember { mutableStateOf("") }

    Page(
        title = L.t("projects"),
        onMenu = onMenu,
        bottomPad = 110,
        overlay = {
            Fab(L.t("new_project"), { Nav.go(Screen.NewProject()) }, Modifier.align(Alignment.BottomEnd))
        },
    ) {
        Spacer(Modifier.height(14.dp))
        SearchField(q, L.t("search_projects")) { q = it }
        Spacer(Modifier.height(10.dp))
        ChipRow(
            listOf(L.t("active"), statusName(0), statusName(1), statusName(2)),
            filter,
        ) { filter = it }

        Text(
            if (showAddr) "− " + L.t("filter_address") else "+ " + L.t("filter_address"),
            color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 12.dp, start = 4.dp).clip(RoundedCornerShape(8.dp))
                .clickable { showAddr = !showAddr }.padding(vertical = 6.dp),
        )
        if (showAddr) {
            GroupCard {
                Column(Modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(L.t("city"), fCity, Modifier.weight(1f)) { fCity = it }
                        Field(L.t("street"), fStreet, Modifier.weight(1f)) { fStreet = it }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Field(L.t("house"), fHouse, Modifier.weight(1f)) { fHouse = it }
                        Field(L.t("apt"), fApt, Modifier.weight(1f)) { fApt = it }
                    }
                    if (fCity + fStreet + fHouse + fApt != "") {
                        Spacer(Modifier.height(8.dp))
                        GhostButton(L.t("reset"), Modifier.fillMaxWidth()) {
                            fCity = ""; fStreet = ""; fHouse = ""; fApt = ""
                        }
                    }
                }
            }
        }

        val all = projects ?: return@Page
        val byId = clients.associateBy { it.id }
        fun has(field: String, want: String) = want.isBlank() || field.lowercase().contains(want.trim().lowercase())
        fun eq(field: String, want: String) = want.isBlank() || field.trim().equals(want.trim(), ignoreCase = true)
        val shown = all.filter { p ->
            val cl = byId[p.clientId]
            val statusOk = when (filter) {
                0 -> p.status != 2
                else -> p.status == filter - 1
            }
            statusOk &&
                Logic.matches(q, cl?.first, cl?.last, cl?.phone, p.title, p.city, p.street, p.house, p.apt) &&
                has(p.city, fCity) && has(p.street, fStreet) && eq(p.house, fHouse) && eq(p.apt, fApt)
        }

        Spacer(Modifier.height(12.dp))
        when {
            all.isEmpty() -> EmptyBox(L.t("no_projects"))
            shown.isEmpty() -> EmptyBox(L.t("nothing_found"))
            else -> GroupCard {
                shown.forEachIndexed { i, p ->
                    if (i > 0) Divider1()
                    val next = nextAppointment(appointments.filter { it.projectId == p.id })
                    val cl = byId[p.clientId]
                    AppRow(
                        title = projectLabel(p),
                        sub = listOfNotNull(
                            cl?.name?.takeIf { it.isNotBlank() },
                            projectAddress(p).takeIf { p.title.isNotBlank() && it.isNotBlank() },
                        ).joinToString(" · "),
                        sub2 = next?.let { L.t("next_visit") + ": " + whenLabel(it) },
                        leading = { IconChip(statusIcon(p.status), c.pstatus(p.status)) },
                        trailing = { Pill(statusName(p.status), c.pstatus(p.status)) },
                        onClick = { Nav.go(Screen.ProjectView(p.id)) },
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------- создание и правка */

private class ObjectForm {
    var title by mutableStateOf("")
    var city by mutableStateOf("")
    var street by mutableStateOf("")
    var house by mutableStateOf("")
    var entrance by mutableStateOf("")
    var floor by mutableStateOf("")
    var apt by mutableStateOf("")
    var objType by mutableStateOf(0)
    var rooms by mutableStateOf("")
    var access by mutableStateOf("")

    fun fillFromClient(c: Client) {
        city = c.city; street = c.street; house = c.house; apt = c.apt
    }

    fun fill(p: Project) {
        title = p.title; city = p.city; street = p.street; house = p.house
        entrance = p.entrance; floor = p.floor; apt = p.apt; objType = p.objType
        rooms = p.roomsDeclared?.toString() ?: ""; access = p.access
    }

    val hasAddressOrTitle: Boolean
        get() = title.isNotBlank() || city.isNotBlank() || street.isNotBlank()

    fun into(base: Project): Project = base.copy(
        title = title.trim(), city = city.trim(), street = street.trim(), house = house.trim(),
        entrance = entrance.trim(), floor = floor.trim(), apt = apt.trim(), objType = objType,
        roomsDeclared = rooms.trim().toIntOrNull(), access = access.trim(), updatedAt = now(),
    )
}

@Composable
private fun ObjectFields(f: ObjectForm, expandedInitially: Boolean) {
    val c = LocalAppColors.current
    var more by remember { mutableStateOf(expandedInitially) }
    Field(L.t("city"), f.city) { f.city = it }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Field(L.t("street"), f.street, Modifier.weight(2f)) { f.street = it }
        Field(L.t("house"), f.house, Modifier.weight(1f)) { f.house = it }
    }
    Spacer(Modifier.height(10.dp))
    Field(L.t("apt"), f.apt) { f.apt = it }
    Spacer(Modifier.height(10.dp))
    Field(L.t("project_title"), f.title) { f.title = it }

    Text(
        (if (more) "− " else "+ ") + L.t("more_fields"),
        color = c.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 14.dp, start = 4.dp).clip(RoundedCornerShape(8.dp))
            .clickable { more = !more }.padding(vertical = 6.dp),
    )
    if (more) {
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(L.t("entrance"), f.entrance, Modifier.weight(1f)) { f.entrance = it }
            Field(L.t("floor"), f.floor, Modifier.weight(1f), keyboard = KeyboardType.Number) { f.floor = it }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ToneDropdown(
                options = (0..4).map { objTypeName(it) },
                selected = f.objType,
                tone = c.idle,
                modifier = Modifier.weight(1f),
                big = true,
            ) { f.objType = it }
            Field(L.t("rooms_declared"), f.rooms, Modifier.weight(1f), keyboard = KeyboardType.Number) { f.rooms = it }
        }
        Spacer(Modifier.height(10.dp))
        Field(L.t("access"), f.access, singleLine = false, minLines = 2) { f.access = it }
    }
}

@Composable
fun NewProjectScreen(clientId: String?) {
    val c = LocalAppColors.current
    if (clientId == null) {
        // Шаг 1: выбрать клиента.
        val clients by watch(Unit, emptyList()) { Repo.dao.clients() }
        var q by remember { mutableStateOf("") }
        Page(title = L.t("choose_client"), backLabel = L.t("projects")) {
            Spacer(Modifier.height(14.dp))
            GroupCard {
                AppRow(
                    title = L.t("new_client"),
                    sub = L.t("choose_contact"),
                    leading = { IconChip(Icons.Default.Add, c.accentTone) },
                    onClick = { Nav.replace(Screen.ClientEdit(null, forNewProject = true)) },
                )
            }
            if (clients.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                SearchField(q, L.t("search_clients")) { q = it }
                Spacer(Modifier.height(10.dp))
                val shown = clients.filter { Logic.matches(q, it.first, it.last, it.phone) }
                if (shown.isEmpty()) {
                    EmptyBox(L.t("nothing_found"))
                } else {
                    GroupCard {
                        shown.forEachIndexed { i, cl ->
                            if (i > 0) Divider1()
                            AppRow(
                                title = cl.name.ifBlank { "—" },
                                sub = cl.phone,
                                sub2 = clientAddress(cl),
                                leading = { IconChip(Icons.Default.Person, c.idle) },
                                onClick = { Nav.replace(Screen.NewProject(cl.id)) },
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // Шаг 2: объект.
    val f = remember(clientId) { ObjectForm() }
    var client by remember { mutableStateOf<Client?>(null) }
    LaunchedEffect(clientId) {
        Repo.dao.clientNow(clientId)?.let { cl ->
            client = cl
            f.fillFromClient(cl)
        }
    }
    Page(title = L.t("new_project"), backLabel = L.t("back")) {
        client?.let { cl ->
            Spacer(Modifier.height(10.dp))
            GroupCard {
                AppRow(
                    title = cl.name,
                    sub = cl.phone,
                    leading = { IconChip(Icons.Default.Person, c.accentTone) },
                )
            }
            if (cl.city.isNotBlank() || cl.street.isNotBlank()) {
                Text(L.t("client_address_hint"), fontSize = 13.sp, color = c.mut, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
            }
        }
        SectionLabel(L.t("edit_object"))
        ObjectFields(f, expandedInitially = false)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(L.t("cancel"), Modifier.weight(1f)) { Nav.back() }
            PrimaryButton(L.t("new_project"), Modifier.weight(1f)) {
                if (!f.hasAddressOrTitle) {
                    Platform.api.toast(L.t("enter_title_or_address"))
                } else {
                    val p = f.into(Project(clientId = clientId))
                    io {
                        Repo.dao.save(p)
                        Nav.replace(Screen.ProjectView(p.id))
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectEditScreen(id: String) {
    val f = remember(id) { ObjectForm() }
    var base by remember { mutableStateOf<Project?>(null) }
    LaunchedEffect(id) {
        Repo.dao.projectNow(id)?.let { base = it; f.fill(it) }
    }
    // Подтверждение удаления показывает, что именно удалится.
    var impact by remember { mutableStateOf<Deletes.ProjectImpact?>(null) }
    Page(
        title = L.t("edit_object"), backLabel = L.t("back"),
        overlay = {
            val b = base
            val im = impact
            if (im != null && b != null) {
                ConfirmDialog(
                    L.t("del_project_q"),
                    L.f("del_project_body", im.meetings, im.reports, im.photos, im.docs),
                    onCancel = { impact = null },
                ) {
                    impact = null
                    io {
                        try {
                            Deletes.project(Repo.db, b.id)
                            Nav.dropProject(b.id)
                        } catch (e: Exception) {
                            Platform.api.toast(L.t("save_failed"))
                        }
                    }
                }
            }
        },
    ) {
        if (base == null) return@Page
        Spacer(Modifier.height(10.dp))
        ObjectFields(f, expandedInitially = true)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(L.t("cancel"), Modifier.weight(1f)) { Nav.back() }
            PrimaryButton(L.t("save"), Modifier.weight(1f)) {
                val b = base ?: return@PrimaryButton
                if (!f.hasAddressOrTitle) {
                    Platform.api.toast(L.t("enter_title_or_address"))
                } else {
                    io {
                        Repo.dao.save(f.into(b))
                        Nav.back()
                    }
                }
            }
        }
        // Удаление — внизу редактирования, с подтверждением.
        Spacer(Modifier.height(36.dp))
        GhostButton(L.t("del_project"), Modifier.fillMaxWidth(), danger = true) {
            val b = base ?: return@GhostButton
            io { impact = Deletes.projectImpact(Repo.db, b.id) }
        }
    }
}

/* --------------------------------------------------------------- проект */

@Composable
private fun SectionRow(icon: ImageVector, title: String, count: String, onClick: () -> Unit) {
    val c = LocalAppColors.current
    AppRow(
        title = title,
        leading = { IconChip(icon, c.accentTone) },
        trailing = { if (count.isNotBlank()) Text(count, fontSize = 14.sp, color = c.mut) },
        onClick = onClick,
    )
}

@Composable
fun ProjectScreen(id: String, appointmentId: String? = null) {
    val c = LocalAppColors.current
    val dao = Repo.dao
    val project by watch(id, null) { dao.project(id) }
    val p = project
    val client by watch(p?.clientId, null) { dao.client(p?.clientId ?: "") }
    val tasks by watch(id, emptyList()) { dao.tasksOf(id) }
    val materials by watch(id, emptyList()) { dao.materialsOf(id) }
    val rooms by watch(id, emptyList()) { dao.rooms(id) }
    val visits by watch(id, emptyList()) { dao.visitsOf(id) }
    val photos by watch(id, emptyList()) { dao.photosOf(id) }
    val docs by watch(id, emptyList()) { dao.docsOf(id) }
    val appts by watch(id, emptyList()) { dao.appointmentsOf(id) }
    var newTask by remember { mutableStateOf("") }
    var reopen by remember { mutableStateOf<TaskItem?>(null) }
    var pickMeeting by remember { mutableStateOf<List<Appointment>?>(null) }

    // Проект удалён (например, открыли из старой встречи) — уходим с его экранов.
    LaunchedEffect(id) {
        if (dao.projectNow(id) == null) {
            Platform.api.toast(L.t("project_gone"))
            Nav.dropProject(id)
        }
    }

    // Отчёт закрывает только встречу, из которой открыли проект, или ту, что мастер выбрал сам.
    fun startReport() {
        if (p == null) return
        // Решаем по уже загруженным встречам и отчётам проекта; при сохранении VisitSave всё равно перепроверит.
        val ctx = appts.firstOrNull { it.id == appointmentId }
        if (ctx != null) {
            val held = visits.firstOrNull { it.appointmentId == ctx.id }
            if (held != null) {
                Nav.go(Screen.VisitEdit(held.id, id, ctx.id))
                return
            }
            if (ctx.status == 0) {
                Nav.go(Screen.VisitEdit(null, id, ctx.id))
                return
            }
        }
        val due = appts.filter { it.status == 0 && it.date <= today() }.sortedBy { it.date + " " + it.start }
        if (due.isEmpty()) {
            Marks.bind(id, appointmentId, Marks.WALKIN)
            Nav.go(Screen.VisitEdit(null, id, null))
        } else {
            pickMeeting = due
        }
    }

    Page(
        title = "",
        backLabel = L.t("projects"),
        actions = {
            if (p != null) {
                Box(
                    Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).background(c.surface)
                        .border(1.dp, c.line, RoundedCornerShape(8.dp))
                        .clickable { Nav.go(Screen.ProjectEdit(p.id)) },
                    contentAlignment = Alignment.Center,
                ) { Icon(com.montazh.app.Glyphs.Edit, contentDescription = L.t("edit"), tint = c.ink, modifier = Modifier.size(20.dp)) }
            }
        },
        overlay = {
            pickMeeting?.let { list ->
                ChoiceDialog(
                    L.t("pick_meeting_q"),
                    list.map { a -> whenLabel(a) + if (a.purpose.isNotBlank()) " · " + a.purpose else "" } + L.t("unplanned_visit"),
                    { pickMeeting = null },
                ) { i ->
                    pickMeeting = null
                    // Галочки, поставленные до выбора, один раз переходят к выбранному выезду.
                    val chosen = list.getOrNull(i)?.id
                    Marks.bind(id, appointmentId, chosen ?: Marks.WALKIN)
                    Nav.go(Screen.VisitEdit(null, id, chosen))
                }
            }
            reopen?.let { t ->
                ConfirmDialog(
                    title = L.t("reopen_q"),
                    body = t.text,
                    confirm = L.t("reopen"),
                    onCancel = { reopen = null },
                ) {
                    reopen = null
                    io { dao.save(t.copy(closedAt = null, closedVisitId = null)) }
                }
            }
        },
    ) {
        if (p == null) return@Page
        val addr = projectAddress(p)
        val cl = client

        // Тёмный блок клиента, как блок результата в ClimaSnap.
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(c.navy).padding(18.dp)) {
            // Статус: белая таблетка с выбором.
            var stOpen by remember { mutableStateOf(false) }
            Box {
                Row(
                    Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White.copy(alpha = 0.1f)).clickable { stOpen = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(c.pstatus(p.status).fg))
                    Spacer(Modifier.width(8.dp))
                    Text(statusName(p.status), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text("  ⌄", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.navyMut)
                }
                DropdownMenu(expanded = stOpen, onDismissRequest = { stOpen = false }) {
                    (0..2).forEach { st ->
                        DropdownMenuItem(text = { Text(statusName(st)) }, onClick = {
                            stOpen = false
                            io { dao.save(p.copy(status = st, updatedAt = now())) }
                        })
                    }
                }
            }
            Text(
                cl?.name?.ifBlank { null } ?: projectLabel(p),
                fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.ExtraBold, color = c.onNavy,
                modifier = Modifier.padding(top = 12.dp)
                    .clickable(enabled = cl != null) { cl?.let { Nav.go(Screen.ClientView(it.id)) } },
            )
            if (p.title.isNotBlank()) {
                Text(p.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF9DBBE3), modifier = Modifier.padding(top = 2.dp))
            }
            val lines = mutableListOf<String>()
            if (cl != null && cl.phone.isNotBlank()) lines.add(cl.phone)
            val addrLine = listOf(
                addr,
                p.entrance.takeIf { it.isNotBlank() }?.let { L.t("entrance") + " " + it } ?: "",
                p.floor.takeIf { it.isNotBlank() }?.let { L.t("floor") + " " + it } ?: "",
            ).filter { it.isNotBlank() }.joinToString(" · ")
            if (addrLine.isNotBlank()) lines.add(addrLine)
            if (cl != null && cl.email.isNotBlank()) lines.add(cl.email)
            if (p.access.isNotBlank()) lines.add(p.access)
            if (cl != null && cl.note.isNotBlank()) lines.add(cl.note)
            if (lines.isNotEmpty()) {
                Text(lines.joinToString("\n"), fontSize = 15.sp, lineHeight = 22.sp, color = c.navyMut, modifier = Modifier.padding(top = 6.dp))
            }
            // Следующий визит одной строкой, справа — «Запланировать».
            val next = nextAppointment(appts)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.07f))
                    .clickable(enabled = next != null) { next?.let { Nav.go(Screen.MeetingView(it.id)) } }
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(com.montazh.app.Glyphs.Calendar, contentDescription = null, tint = c.navyMut, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    if (next != null) {
                        Text(L.t("next_visit_line"), fontSize = 12.sp, color = c.navyMut)
                        Text(
                            whenLabel(next) + if (next.purpose.isNotBlank()) " · " + next.purpose else "",
                            fontSize = 15.sp, fontWeight = FontWeight.Bold, color = c.onNavy,
                        )
                    } else {
                        Text(L.t("no_visit_planned"), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.navyMut)
                    }
                }
                // Визит уже назначен — кнопка не нужна; перенести можно, нажав на строку визита.
                if (next == null) {
                    Text(
                        L.t("plan_visit"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.navy,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White)
                            .clickable { Nav.go(Screen.CalendarPick(clientId = p.clientId, projectId = p.id)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            ContactActions(cl?.phone ?: "", cl?.email ?: "", addr.ifBlank { cl?.let { clientAddress(it) } ?: "" }, dark = true)
        }

        // Осталось сделать: открытые, строка добавления, под ними выполненные.
        val open = tasks.filter { it.closedAt == null }
        val closed = tasks.filter { it.closedAt != null }.sortedByDescending { it.closedAt }
        var showDone by rememberSaveable(id) { mutableStateOf(false) }
        // Рядом с заголовком — на какой визит эти задачи; без визита ничего не пишем.
        val nextForTasks = nextAppointment(appts)
        SectionLabel(L.t("left_to_do") + (nextForTasks?.let { " — " + L.f("for_date", whenLabel(it)) } ?: ""))
        GroupCard {
            if (open.isEmpty()) {
                Text(L.t("no_tasks"), color = c.mut, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
            }
            open.forEachIndexed { i, t ->
                if (i > 0) Divider1()
                // Галочка только отмечает сделанное; закрывается задача в отчёте о сделанной работе.
                TaskRow(t, marked = Marks.isMarked(p.id, t.id, appointmentId)) { Marks.toggle(p.id, t.id, appointmentId) }
            }
            Divider1()
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Field(L.t("task_hint"), newTask, Modifier.weight(1f)) { newTask = it }
                IconButton(onClick = {
                    val text = newTask.trim()
                    if (text.isNotEmpty()) {
                        newTask = ""
                        io { dao.save(TaskItem(projectId = id, text = text)) }
                    }
                }) {
                    Icon(Icons.Default.Add, contentDescription = L.t("add_task"), tint = c.accent)
                }
            }
            if (closed.isNotEmpty()) {
                Divider1()
                // Выполненные свёрнуты в одну строку, чтобы не отодвигать «Что привезти».
                Row(
                    Modifier.fillMaxWidth().clickable { showDone = !showDone }
                        .defaultMinSize(minHeight = 52.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = c.done.fg, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        L.t("done_count") + " · " + closed.size,
                        fontSize = 15.sp, color = c.ink, fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        if (showDone) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null, tint = c.mut,
                    )
                }
                if (showDone) {
                    closed.forEach { t ->
                        Divider1()
                        TaskRow(t) { reopen = t }
                    }
                }
            }
        }


        // Разделы проекта плитками.
        // Плитки — всё это относится именно к этому объекту.
        val siteAddr = projectAddress(p)
        SectionLabel(if (siteAddr.isBlank()) L.t("this_site_plain") else L.f("this_site", siteAddr))
        val area = rooms.mapNotNull { it.area }.sum()
        val tiles = listOf(
            Tile(com.montazh.app.Glyphs.Box, c.amber, L.t("obj_materials"), if (materials.isEmpty()) "—" else L.f("items_n", materials.size)) { Nav.go(Screen.Materials(id)) },
            Tile(com.montazh.app.Glyphs.Camera, c.accentTone, L.t("obj_photos"), if (photos.isEmpty()) "—" else L.f("photos_n", photos.size)) { Nav.go(Screen.Photos(id)) },
            Tile(com.montazh.app.Glyphs.Ruler, c.done, L.t("obj_rooms"), if (rooms.isEmpty()) "—" else "${rooms.size} · ${Logic.fmtNum(area)} ${L.t("m2")}") { Nav.go(Screen.Rooms(id)) },
            Tile(com.montazh.app.Glyphs.Doc, c.purple, L.t("obj_docs"), if (docs.isEmpty()) "—" else L.f("files_n", docs.size)) { Nav.go(Screen.Docs(id)) },
            Tile(com.montazh.app.Glyphs.Notes, c.idle, L.t("obj_journal"), if (visits.isEmpty()) "—" else L.f("visits_n", visits.size)) { Nav.go(Screen.Journal(id)) },
            Tile(com.montazh.app.Glyphs.Person, c.accentTone, L.t("client_card"), cl?.name ?: "—") { cl?.let { Nav.go(Screen.ClientView(it.id)) } },
        )
        tiles.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { tl -> TileCard(tl, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        // Отчёт — в самом низу, под плитками.
        Spacer(Modifier.height(8.dp))
        // На кнопке — какой выезд закроет отчёт (те же правила, что в startReport).
        val reportLabel = run {
            val ctx = appts.firstOrNull { it.id == appointmentId }
            val held = ctx?.let { m -> visits.firstOrNull { it.appointmentId == m.id } }
            val due = appts.filter { it.status == 0 && it.date <= today() }
            when {
                ctx != null && held != null -> L.f("report_of", fmtDate(ctx.date))
                ctx != null && ctx.status == 0 -> L.f("close_visit", fmtDate(ctx.date))
                due.size == 1 -> L.f("close_visit", fmtDate(due[0].date))
                due.size > 1 -> L.t("close_visit_pick")
                else -> L.t("report_unplanned")
            }
        }
        ActionButton(com.montazh.app.Glyphs.Check, reportLabel, Modifier.fillMaxWidth().height(56.dp)) {
            startReport()
        }
    }
}

private class Tile(val icon: androidx.compose.ui.graphics.vector.ImageVector, val tone: com.montazh.app.Tone, val title: String, val sub: String, val onClick: () -> Unit)

@Composable
private fun TileCard(t: Tile, modifier: Modifier) {
    val c = LocalAppColors.current
    StripeCard(null, modifier, onClick = t.onClick) {
        Column(Modifier.fillMaxWidth().height(112.dp).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            com.montazh.app.GlyphChip(t.icon, t.tone, 38)
            Column {
                Text(t.title, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(t.sub, fontSize = 13.sp, color = c.mut, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TaskRow(t: TaskItem, marked: Boolean = false, onTap: () -> Unit) {
    val c = LocalAppColors.current
    val done = t.closedAt != null
    Row(
        Modifier.fillMaxWidth().clickable { onTap() }.defaultMinSize(minHeight = 52.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(24.dp).clip(RoundedCornerShape(7.dp))
                .background(if (done || marked) c.done.fg else c.idle.bg),
            contentAlignment = Alignment.Center,
        ) {
            if (done || marked) Icon(Icons.Default.Check, contentDescription = null, tint = c.surface, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                t.text,
                fontSize = 15.sp,
                color = if (done) c.mut else c.ink,
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            val at = t.closedAt
            if (at != null) {
                Text(L.t("done_at") + ": " + fmtStamp(at), fontSize = 12.sp, color = c.done.fg)
            }
        }
    }
}
