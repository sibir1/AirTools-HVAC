package com.montazh.app.data

import androidx.room.withTransaction

/**
 * Всё, что мастер записал о выезде. Идентификаторы задач и фото назначаются
 * заранее и хранятся в черновике, поэтому повторное сохранение того же
 * результата обновляет те же строки, а не создаёт новые.
 */
data class VisitInput(
    val visitId: String,
    val projectId: String,
    val appointmentId: String?,
    val date: String,
    val time: String,
    val did: String,
    val note: String,
    val roomId: String?,
    /** Задачи, которые закрыли на этом выезде. */
    val closeIds: List<String>,
    /** Новые задачи: id → текст. */
    val newTasks: List<Pair<String, String>>,
    /** Файлы фото, уже лежащие в папке photos. */
    val photoFiles: List<String>,
    /** Время закрытия задач и съёмки. */
    val stamp: Long,
    /** Сделанное сверх списка: id → текст. Записывается сразу закрытой задачей. */
    val doneTasks: List<Pair<String, String>> = emptyList(),
)

/** Отчёт нельзя привязать к выбранной встрече. Черновик при этом не теряется. */
class VisitConflict(val reason: Reason, val existingVisitId: String? = null) : Exception(reason.name) {
    enum class Reason {
        /** Проекта больше нет. */
        PROJECT_MISSING,
        /** Встречу удалили. */
        MEETING_MISSING,
        /** Встреча другого клиента или другого объекта. */
        OTHER_PROJECT,
        /** Встреча отменена. */
        CANCELLED,
        /** По встрече уже есть другой отчёт. */
        ALREADY_HELD,
    }
}

object VisitSave {
    fun photoId(visitId: String, file: String) = "$visitId~$file"

    /**
     * Одна транзакция: посещение, статус встречи, задачи, фото, отметка проекта.
     * Если что-то упало — в базе не меняется ничего.
     * [beforeCommit] нужен только автопроверкам, чтобы изобразить сбой в конце записи.
     * Возвращает посещение, которое оказалось в базе.
     */
    suspend fun save(db: AppDb, input: VisitInput, beforeCommit: (suspend () -> Unit)? = null): Visit {
        val dao = db.dao()
        return db.withTransaction {
            val project = dao.projectNow(input.projectId) ?: throw VisitConflict(VisitConflict.Reason.PROJECT_MISSING)
            // Проверяем, что отчёт закрывает именно ту встречу, которую выбрали, и что её можно закрыть.
            val meeting = input.appointmentId?.let { aid ->
                val a = dao.appointmentNow(aid) ?: throw VisitConflict(VisitConflict.Reason.MEETING_MISSING)
                if (a.clientId != project.clientId || (a.projectId != null && a.projectId != input.projectId)) {
                    throw VisitConflict(VisitConflict.Reason.OTHER_PROJECT)
                }
                val linked = dao.visitFor(aid)
                // У встречи уже есть другой отчёт — не затираем его новым.
                if (linked != null && linked.id != input.visitId) {
                    throw VisitConflict(VisitConflict.Reason.ALREADY_HELD, linked.id)
                }
                if (a.status == 2 && linked == null) throw VisitConflict(VisitConflict.Reason.CANCELLED)
                a
            }
            val current = dao.visitNow(input.visitId)
            if (current != null && current.projectId != input.projectId) throw VisitConflict(VisitConflict.Reason.OTHER_PROJECT)
            val v = (current ?: Visit(id = input.visitId, projectId = input.projectId, appointmentId = input.appointmentId, date = input.date))
                .copy(date = input.date, time = input.time, did = input.did.trim(), note = input.note.trim())
            dao.save(v)

            if (meeting != null && (meeting.status != 1 || meeting.projectId == null)) {
                dao.save(meeting.copy(status = 1, projectId = input.projectId))
            }

            input.closeIds.forEach { id ->
                val t = dao.taskNow(id)
                if (t != null && t.projectId == input.projectId && t.closedAt == null) {
                    dao.save(t.copy(closedAt = input.stamp, closedVisitId = v.id))
                }
            }

            input.newTasks.forEach { (id, raw) ->
                val text = raw.trim()
                if (text.isEmpty()) return@forEach
                val old = dao.taskNow(id)
                if (old == null) {
                    dao.save(TaskItem(id = id, projectId = input.projectId, text = text, createdVisitId = v.id))
                } else if (old.text != text) {
                    dao.save(old.copy(text = text))
                }
            }

            input.doneTasks.forEach { (id, raw) ->
                val text = raw.trim()
                if (text.isEmpty() || dao.taskNow(id) != null) return@forEach
                dao.save(
                    TaskItem(
                        id = id, projectId = input.projectId, text = text, createdVisitId = v.id,
                        closedVisitId = v.id, createdAt = input.stamp, closedAt = input.stamp,
                    )
                )
            }

            input.photoFiles.forEach { file ->
                val id = photoId(v.id, file)
                if (dao.photoNow(id) == null) {
                    dao.save(Photo(id = id, visitId = v.id, projectId = input.projectId, roomId = input.roomId, file = file, takenAt = input.stamp))
                }
            }

            dao.touch(input.projectId)
            beforeCommit?.invoke()
            v
        }
    }
}

/** Единые правила, что показывать в отчёте и в журнале. */
object ReportView {
    /** «Сделано» в отчёте: всё, что закрыто именно им. */
    fun done(tasks: List<TaskItem>, visitId: String) = tasks.filter { it.closedVisitId == visitId }

    /** «Осталось» после выезда: созданное им и не закрытое им же. Закрытое позже остаётся в истории. */
    fun left(tasks: List<TaskItem>, visitId: String) =
        tasks.filter { it.createdVisitId == visitId && it.closedVisitId != visitId }

    /** Что закроет новый отчёт: отмеченные на карточке задачи, которые ещё открыты в этом проекте. */
    fun toClose(tasks: List<TaskItem>, projectId: String, marked: Set<String>) =
        tasks.filter { it.projectId == projectId && it.closedAt == null && it.id in marked }.map { it.id }
}
