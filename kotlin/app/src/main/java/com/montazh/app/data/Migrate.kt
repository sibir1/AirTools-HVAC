package com.montazh.app.data

import android.content.Context
import com.montazh.app.legacy.LDb
import com.montazh.app.legacy.LProject
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Переносит данные первой версии (montazh.json) в базу Room.
 * Файлы фото и PDF остаются на месте: папки у старой и новой версии одни и те же.
 * Выполняется один раз; старый файл после переноса переименовывается, а не удаляется.
 */
object Migrate {
    private const val PREF = "migrated_v2"

    suspend fun run(ctx: Context) {
        val prefs = ctx.getSharedPreferences("montazh", Context.MODE_PRIVATE)
        if (prefs.getBoolean(PREF, false)) return
        val src = File(ctx.filesDir, "montazh.json")
        if (!src.exists()) {
            prefs.edit().putBoolean(PREF, true).apply()
            return
        }
        val json = Json { ignoreUnknownKeys = true }
        val db = try {
            json.decodeFromString<LDb>(src.readText())
        } catch (e: Exception) {
            // Файл повреждён: не трогаем его и не помечаем перенос, чтобы не потерять данные.
            return
        }
        val dao = Repo.dao
        db.p.forEach { importProject(dao, it) }
        src.renameTo(File(ctx.filesDir, "montazh.v1.json"))
        prefs.edit().putBoolean(PREF, true).apply()
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private suspend fun importProject(dao: AppDao, lp: LProject) {
        val client = Client(
            first = lp.fn.trim(),
            last = lp.ln.trim(),
            phone = lp.phone.trim(),
            phoneNorm = Logic.normPhone(lp.phone),
            email = lp.email.trim(),
            city = lp.city.trim(),
            street = lp.addr.trim(),
        )
        dao.save(client)

        val anyWorkStarted = lp.works.any { it.s == 1 || it.s == 2 || it.s == 3 }
        val status = when {
            lp.stage >= 4 -> 2
            lp.stage >= 2 || anyWorkStarted -> 1
            else -> 0
        }
        val project = Project(
            clientId = client.id,
            title = lp.model.trim(),
            city = lp.city.trim(),
            street = lp.addr.trim(),
            status = status,
        )
        dao.save(project)

        // Визиты: состоявшиеся — в посещения, будущие — во встречи.
        lp.visits.forEach { lv ->
            if (!lv.done) {
                dao.save(
                    Appointment(
                        clientId = client.id,
                        projectId = project.id,
                        date = lv.date.ifBlank { today() },
                        start = lv.time,
                        purpose = visitPurpose(lv.kind),
                        note = lv.note,
                    )
                )
            }
            if (lv.done || lv.ph.isNotEmpty()) {
                val v = Visit(
                    projectId = project.id,
                    date = lv.date.ifBlank { today() },
                    time = lv.time,
                    did = visitPurpose(lv.kind),
                    note = lv.note,
                )
                dao.save(v)
                lv.ph.forEach { ph ->
                    dao.save(Photo(visitId = v.id, projectId = project.id, file = ph.file, caption = tagCaption(ph.tg)))
                }
            }
        }

        // Работы становятся задачами «Осталось сделать».
        lp.works.forEach { w ->
            dao.save(
                TaskItem(
                    projectId = project.id,
                    text = w.n,
                    closedAt = if (w.s == 3) now() else null,
                )
            )
        }

        // Фото и заметки работ, журнал — в одно служебное посещение, чтобы ничего не пропало.
        val workPhotos = lp.works.flatMap { w -> w.ph.map { w.n to it } }
        val workNotes = lp.works.filter { it.note.isNotBlank() }.joinToString("\n") { "${it.n}: ${it.note}" }
        val logText = lp.log.take(60).joinToString("\n") { it.x }
        if (workPhotos.isNotEmpty() || workNotes.isNotBlank() || logText.isNotBlank()) {
            val v = Visit(
                projectId = project.id,
                date = today(),
                did = "Перенесено из первой версии приложения",
                note = listOf(workNotes, logText).filter { it.isNotBlank() }.joinToString("\n\n"),
            )
            dao.save(v)
            workPhotos.forEach { (workName, ph) ->
                dao.save(
                    Photo(
                        visitId = v.id,
                        projectId = project.id,
                        file = ph.file,
                        caption = "$workName, ${tagCaption(ph.tg)}",
                    )
                )
            }
        }

        // Материалы проекта и работ.
        (lp.mat + lp.works.flatMap { it.mat }).forEach { m ->
            val (qty, unit) = Logic.splitQty(m.q)
            dao.save(
                Material(
                    projectId = project.id,
                    name = m.n,
                    unit = unit,
                    required = qty,
                    delivered = if (m.s >= 2) qty else 0.0,
                )
            )
        }

        // Документы.
        lp.draws.forEach { d ->
            dao.save(
                Doc(
                    projectId = project.id,
                    category = when (d.kind) {
                        1, 2 -> 0
                        0 -> 1
                        else -> 2
                    },
                    title = d.name.ifBlank { "PDF" },
                    file = d.file,
                )
            )
        }
    }

    private fun visitPurpose(kind: Int) = when (kind) {
        1 -> "Монтаж"
        2 -> "Доделка"
        3 -> "Сервис"
        else -> "Замер"
    }

    private fun tagCaption(tg: Int) = when (tg) {
        1 -> "во время работы"
        2 -> "после"
        else -> "до начала"
    }
}
