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
            // Для встречи посещение только одно: если оно уже есть, пишем в него.
            val linked = input.appointmentId?.let { dao.visitFor(it) }
            val current = linked ?: dao.visitNow(input.visitId)
            val v = (current ?: Visit(id = input.visitId, projectId = input.projectId, appointmentId = input.appointmentId, date = input.date))
                .copy(date = input.date, time = input.time, did = input.did.trim(), note = input.note.trim())
            dao.save(v)

            input.appointmentId?.let { dao.appointmentNow(it) }?.let { a ->
                if (a.status != 1) dao.save(a.copy(status = 1))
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
