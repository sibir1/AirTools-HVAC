package com.montazh.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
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
import com.montazh.app.data.left
import com.montazh.app.data.Doc
import com.montazh.app.data.Logic
import com.montazh.app.data.Material
import com.montazh.app.data.Photo
import com.montazh.app.data.Repo
import com.montazh.app.data.RoomItem
import com.montazh.app.data.Visit
import com.montazh.app.data.newId
import com.montazh.app.docCatName
import com.montazh.app.loadBitmap
import com.montazh.app.thumbFor
import java.io.File
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/* ---------------------------------------------------------- общий диалог */

@Composable
fun FormDialog(
    title: String,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = LocalAppColors.current
    var askDelete by remember { mutableStateOf(false) }
    if (askDelete && onDelete != null) {
        ConfirmDialog(L.t("delete") + "?", L.t("del_undone"), onCancel = { askDelete = false }) {
            askDelete = false
            onDelete()
        }
        return
    }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                content()
                if (onDelete != null) {
                    Spacer(Modifier.height(14.dp))
                    GhostButton(L.t("delete"), Modifier.fillMaxWidth(), danger = true) { askDelete = true }
                }
            }
        },
        confirmButton = { TextButton(onClick = onSave) { Text(L.t("save")) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(L.t("cancel")) } },
        containerColor = c.surface,
        titleContentColor = c.ink,
        textContentColor = c.ink,
    )
}

/** Горизонтальный ряд быстрых вариантов. */
@Composable
fun QuickChips(items: List<String>, selected: String? = null, onPick: (String) -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items.forEach { s ->
            val on = s == selected
            Text(
                s,
                modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    .background(if (on) c.accent else c.idle.bg)
                    .clickable { onPick(s) }
                    .defaultMinSize(minHeight = 40.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                color = if (on) c.onAccent else c.idle.fg,
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/* --------------------------------------------------------------- комнаты */

@Composable
fun RoomsScreen(projectId: String) {
    val c = LocalAppColors.current
    val rooms by watch(projectId, emptyList()) { Repo.dao.rooms(projectId) }
    val project by watch(projectId, null) { Repo.dao.project(projectId) }
    var editing by remember { mutableStateOf<RoomItem?>(null) }
    var name by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    fun open(r: RoomItem) {
        editing = r
        name = r.name
        area = r.area?.let { Logic.fmtNum(it) } ?: ""
        note = r.note
    }

    val presets = listOf(L.t("r_salon"), L.t("r_bed"), L.t("r_mamad"), L.t("r_kitchen"), L.t("r_hall"), L.t("r_bath"))

    Page(
        title = L.t("rooms"),
        backLabel = L.t("project"),
        overlay = {
            val e = editing
            if (e != null) {
                val isNew = rooms.none { it.id == e.id }
                FormDialog(
                    title = if (isNew) L.t("add_room") else e.name,
                    onCancel = { editing = null },
                    onSave = {
                        val n = name.trim()
                        if (n.isEmpty()) {
                            Platform.api.toast(L.t("room_name"))
                        } else {
                            val parsed = Logic.parseNum(area)
                            if (area.isNotBlank() && parsed == null) {
                                Platform.api.toast(L.t("area"))
                            } else {
                                val sort = if (isNew) rooms.size else e.sort
                                io { Repo.dao.save(e.copy(name = n, area = parsed, note = note.trim(), sort = sort)) }
                                editing = null
                            }
                        }
                    },
                    onDelete = if (isNew) null else ({ io { Repo.dao.delete(e) }; editing = null }),
                ) {
                    Field(L.t("room_name"), name) { name = it }
                    Spacer(Modifier.height(10.dp))
                    Field(L.t("area"), area, keyboard = KeyboardType.Decimal) { area = it }
                    Spacer(Modifier.height(10.dp))
                    Field(L.t("note"), note, singleLine = false, minLines = 2) { note = it }
                }
            }
        },
    ) {
        val measured = rooms.filter { it.area != null }
        val total = measured.sumOf { it.area ?: 0.0 }
        val unmeasured = rooms.size - measured.size
        Spacer(Modifier.height(12.dp))
        GroupCard {
            Column(Modifier.padding(16.dp)) {
                StatLine(
                    listOfNotNull(
                        L.t("rooms_total") to "${Logic.fmtNum(total)} ${L.t("m2")}",
                        (L.t("rooms_unmeasured") to "$unmeasured").takeIf { unmeasured > 0 },
                        project?.roomsDeclared?.let { L.t("rooms_declared") to "$it" },
                    )
                )
            }
        }

        SectionLabel(L.t("add_room"))
        QuickChips(presets + L.t("r_other")) { pick ->
            open(RoomItem(id = newId(), projectId = projectId, name = if (pick == L.t("r_other")) "" else pick))
        }

        SectionLabel(L.t("rooms"))
        if (rooms.isEmpty()) {
            EmptyBox(L.t("no_rooms"))
        } else {
            GroupCard {
                rooms.forEachIndexed { i, r ->
                    if (i > 0) Divider1()
                    AppRow(
                        title = r.name,
                        sub = r.note.takeIf { it.isNotBlank() },
                        leading = { IconChip(Icons.Default.Home, if (r.area == null) c.idle else c.accentTone) },
                        trailing = {
                            Pill(
                                r.area?.let { Logic.fmtNum(it) + " " + L.t("m2") } ?: L.t("rooms_unmeasured"),
                                if (r.area == null) c.idle else c.accentTone,
                            )
                        },
                        onClick = { open(r) },
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------------------- материалы */

@Composable
fun MaterialsScreen(projectId: String) {
    val c = LocalAppColors.current
    val materials by watch(projectId, emptyList()) { Repo.dao.materialsOf(projectId) }
    var editing by remember { mutableStateOf<Material?>(null) }
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var required by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var partOf by remember { mutableStateOf<Material?>(null) }
    var partQty by remember { mutableStateOf("") }

    val units = listOf(L.t("u_pcs"), L.t("u_m"), L.t("u_set"))

    fun open(m: Material) {
        editing = m
        name = m.name
        unit = m.unit
        required = if (m.name.isBlank()) "" else Logic.fmtNum(m.required)
        note = m.note
    }

    Page(
        title = L.t("materials"),
        backLabel = L.t("project"),
        bottomPad = 110,
        overlay = {
            Fab(L.t("add_material"), {
                open(Material(id = newId(), projectId = projectId, name = "", unit = L.t("u_pcs")))
            }, Modifier.align(Alignment.BottomEnd))

            val e = editing
            if (e != null) {
                val isNew = materials.none { it.id == e.id }
                FormDialog(
                    title = if (isNew) L.t("add_material") else e.name,
                    onCancel = { editing = null },
                    onSave = {
                        val n = name.trim()
                        val req = Logic.parseNum(required)
                        when {
                            n.isEmpty() -> Platform.api.toast(L.t("enter_material"))
                            req == null -> Platform.api.toast(L.t("enter_qty"))
                            else -> {
                                io { Repo.dao.save(e.copy(name = n, unit = unit.trim().ifBlank { L.t("u_pcs") }, required = req, note = note.trim())) }
                                editing = null
                            }
                        }
                    },
                    onDelete = if (isNew) null else ({ io { Repo.dao.delete(e) }; editing = null }),
                ) {
                    Field(L.t("material_name"), name) { name = it }
                    Spacer(Modifier.height(10.dp))
                    Field(L.t("required"), required, keyboard = KeyboardType.Decimal) { required = it }
                    Spacer(Modifier.height(10.dp))
                    QuickChips(units, selected = unit) { unit = it }
                    Spacer(Modifier.height(10.dp))
                    Field(L.t("unit"), unit) { unit = it }
                    Spacer(Modifier.height(10.dp))
                    Field(L.t("note"), note, singleLine = false, minLines = 2) { note = it }
                }
            }

            val pm = partOf
            if (pm != null) {
                FormDialog(
                    title = pm.name,
                    onCancel = { partOf = null },
                    onSave = {
                        val v = Logic.parseNum(partQty)
                        if (v == null || v <= 0.0) {
                            Platform.api.toast(L.t("enter_qty"))
                        } else {
                            io { Repo.dao.save(pm.copy(delivered = Logic.round2(pm.delivered + v))) }
                            partOf = null
                        }
                    },
                ) {
                    StatLine(
                        listOf(
                            L.t("required") to "${Logic.fmtNum(pm.required)} ${pm.unit}",
                            L.t("delivered") to "${Logic.fmtNum(pm.delivered)} ${pm.unit}",
                            L.t("left") to "${Logic.fmtNum(pm.left)} ${pm.unit}",
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                    Field(L.t("how_much") + ", " + pm.unit, partQty, keyboard = KeyboardType.Decimal) { partQty = it }
                }
            }
        },
    ) {
        val pending = materials.filter { it.left > 0 }
        val done = materials.filter { it.left <= 0 }

        if (materials.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            EmptyBox(L.t("no_materials"))
            return@Page
        }

        SectionLabel(L.t("to_bring"))
        if (pending.isEmpty()) {
            EmptyBox(L.t("all_brought"))
        } else {
            GroupCard {
                pending.forEachIndexed { i, m ->
                    if (i > 0) Divider1()
                    Column(Modifier.fillMaxWidth().clickable { open(m) }.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconChip(Icons.Default.ShoppingCart, c.active)
                            Spacer(Modifier.size(12.dp))
                            Text(m.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        StatLine(
                            listOf(
                                L.t("required") to "${Logic.fmtNum(m.required)} ${m.unit}",
                                L.t("delivered") to "${Logic.fmtNum(m.delivered)} ${m.unit}",
                                L.t("left") to "${Logic.fmtNum(m.left)} ${m.unit}",
                            ),
                        )
                        if (m.note.isNotBlank()) Text(m.note, fontSize = 13.sp, color = c.mut, modifier = Modifier.padding(top = 6.dp))
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(L.t("delivered_all"), Modifier.weight(1f)) {
                                io { Repo.dao.save(m.copy(delivered = m.required)) }
                            }
                            GhostButton(L.t("deliver_part"), Modifier.weight(1f)) {
                                partQty = ""
                                partOf = m
                            }
                        }
                    }
                }
            }
        }

        if (done.isNotEmpty()) {
            SectionLabel(L.t("delivered"))
            GroupCard {
                done.forEachIndexed { i, m ->
                    if (i > 0) Divider1()
                    AppRow(
                        title = m.name,
                        sub = "${Logic.fmtNum(m.delivered)} ${m.unit}",
                        leading = { IconChip(Icons.Default.ShoppingCart, c.done) },
                        onClick = { open(m) },
                    )
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ фото */

@Composable
fun PhotoTile(p: Photo, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalAppColors.current
    val bmp = remember(p.id) {
        val src = Repo.photoFile(p)
        loadBitmap(thumbFor(src, Repo.thumbFile(p)), 400)
    }
    Box(modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(c.idle.bg).clickable { onClick() }) {
        if (bmp != null) {
            Image(bmp.asImageBitmap(), contentDescription = p.caption, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
fun PhotoViewer(p: Photo, onClose: () -> Unit, onDelete: () -> Unit) {
    var ask by remember { mutableStateOf(false) }
    val bmp = remember(p.id) { loadBitmap(Repo.photoFile(p), 1800) }
    Box(Modifier.fillMaxSize().background(Color(0xFF07090C))) {
        Column(Modifier.fillMaxSize().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = L.t("close"), tint = Color.White)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (bmp != null) {
                    Image(bmp.asImageBitmap(), contentDescription = p.caption, modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                }
            }
            if (p.caption.isNotBlank()) {
                Text(p.caption, color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(vertical = 10.dp))
            }
            GhostButton(L.t("delete"), Modifier.fillMaxWidth(), danger = true) { ask = true }
        }
        if (ask) {
            ConfirmDialog(L.t("del_photo_q"), L.t("del_undone"), onCancel = { ask = false }) {
                ask = false
                onDelete()
            }
        }
    }
}

/** Посещение за сегодня: к нему прикрепляются снимки, сделанные сейчас. */
private val visitLock = Mutex()

suspend fun todayVisit(projectId: String): Visit = visitLock.withLock {
    Repo.dao.visitsOfNow(projectId).firstOrNull { it.date == today() }
        ?: Visit(projectId = projectId, date = today(), time = nowTime()).also { Repo.dao.save(it) }
}

/** Сжать снимки в фоне и записать их под сегодняшним посещением. */
fun savePhotoFiles(projectId: String, files: List<File>) {
    if (files.isEmpty()) return
    Busy.start(L.t("loading_photo"))
    appScope.launchIo(
        work = { files.forEach { com.montazh.app.shrinkInPlace(it) }; true },
        done = {
            io {
                val v = todayVisit(projectId)
                files.forEach { f ->
                    Repo.dao.save(Photo(visitId = v.id, projectId = projectId, file = f.name))
                }
                Busy.stop()
            }
        },
    )
}

@Composable
fun PhotosScreen(projectId: String) {
    val c = LocalAppColors.current
    val photos by watch(projectId, emptyList()) { Repo.dao.photosOf(projectId) }
    val visits by watch(projectId, emptyList()) { Repo.dao.visitsOf(projectId) }
    val tasks by watch(projectId, emptyList()) { Repo.dao.tasksOf(projectId) }
    var shown by remember { mutableStateOf<Photo?>(null) }

    Page(
        title = L.t("photos"),
        backLabel = L.t("project"),
        overlay = {
            shown?.let { p ->
                PhotoViewer(p, { shown = null }) {
                    io {
                        Repo.photoFile(p).delete()
                        Repo.thumbFile(p).delete()
                        Repo.dao.delete(p)
                    }
                    shown = null
                }
            }
        },
    ) {
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(L.t("camera"), Modifier.weight(1f)) {
                Platform.api.takePhotos { f -> savePhotoFiles(projectId, listOf(f)) }
            }
            GhostButton(L.t("gallery"), Modifier.weight(1f)) {
                Platform.api.pickImages { uris ->
                    Busy.start(L.t("loading_photo"))
                    appScope.launchIo(
                        work = {
                            uris.mapNotNull { uri ->
                                val f = File(Repo.photoDir, newId() + ".jpg")
                                if (Platform.api.copyIn(uri, f)) f else null
                            }
                        },
                        done = { files ->
                            Busy.stop()
                            if (files.size < uris.size) Platform.api.toast(L.t("file_error"))
                            savePhotoFiles(projectId, files)
                        },
                    )
                }
            }
        }

        if (photos.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            EmptyBox(L.t("no_photos"))
            return@Page
        }

        // Группы по дню посещения; под днём — задачи, закрытые в этот же день.
        val visitDate = visits.associate { it.id to it.date }
        val dayOf: (Long) -> String = { ms -> java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(ms)) }
        val groups = photos.groupBy { visitDate[it.visitId] ?: dayOf(it.takenAt) }
            .toSortedMap(compareByDescending { it })
        groups.forEach { (date, list) ->
            SectionLabel(if (date.isBlank()) "—" else fmtDate(date, weekday = true))
            val doneThatDay = tasks.filter { t -> t.closedAt?.let { dayOf(it) } == date }
            if (doneThatDay.isNotEmpty()) {
                GroupCard(Modifier.padding(bottom = 10.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(L.t("done_that_day"), fontSize = 12.sp, color = c.mut)
                        doneThatDay.forEach { t ->
                            Text("✓ " + t.text, fontSize = 15.sp, color = c.done.fg, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
            list.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { p -> PhotoTile(p, Modifier.weight(1f)) { shown = p } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/* ------------------------------------------------------------- документы */

@Composable
fun DocsScreen(projectId: String) {
    val c = LocalAppColors.current
    val docs by watch(projectId, emptyList()) { Repo.dao.docsOf(projectId) }
    var editing by remember { mutableStateOf<Doc?>(null) }
    var title by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf(1) }
    var date by remember { mutableStateOf("") }
    var toDelete by remember { mutableStateOf<Doc?>(null) }

    fun open(d: Doc) {
        editing = d
        title = d.title
        cat = d.category
        date = d.date
    }

    fun addFile() {
        Platform.api.pickDocument { uri ->
            val api = Platform.api
            val name = api.fileName(uri, "document")
            val mime = api.mimeOf(uri)
            val ext = if (mime.startsWith("image/")) ".jpg" else ".pdf"
            val target = File(Repo.docDir, newId() + ext)
            Busy.start(L.t("loading_file"))
            appScope.launchIo(
                work = { api.copyIn(uri, target) },
                done = { ok ->
                    Busy.stop()
                    if (ok) {
                        open(
                            Doc(
                                projectId = projectId,
                                category = if (name.lowercase().contains("смет") || name.contains("הצע")) 0 else 1,
                                title = name.substringBeforeLast('.'),
                                date = today(),
                                file = target.name,
                                mime = mime,
                            )
                        )
                    } else {
                        target.delete()
                        api.toast(L.t("file_error"))
                    }
                },
            )
        }
    }

    Page(
        title = L.t("documents"),
        backLabel = L.t("project"),
        bottomPad = 110,
        overlay = {
            Fab(L.t("add_doc"), { addFile() }, Modifier.align(Alignment.BottomEnd))

            val e = editing
            if (e != null) {
                val isNew = docs.none { it.id == e.id }
                FormDialog(
                    title = if (isNew) L.t("add_doc") else e.title,
                    onCancel = {
                        if (isNew) File(Repo.docDir, e.file).delete()
                        editing = null
                    },
                    onSave = {
                        io { Repo.dao.save(e.copy(title = title.trim().ifBlank { "PDF" }, category = cat, date = date)) }
                        editing = null
                    },
                    onDelete = if (isNew) null else ({
                        editing = null
                        toDelete = e
                    }),
                ) {
                    Field(L.t("doc_title"), title) { title = it }
                    Spacer(Modifier.height(12.dp))
                    Text(L.t("category"), fontSize = 13.sp, color = c.mut)
                    Spacer(Modifier.height(6.dp))
                    ChipRow((0..2).map { docCatName(it) }, cat) { cat = it }
                    Spacer(Modifier.height(12.dp))
                    GhostButton(if (date.isBlank()) "—" else fmtDate(date, weekday = true), Modifier.fillMaxWidth()) {
                        Platform.api.pickDate(date.ifBlank { today() }) { date = it }
                    }
                }
            }

            toDelete?.let { d ->
                ConfirmDialog(L.t("del_file_q"), d.title, onCancel = { toDelete = null }) {
                    toDelete = null
                    io {
                        Repo.docFile(d).delete()
                        Repo.dao.delete(d)
                    }
                }
            }
        },
    ) {
        Text(L.t("add_doc_hint"), fontSize = 13.sp, color = c.mut, modifier = Modifier.padding(top = 4.dp, start = 2.dp))
        if (docs.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            EmptyBox(L.t("no_docs"))
            return@Page
        }
        (0..2).forEach { category ->
            val list = docs.filter { it.category == category }
            if (list.isNotEmpty()) {
                SectionLabel(docCatName(category))
                GroupCard {
                    list.forEachIndexed { i, d ->
                        if (i > 0) Divider1()
                        AppRow(
                            title = d.title,
                            sub = if (d.date.isBlank()) null else fmtDate(d.date),
                            leading = { IconChip(Icons.Default.Email, if (category == 0) c.done else c.accentTone) },
                            trailing = {
                                IconButton(onClick = { open(d) }) {
                                    Icon(Icons.Default.Create, contentDescription = L.t("edit"), tint = c.mut, modifier = Modifier.size(18.dp))
                                }
                            },
                            onClick = { Platform.api.openFile(Repo.docFile(d), d.mime) },
                        )
                    }
                }
            }
        }
    }
}

/* ---------------------------------------------------------------- журнал */

@Composable
fun JournalScreen(projectId: String) {
    val c = LocalAppColors.current
    val visits by watch(projectId, emptyList()) { Repo.dao.visitsOf(projectId) }
    val photos by watch(projectId, emptyList()) { Repo.dao.photosOf(projectId) }
    val tasks by watch(projectId, emptyList()) { Repo.dao.tasksOf(projectId) }

    Page(title = L.t("journal"), backLabel = L.t("project")) {
        Spacer(Modifier.height(8.dp))
        PrimaryButton(L.t("record_visit"), Modifier.fillMaxWidth()) {
            Nav.go(Screen.VisitEdit(null, projectId, null))
        }
        if (visits.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            EmptyBox(L.t("no_visits"))
            return@Page
        }
        visits.forEach { v ->
            SectionLabel(listOf(fmtDate(v.date, weekday = true), v.time).filter { it.isNotBlank() }.joinToString(", "))
            GroupCard {
                Column(Modifier.fillMaxWidth().clickable { Nav.go(Screen.VisitEdit(v.id, projectId, v.appointmentId)) }.padding(16.dp)) {
                    if (v.did.isNotBlank()) {
                        Text(L.t("did"), fontSize = 12.sp, color = c.mut)
                        Text(v.did, fontSize = 15.sp, color = c.ink)
                    }
                    val created = tasks.filter { it.createdVisitId == v.id }
                    val closed = tasks.filter { it.closedVisitId == v.id }
                    if (closed.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(L.t("done_tasks"), fontSize = 12.sp, color = c.mut)
                        closed.forEach { Text("✓ " + it.text, fontSize = 14.sp, color = c.done.fg) }
                    }
                    if (created.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(L.t("left_to_do"), fontSize = 12.sp, color = c.mut)
                        created.forEach { Text("• " + it.text, fontSize = 14.sp, color = c.ink) }
                    }
                    if (v.note.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(v.note, fontSize = 14.sp, color = c.ink)
                    }
                    val n = photos.count { it.visitId == v.id }
                    if (n > 0) {
                        Spacer(Modifier.height(8.dp))
                        Pill("${L.t("photos")}: $n", c.accentTone)
                    }
                }
            }
        }
    }
}
