package com.montazh.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.montazh.app.Divider1
import com.montazh.app.Field
import com.montazh.app.GhostButton
import com.montazh.app.GroupCard
import com.montazh.app.L
import com.montazh.app.LocalAppColors
import com.montazh.app.PrimaryButton
import com.montazh.app.SectionLabel
import com.montazh.app.ToneDropdown
import com.montazh.app.data.Appointment
import com.montazh.app.data.Deletes
import com.montazh.app.data.Photo
import com.montazh.app.data.VisitConflict
import com.montazh.app.data.ReportView
import com.montazh.app.data.Repo
import com.montazh.app.data.VisitInput
import com.montazh.app.data.VisitSave
import com.montazh.app.data.Visit
import com.montazh.app.data.newId
import com.montazh.app.data.now
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

/* ------------------------------------------------------------- черновик */

/** Незаконченная форма посещения переживает камеру, сворачивание и закрытие приложения. */
@Serializable
data class VisitDraft(
    val id: String = "",
    val date: String = "",
    val time: String = "",
    val did: String = "",
    val note: String = "",
    val roomId: String? = null,
    val close: List<String> = emptyList(),
    val add: List<String> = emptyList(),
    val photos: List<String> = emptyList(),
    /** id для строк из [add]; в старых черновиках поля нет — назначим заново. */
    val addIds: List<String> = emptyList(),
    /** Текст в поле новой задачи, который ещё не добавили кнопкой «+». */
    val pending: String = "",
    val pendingId: String = "",
    /** Сделанное сверх списка задач. */
    val doneExtra: List<String> = emptyList(),
    val doneExtraIds: List<String> = emptyList(),
    val pendingDone: String = "",
    val pendingDoneId: String = "",
    /** 2 — черновик этой версии: привязан к встрече, отметки берутся из карточки проекта. */
    val ver: Int = 0,
)

object Drafts {
    private val json = Json { ignoreUnknownKeys = true }

    fun key(projectId: String, appointmentId: String?) = "draft:" + (appointmentId ?: "p:$projectId")

    fun load(key: String): VisitDraft? = try {
        Platform.api.prefs().getString(key, null)?.let { json.decodeFromString<VisitDraft>(it) }
    } catch (e: Exception) {
        null
    }

    fun save(key: String, d: VisitDraft) {
        Platform.api.prefs().edit().putString(key, json.encodeToString(d)).apply()
    }

    fun clear(key: String) {
        Platform.api.prefs().edit().remove(key).apply()
    }

    /** Фото всех незаконченных черновиков: очистка их не трогает. */
    fun allPhotoFiles(): Set<String> = try {
        Platform.api.prefs().all.filterKeys { it.startsWith("draft:") }.values
            .mapNotNull { v -> (v as? String)?.let { runCatching { json.decodeFromString<VisitDraft>(it) }.getOrNull() } }
            .flatMap { it.photos }.toSet()
    } catch (e: Exception) {
        emptySet()
    }
}

internal class VisitForm {
    var id by mutableStateOf(newId())
    var date by mutableStateOf(today())
    var time by mutableStateOf(nowTime())
    var did by mutableStateOf("")
    var note by mutableStateOf("")
    var roomId by mutableStateOf<String?>(null)
    val close = mutableStateListOf<String>()
    val add = mutableStateListOf<String>()
    val addIds = mutableStateListOf<String>()
    val photos = mutableStateListOf<String>()
    var pending by mutableStateOf("")
    var pendingId by mutableStateOf(newId())
    val doneExtra = mutableStateListOf<String>()
    val doneExtraIds = mutableStateListOf<String>()
    var pendingDone by mutableStateOf("")
    var pendingDoneId by mutableStateOf(newId())

    fun fill(d: VisitDraft) {
        if (d.id.isNotBlank()) id = d.id
        if (d.date.isNotBlank()) date = d.date
        time = d.time; did = d.did; note = d.note; roomId = d.roomId
        // Отметки задач в черновик не переносим: их единственный источник — карточка проекта (Marks).
        close.clear()
        add.clear(); add.addAll(d.add)
        addIds.clear(); addIds.addAll(d.add.indices.map { i -> d.addIds.getOrNull(i)?.ifBlank { null } ?: newId() })
        photos.clear(); photos.addAll(d.photos)
        pending = d.pending
        pendingId = d.pendingId.ifBlank { newId() }
        doneExtra.clear(); doneExtra.addAll(d.doneExtra)
        doneExtraIds.clear(); doneExtraIds.addAll(d.doneExtra.indices.map { i -> d.doneExtraIds.getOrNull(i)?.ifBlank { null } ?: newId() })
        pendingDone = d.pendingDone
        pendingDoneId = d.pendingDoneId.ifBlank { newId() }
    }

    fun dump() = VisitDraft(
        id, date, time, did, note, roomId, close.toList(), add.toList(), photos.toList(),
        addIds.toList(), pending, pendingId,
        doneExtra.toList(), doneExtraIds.toList(), pendingDone, pendingDoneId, ver = 2,
    )

    /** «+» у «Добавить сделанное». */
    fun commitDone() {
        val t = pendingDone.trim()
        if (t.isEmpty()) return
        doneExtra.add(t)
        doneExtraIds.add(pendingDoneId)
        pendingDone = ""
        pendingDoneId = newId()
    }

    fun removeDone(i: Int) {
        doneExtra.removeAt(i)
        doneExtraIds.removeAt(i)
    }

    /** Сделанное сверх списка, включая текст в поле. */
    fun doneToSave(): List<Pair<String, String>> {
        val list = doneExtraIds.zip(doneExtra).toMutableList()
        if (pendingDone.isNotBlank()) list.add(pendingDoneId to pendingDone.trim())
        return list.filter { it.second.isNotBlank() }
    }

    /** Кнопка «+»: строка уходит в список, поле очищается для следующей. */
    fun commitPending() {
        val t = pending.trim()
        if (t.isEmpty()) return
        add.add(t)
        addIds.add(pendingId)
        pending = ""
        pendingId = newId()
    }

    fun removeAdded(i: Int) {
        add.removeAt(i)
        addIds.removeAt(i)
    }

    /** Новые задачи для записи, включая текст, оставшийся в поле. */
    fun tasksToSave(): List<Pair<String, String>> {
        val list = addIds.zip(add).toMutableList()
        if (pending.isNotBlank()) list.add(pendingId to pending.trim())
        return list.filter { it.second.isNotBlank() }
    }

    fun clearAfterSave() {
        close.clear(); add.clear(); addIds.clear(); photos.clear()
        pending = ""; pendingId = newId()
        doneExtra.clear(); doneExtraIds.clear(); pendingDone = ""; pendingDoneId = newId()
    }

    val isEmpty: Boolean
        get() = did.isBlank() && note.isBlank() && add.isEmpty() && photos.isEmpty() && pending.isBlank() &&
            doneExtra.isEmpty() && pendingDone.isBlank()
}

private fun millisOf(date: String, time: String): Long = try {
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse("$date ${time.ifBlank { "12:00" }}")?.time ?: now()
} catch (e: Exception) {
    now()
}

/* --------------------------------------------------------------- экран */

@Composable
fun VisitEditScreen(s: Screen.VisitEdit) {
    val c = LocalAppColors.current
    val dao = Repo.dao
    val projectId = s.projectId
    val key = Drafts.key(projectId, s.appointmentId)
    val f = remember(s) { VisitForm() }
    var ready by remember(s) { mutableStateOf(false) }
    var existing by remember(s) { mutableStateOf<Visit?>(null) }
    var saving by remember { mutableStateOf(false) }
    var askNext by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf<Photo?>(null) }
    var meeting by remember(s) { mutableStateOf<Appointment?>(null) }
    var legacy by remember(s) { mutableStateOf(false) }
    var conflict by remember { mutableStateOf<VisitConflict?>(null) }
    var extraToDelete by remember { mutableStateOf<Int?>(null) }

    val project by watch(projectId, null) { dao.project(projectId) }
    val tasks by watch(projectId, emptyList()) { dao.tasksOf(projectId) }
    val rooms by watch(projectId, emptyList()) { dao.rooms(projectId) }
    val savedPhotos by watch(s.visitId, emptyList()) { dao.photosOfVisit(s.visitId ?: "") }

    LaunchedEffect(s) {
        val vid = s.visitId
        meeting = s.appointmentId?.let { dao.appointmentNow(it) }
        if (vid != null) {
            dao.visitNow(vid)?.let { v ->
                existing = v
                f.fill(VisitDraft(id = v.id, date = v.date, time = v.time, did = v.did, note = v.note))
            }
        } else {
            // По встрече уже есть отчёт — открываем его, а не пустую форму поверх.
            val held = s.appointmentId?.let { dao.visitFor(it) }
            if (held != null) {
                Nav.replace(Screen.VisitEdit(held.id, held.projectId, held.appointmentId))
                return@LaunchedEffect
            }
            val d = Drafts.load(key)
            if (d != null) {
                f.fill(d)
                if (!f.isEmpty) {
                    Platform.api.toast(L.t("draft_restored"))
                    // Черновик прошлой версии мог относиться к другой встрече: просим проверить.
                    legacy = d.ver < 2
                }
            } else {
                meeting?.let { a ->
                    f.date = a.date
                    if (a.start.isNotBlank()) f.time = a.start
                }
            }
        }
        ready = true
    }

    // Черновик пишется при каждом изменении: камера, сворачивание и звонок его не потеряют.
    val snapshot = f.dump()
    LaunchedEffect(snapshot, ready) {
        if (ready && s.visitId == null && existing == null) Drafts.save(key, snapshot)
    }

    fun addPhotoFiles(files: List<File>) {
        if (files.isEmpty()) return
        Busy.start(L.t("loading_photo"))
        appScope.launchIo(
            work = { files.forEach { com.montazh.app.shrinkInPlace(it) }; true },
            done = {
                files.forEach { f.photos.add(it.name) }
                Busy.stop()
            },
        )
    }

    fun save(asUnplanned: Boolean = false) {
        if (saving) return
        saving = true
        val d = f.dump()
        val isNew = existing == null
        // Закрываются только отмеченные на карточке задачи, которые ещё открыты в этом проекте.
        val closeIds = if (isNew) {
            ReportView.toClose(tasks, projectId, Marks.of(projectId, s.card))
        } else {
            emptyList()
        }
        val input = VisitInput(
            visitId = existing?.id ?: d.id,
            projectId = projectId,
            appointmentId = if (asUnplanned) null else (existing?.appointmentId ?: s.appointmentId),
            date = d.date,
            time = d.time,
            did = d.did,
            note = d.note,
            roomId = d.roomId,
            closeIds = closeIds,
            newTasks = f.tasksToSave(),
            photoFiles = d.photos,
            stamp = if (d.date == today()) now() else millisOf(d.date, d.time),
            doneTasks = f.doneToSave(),
        )
        Busy.start(L.t("saving"))
        appScope.launch {
            var problem: VisitConflict? = null
            val result = try {
                VisitSave.save(Repo.db, input)
            } catch (e: VisitConflict) {
                problem = e
                null
            } catch (e: Exception) {
                null
            }
            Busy.stop()
            if (problem != null) {
                // Встреча изменилась: черновик остаётся, мастер решает, что делать.
                saving = false
                conflict = problem
                return@launch
            }
            if (result == null) {
                // Ничего не записано: форма и черновик остаются, можно нажать ещё раз.
                saving = false
                Platform.api.toast(L.t("save_failed"))
                return@launch
            }
            if (s.visitId == null) Drafts.clear(key)
            Marks.remove(projectId, closeIds, s.card)
            legacy = false
            f.clearAfterSave()
            existing = result
            Platform.api.toast(L.t("visit_saved"))
            saving = false
            if (isNew) askNext = true else Nav.back()
        }
    }

    Page(
        title = L.t("visit"),
        backLabel = project?.let { projectLabel(it) } ?: L.t("back"),
        overlay = {
            if (askNext) {
                ConfirmDialog(
                    title = L.t("next_meeting_q"),
                    body = null,
                    confirm = L.t("yes"),
                    dismiss = L.t("no"),
                    onCancel = { askNext = false; Nav.back() },
                ) {
                    askNext = false
                    val p = project
                    if (p != null) {
                        Nav.replace(Screen.CalendarPick(clientId = p.clientId, projectId = p.id))
                    } else {
                        Nav.back()
                    }
                }
            }
            conflict?.let { cf ->
                val held = cf.reason == VisitConflict.Reason.ALREADY_HELD
                val gone = cf.reason == VisitConflict.Reason.PROJECT_MISSING
                ConfirmDialog(
                    title = L.t("conflict_title"),
                    body = L.t(
                        when (cf.reason) {
                            VisitConflict.Reason.MEETING_MISSING -> "conflict_missing"
                            VisitConflict.Reason.CANCELLED -> "conflict_cancelled"
                            VisitConflict.Reason.OTHER_PROJECT -> "conflict_other"
                            VisitConflict.Reason.ALREADY_HELD -> "conflict_held"
                            VisitConflict.Reason.PROJECT_MISSING -> "conflict_project"
                        }
                    ),
                    confirm = L.t(if (held) "open_saved" else if (gone) "back" else "save_unplanned"),
                    dismiss = L.t("cancel"),
                    onCancel = { conflict = null },
                ) {
                    conflict = null
                    when {
                        held -> cf.existingVisitId?.let { Nav.replace(Screen.VisitEdit(it, projectId, s.appointmentId)) }
                        gone -> Nav.dropProject(projectId)
                        else -> save(asUnplanned = true)
                    }
                }
            }
            val ex = existing
            val extra = extraToDelete
            if (askDelete && ex != null && s.visitId != null && extra != null) {
                ConfirmDialog(
                    L.t("del_visit_q"),
                    L.t("del_visit_body") + if (extra > 0) " " + L.f("del_visit_extra", extra) else "",
                    onCancel = { askDelete = false },
                ) {
                    askDelete = false
                    io {
                        try {
                            Deletes.visit(Repo.db, ex.id)
                            Nav.back()
                        } catch (e: Exception) {
                            Platform.api.toast(L.t("save_failed"))
                        }
                    }
                }
            }
            shown?.let { p ->
                PhotoViewer(p, { shown = null }) {
                    val inDraft = p.file in f.photos
                    if (inDraft) {
                        f.photos.remove(p.file)
                        Repo.photoFile(p).delete()
                    } else {
                        io {
                            try {
                                Deletes.photo(Repo.db, p.id)
                            } catch (e: Exception) {
                                Platform.api.toast(L.t("save_failed"))
                            }
                        }
                    }
                    shown = null
                }
            }
        },
    ) {
        if (!ready) return@Page

        // К какой встрече относится отчёт.
        val m = meeting
        Text(
            if (m != null) L.f("report_for", whenLabel(m) + if (m.purpose.isNotBlank()) " · " + m.purpose else "")
            else if (existing?.appointmentId == null) L.t("unplanned_visit") else "",
            fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, color = c.ink,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp),
        )
        if (legacy) {
            Text(
                L.t("legacy_draft"), fontSize = 14.sp, color = c.blocked.fg,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(8.dp))
                    .background(c.blocked.bg).padding(12.dp),
            )
        }

        // Когда.
        SectionLabel(L.t("visit_date"))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(fmtDate(f.date, weekday = true), Modifier.weight(2f)) {
                Platform.api.pickDate(f.date) { f.date = it }
            }
            GhostButton(f.time.ifBlank { "—" }, Modifier.weight(1f)) {
                Platform.api.pickTime(f.time.ifBlank { nowTime() }) { f.time = it }
            }
        }

        val open = tasks.filter { it.closedAt == null }
        val closedHere = existing?.let { v -> ReportView.done(tasks, v.id) } ?: emptyList()
        // Новый отчёт: «Сделано» — то, что сейчас отмечено на карточке проекта.
        val marked = if (existing == null) Marks.of(projectId, s.card) else emptySet()
        val doneOpen = open.filter { it.id in marked }
        val leftOpen = open.filter { it.id !in marked }

        // Сделано сегодня: отмеченное на экране проекта и то, чего не было в списке.
        SectionLabel(if (f.date == today()) L.t("done_today") else L.t("done_in_visit"))
        GroupCard {
            var rows = 0
            closedHere.forEach { t ->
                if (rows++ > 0) Divider1()
                CheckLine(t.text, checked = true, locked = true) {}
            }
            doneOpen.forEach { t ->
                if (rows++ > 0) Divider1()
                // Отмечено на экране проекта — здесь галочку не снять.
                CheckLine(t.text, checked = true, locked = true) {}
            }
            f.doneExtra.forEachIndexed { i, text ->
                if (rows++ > 0) Divider1()
                Row(Modifier.fillMaxWidth().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = c.done.fg, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(text, fontSize = 15.sp, color = c.ink, modifier = Modifier.weight(1f))
                    IconButton(onClick = { f.removeDone(i) }) {
                        Icon(Icons.Default.Close, contentDescription = L.t("delete"), tint = c.mut, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (rows == 0) {
                Text(L.t("nothing_marked"), fontSize = 14.sp, color = c.mut, modifier = Modifier.padding(14.dp))
            }
            Divider1()
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Field(L.t("add_done"), f.pendingDone, Modifier.weight(1f)) { f.pendingDone = it }
                IconButton(onClick = { f.commitDone() }) {
                    Icon(Icons.Default.Add, contentDescription = L.t("add_done"), tint = c.accent)
                }
            }
        }

        // Задачи на следующий раз: что не отметили, плюс новые.
        SectionLabel(L.t("new_tasks"))
        GroupCard {
            var rows = 0
            leftOpen.forEach { t ->
                if (rows++ > 0) Divider1()
                // Просто список: отмечать сделанное можно только на экране проекта.
                Text("• " + t.text, fontSize = 15.sp, color = c.ink, modifier = Modifier.padding(14.dp))
            }
            val createdHere = existing?.let { v -> ReportView.left(tasks, v.id) } ?: emptyList()
            createdHere.forEach { t ->
                if (rows++ > 0) Divider1()
                Text("• " + t.text, fontSize = 15.sp, color = c.ink, modifier = Modifier.padding(14.dp))
            }
            f.add.forEachIndexed { i, text ->
                if (rows++ > 0) Divider1()
                Row(Modifier.fillMaxWidth().padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("• $text", fontSize = 15.sp, color = c.ink, modifier = Modifier.weight(1f))
                    IconButton(onClick = { f.removeAdded(i) }) {
                        Icon(Icons.Default.Close, contentDescription = L.t("delete"), tint = c.mut, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (rows > 0) Divider1()
            Row(
                Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Field(L.t("task_hint"), f.pending, Modifier.weight(1f)) { f.pending = it }
                IconButton(onClick = { f.commitPending() }) {
                    Icon(Icons.Default.Add, contentDescription = L.t("add_task"), tint = c.accent)
                }
            }
        }

        // Старый текст «Что сделали» показываем, только если он уже был записан.
        if (f.did.isNotBlank()) {
            SectionLabel(L.t("did"))
            Field(L.t("did_hint"), f.did, singleLine = false, minLines = 2) { f.did = it }
        }

        // Фото.
        SectionLabel(L.t("photos"))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(L.t("camera"), Modifier.weight(1f)) {
                Platform.api.takePhotos { file -> addPhotoFiles(listOf(file)) }
            }
            GhostButton(L.t("gallery"), Modifier.weight(1f)) {
                Platform.api.pickImages { uris ->
                    Busy.start(L.t("loading_photo"))
                    appScope.launchIo(
                        work = {
                            uris.mapNotNull { uri ->
                                val file = File(Repo.photoDir, newId() + ".jpg")
                                if (Platform.api.copyIn(uri, file)) file else null
                            }
                        },
                        done = { files ->
                            Busy.stop()
                            if (files.size < uris.size) Platform.api.toast(L.t("file_error"))
                            addPhotoFiles(files)
                        },
                    )
                }
            }
        }
        val draftPhotos = f.photos.map { Photo(id = "d_$it", visitId = f.id, projectId = projectId, file = it) }
        val all = savedPhotos + draftPhotos
        if (all.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            all.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { p -> PhotoTile(p, Modifier.weight(1f)) { shown = p } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (rooms.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val options = listOf(L.t("any_room")) + rooms.map { it.name }
            val sel = rooms.indexOfFirst { it.id == f.roomId }.let { if (it < 0) 0 else it + 1 }
            Text(L.t("room_opt"), fontSize = 12.sp, color = c.mut, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
            ToneDropdown(options = options, selected = sel, tone = c.idle, big = true) { i ->
                f.roomId = if (i == 0) null else rooms[i - 1].id
            }
        }

        // Заметка.
        SectionLabel(L.t("note"))
        Field(L.t("note"), f.note, singleLine = false, minLines = 2) { f.note = it }

        Spacer(Modifier.height(20.dp))
        PrimaryButton(L.t("save"), Modifier.fillMaxWidth()) { save() }
        if (s.visitId != null) {
            Spacer(Modifier.height(10.dp))
            GhostButton(L.t("delete"), Modifier.fillMaxWidth(), danger = true) {
                val ex = existing ?: return@GhostButton
                io {
                    extraToDelete = Deletes.visitExtraDone(Repo.db, ex.id)
                    askDelete = true
                }
            }
        }
    }
}

@Composable
private fun CheckLine(text: String, checked: Boolean, locked: Boolean, onToggle: () -> Unit) {
    val c = LocalAppColors.current
    Row(
        Modifier.fillMaxWidth().clickable(enabled = !locked) { onToggle() }
            .defaultMinSize(minHeight = 52.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(24.dp).clip(RoundedCornerShape(7.dp))
                .background(if (checked) c.done.fg else c.idle.bg),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Icons.Default.Check, contentDescription = null, tint = c.surface, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text, fontSize = 15.sp,
            color = c.ink,
            // Сделанное в отчёте не зачёркиваем: это итог визита, его нужно читать.
            textDecoration = null,
            modifier = Modifier.weight(1f),
        )
    }
}

