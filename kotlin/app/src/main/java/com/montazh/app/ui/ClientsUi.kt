package com.montazh.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.montazh.app.data.name
import com.montazh.app.data.Client
import com.montazh.app.data.Logic
import com.montazh.app.data.Repo
import com.montazh.app.data.Deletes
import com.montazh.app.statusName

fun clientAddress(c: Client): String = Logic.address(c.city, c.street, c.house, c.apt, L.t("apt_short"))

/** Круглая кнопка «+» в правом нижнем углу. */
@Composable
fun Fab(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Круглый плюс в углу: не путается с синими кнопками на экране. Подпись — для озвучки.
    val c = LocalAppColors.current
    Box(
        modifier.padding(18.dp).size(60.dp).shadow(6.dp, androidx.compose.foundation.shape.CircleShape)
            .clip(androidx.compose.foundation.shape.CircleShape).background(c.navy)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Default.Add, contentDescription = label, tint = Color.White, modifier = Modifier.size(30.dp))
    }
}

/* ---------------------------------------------------------- список клиентов */

@Composable
fun ClientsScreen(onMenu: () -> Unit) {
    val c = LocalAppColors.current
    val clients by watch(Unit, null) { Repo.dao.clients() }
    var q by remember { mutableStateOf("") }

    Page(
        title = L.t("clients"),
        onMenu = onMenu,
        bottomPad = 110,
        overlay = {
            Fab(L.t("new_client"), { Nav.go(Screen.ClientEdit(null)) }, Modifier.align(Alignment.BottomEnd))
        },
    ) {
        Spacer(Modifier.height(14.dp))
        SearchField(q, L.t("search_clients")) { q = it }
        val list = clients ?: return@Page
        val shown = list.filter { Logic.matches(q, it.first, it.last, it.phone) }
        Spacer(Modifier.height(14.dp))
        when {
            list.isEmpty() -> EmptyBox(L.t("no_clients"))
            shown.isEmpty() -> EmptyBox(L.t("nothing_found"))
            else -> GroupCard {
                shown.forEachIndexed { i, cl ->
                    if (i > 0) Divider1()
                    AppRow(
                        title = cl.name.ifBlank { "—" },
                        sub = cl.phone,
                        sub2 = clientAddress(cl),
                        leading = { IconChip(Icons.Default.Person, c.accentTone) },
                        onClick = { Nav.go(Screen.ClientView(cl.id)) },
                    )
                }
            }
        }
    }
}

/* --------------------------------------------------------- карточка клиента */

@Composable
fun ClientScreen(id: String) {
    val c = LocalAppColors.current
    val client by watch(id, null) { Repo.dao.client(id) }
    val projects by watch(id, emptyList()) { Repo.dao.projectsOf(id) }
    var confirmDelete by remember { mutableStateOf(false) }
    val cl = client

    Page(
        title = cl?.name?.ifBlank { "—" } ?: "",
        backLabel = L.t("back"),
        actions = {
            if (cl != null) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.idle.bg)
                        .clickable { Nav.go(Screen.ClientEdit(cl.id)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Create, contentDescription = L.t("edit"), tint = c.idle.fg, modifier = Modifier.size(20.dp))
                }
            }
        },
        overlay = {
            if (confirmDelete && cl != null) {
                ConfirmDialog(L.t("del_client_q"), L.t("del_undone"), onCancel = { confirmDelete = false }) {
                    confirmDelete = false
                    io {
                        val ids = projects.map { it.id }
                        try {
                            Deletes.client(Repo.db, cl.id)
                            ids.forEach { Nav.dropProject(it) }
                            Nav.dropWhere { it == Screen.ClientView(cl.id) || (it is Screen.ClientEdit && it.id == cl.id) }
                        } catch (e: Exception) {
                            Platform.api.toast(L.t("save_failed"))
                        }
                    }
                }
            }
        },
    ) {
        if (cl == null) return@Page
        if (cl.phone.isNotBlank()) Text(cl.phone, fontSize = 15.sp, color = c.mut, modifier = Modifier.padding(top = 4.dp))
        val addr = clientAddress(cl)
        if (addr.isNotBlank()) Text(addr, fontSize = 14.sp, color = c.mut)
        if (cl.email.isNotBlank()) Text(cl.email, fontSize = 14.sp, color = c.mut)
        if (cl.note.isNotBlank()) Text(cl.note, fontSize = 14.sp, color = c.ink, modifier = Modifier.padding(top = 6.dp))

        Spacer(Modifier.height(14.dp))
        ContactActions(cl.phone, cl.email, addr)
        Spacer(Modifier.height(12.dp))
        GhostButton(L.t("new_meeting"), Modifier.fillMaxWidth()) {
            Nav.go(Screen.CalendarPick(clientId = cl.id))
        }

        SectionLabel(L.t("client_projects"))
        GroupCard {
            projects.forEachIndexed { i, p ->
                if (i > 0) Divider1()
                AppRow(
                    title = projectLabel(p),
                    sub = projectAddress(p).takeIf { p.title.isNotBlank() },
                    trailing = { Pill(statusName(p.status), c.pstatus(p.status)) },
                    onClick = { Nav.go(Screen.ProjectView(p.id)) },
                )
            }
            if (projects.isNotEmpty()) Divider1()
            AppRow(
                title = L.t("new_project"),
                leading = { IconChip(Icons.Default.Add, c.accentTone) },
                onClick = { Nav.go(Screen.NewProject(cl.id)) },
            )
        }

        Spacer(Modifier.height(28.dp))
        GhostButton(L.t("delete"), Modifier.fillMaxWidth(), danger = true) { confirmDelete = true }
    }
}

/* ------------------------------------------------ новый клиент / правка */

private class ClientForm {
    var first by mutableStateOf("")
    var last by mutableStateOf("")
    var phone by mutableStateOf("")
    var email by mutableStateOf("")
    var city by mutableStateOf("")
    var street by mutableStateOf("")
    var house by mutableStateOf("")
    var apt by mutableStateOf("")
    var note by mutableStateOf("")

    fun fill(c: Client) {
        first = c.first; last = c.last; phone = c.phone; email = c.email
        city = c.city; street = c.street; house = c.house; apt = c.apt; note = c.note
    }

    fun into(base: Client): Client = base.copy(
        first = first.trim(), last = last.trim(), phone = phone.trim(),
        phoneNorm = Logic.normPhone(phone), email = email.trim(),
        city = city.trim(), street = street.trim(), house = house.trim(), apt = apt.trim(), note = note.trim(),
    )
}

@Composable
fun ClientEditScreen(id: String?, forNewProject: Boolean) {
    val f = remember { ClientForm() }
    var base by remember { mutableStateOf<Client?>(null) }
    var phoneChoices by remember { mutableStateOf<List<String>>(emptyList()) }
    var duplicate by remember { mutableStateOf<Client?>(null) }

    LaunchedEffect(id) {
        if (id != null) Repo.dao.clientNow(id)?.let { base = it; f.fill(it) }
    }

    fun persist(client: Client) {
        io {
            Repo.dao.save(client)
            when {
                forNewProject -> Nav.replace(Screen.NewProject(client.id))
                id == null -> Nav.replace(Screen.ClientView(client.id))
                else -> Nav.back()
            }
        }
    }

    fun trySave() {
        if (f.first.isBlank() && f.last.isBlank()) {
            Platform.api.toast(L.t("enter_name")); return
        }
        val client = f.into(base ?: Client())
        if (id == null && client.phoneNorm.isNotBlank()) {
            io {
                val same = Repo.dao.clientsByPhone(client.phoneNorm).firstOrNull()
                if (same != null) duplicate = same else persist(client)
            }
        } else {
            persist(client)
        }
    }

    Page(
        title = if (id == null) L.t("new_client") else L.t("edit_client"),
        backLabel = L.t("back"),
        overlay = {
            if (phoneChoices.isNotEmpty()) {
                ChoiceDialog(L.t("choose_phone"), phoneChoices, { phoneChoices = emptyList() }) { i ->
                    f.phone = phoneChoices[i]
                    phoneChoices = emptyList()
                }
            }
            duplicate?.let { d ->
                ConfirmDialog(
                    title = L.t("dup_phone"),
                    body = d.name + "\n" + d.phone,
                    confirm = L.t("dup_open"),
                    dismiss = L.t("dup_create"),
                    onDismissButton = {
                        duplicate = null
                        persist(f.into(Client()))
                    },
                    onCancel = { duplicate = null },
                ) {
                    duplicate = null
                    if (forNewProject) Nav.replace(Screen.NewProject(d.id)) else Nav.replace(Screen.ClientView(d.id))
                }
            }
        },
    ) {
        Spacer(Modifier.height(14.dp))
        GhostButton(L.t("choose_contact"), Modifier.fillMaxWidth()) {
            Platform.api.pickContact { info ->
                if (info.first.isNotBlank()) f.first = info.first
                if (info.last.isNotBlank()) f.last = info.last
                if (info.city.isNotBlank()) f.city = info.city
                if (info.street.isNotBlank()) f.street = info.street
                when (info.phones.size) {
                    0 -> Unit
                    1 -> f.phone = info.phones[0]
                    else -> phoneChoices = info.phones
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(L.t("first_name"), f.first, Modifier.weight(1f)) { f.first = it }
            Field(L.t("last_name"), f.last, Modifier.weight(1f)) { f.last = it }
        }
        Spacer(Modifier.height(10.dp))
        Field(L.t("phone"), f.phone, keyboard = KeyboardType.Phone) { f.phone = it }
        Spacer(Modifier.height(10.dp))
        Field(L.t("email"), f.email, keyboard = KeyboardType.Email) { f.email = it }

        SectionLabel(L.t("address"))
        Field(L.t("city"), f.city) { f.city = it }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(L.t("street"), f.street, Modifier.weight(2f)) { f.street = it }
            Field(L.t("house"), f.house, Modifier.weight(1f)) { f.house = it }
            Field(L.t("apt"), f.apt, Modifier.weight(1f)) { f.apt = it }
        }
        Spacer(Modifier.height(10.dp))
        Field(L.t("note"), f.note, singleLine = false, minLines = 2) { f.note = it }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(L.t("cancel"), Modifier.weight(1f)) { Nav.back() }
            PrimaryButton(L.t("save"), Modifier.weight(1f)) { trySave() }
        }
    }
}
