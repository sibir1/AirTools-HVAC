package com.montazh.app.data

import androidx.room.withTransaction

/**
 * Удаления одной транзакцией. Внутри транзакции собираются файлы и напоминания
 * и ставятся в очередь [Cleanup]; сами файлы стираются только после фиксации.
 * [beforeCommit] нужен автопроверкам, чтобы изобразить сбой в конце записи.
 */
object Deletes {

    /** Что удалится вместе с проектом — для текста подтверждения. */
    data class ProjectImpact(val meetings: Int, val reports: Int, val photos: Int, val docs: Int)

    suspend fun projectImpact(db: AppDb, projectId: String): ProjectImpact {
        val dao = db.dao()
        return ProjectImpact(
            meetings = dao.appointmentsOfNow(projectId).size,
            reports = dao.visitsOfNow(projectId).size,
            photos = dao.photosOfNow(projectId).size,
            docs = dao.docsOfNow(projectId).size,
        )
    }

    /** Проект вместе с его встречами. Встречи клиента без объекта и других объектов остаются. */
    suspend fun project(db: AppDb, projectId: String, beforeCommit: (suspend () -> Unit)? = null) {
        val dao = db.dao()
        db.withTransaction {
            val p = dao.projectNow(projectId) ?: return@withTransaction
            Cleanup.enqueue(projectQueue(dao, projectId))
            dao.deleteAppointmentsOf(projectId)
            dao.delete(p) // комнаты, посещения, фото, задачи, материалы, документы — каскадом
            beforeCommit?.invoke()
        }
        Cleanup.run()
    }

    /** Клиент со всеми проектами и встречами. */
    suspend fun client(db: AppDb, clientId: String, beforeCommit: (suspend () -> Unit)? = null) {
        val dao = db.dao()
        db.withTransaction {
            val c = dao.clientNow(clientId) ?: return@withTransaction
            val items = mutableListOf<String>()
            dao.projectsOfNow(clientId).forEach { items += projectQueue(dao, it.id) }
            dao.appointmentsOfClientNow(clientId).forEach { items += Cleanup.remind(it.id) }
            Cleanup.enqueue(items)
            dao.delete(c)
            beforeCommit?.invoke()
        }
        Cleanup.run()
    }

    private suspend fun projectQueue(dao: AppDao, projectId: String): List<String> =
        dao.photosOfNow(projectId).map { Cleanup.photo(it.file) } +
            dao.docsOfNow(projectId).map { Cleanup.doc(it.file) } +
            dao.appointmentsOfNow(projectId).map { Cleanup.remind(it.id) }

    /** Сколько «сделанного сверх списка» удалится вместе с отчётом. */
    suspend fun visitExtraDone(db: AppDb, visitId: String): Int =
        db.dao().tasksOfVisitNow(visitId).count { it.createdVisitId == visitId && it.closedVisitId == visitId }

    /**
     * Отчёт о выезде. Правила для задач:
     * - существовала раньше и закрыта этим отчётом — снова открыта;
     * - создана в этом отчёте и открыта, или закрыта позже — остаётся, ссылка на отчёт снимается;
     * - добавлена в этом отчёте сразу выполненной — удаляется вместе с отчётом.
     * Встреча, проведённая этим отчётом, снова становится запланированной.
     */
    suspend fun visit(db: AppDb, visitId: String, beforeCommit: (suspend () -> Unit)? = null) {
        val dao = db.dao()
        db.withTransaction {
            val v = dao.visitNow(visitId) ?: return@withTransaction
            dao.tasksOfVisitNow(v.id).forEach { t ->
                val createdHere = t.createdVisitId == v.id
                val closedHere = t.closedVisitId == v.id
                when {
                    createdHere && closedHere -> dao.delete(t)
                    closedHere -> dao.save(t.copy(closedAt = null, closedVisitId = null))
                    createdHere -> dao.save(t.copy(createdVisitId = null))
                }
            }
            v.appointmentId?.let { dao.appointmentNow(it) }?.let { a ->
                if (a.status == 1) dao.save(a.copy(status = 0))
            }
            val photos = dao.photosOfVisitNow(v.id)
            Cleanup.enqueue(photos.map { Cleanup.photo(it.file) })
            photos.forEach { dao.delete(it) }
            dao.delete(v)
            beforeCommit?.invoke()
        }
        Cleanup.run()
    }

    suspend fun photo(db: AppDb, photoId: String) {
        val dao = db.dao()
        db.withTransaction {
            val p = dao.photoNow(photoId) ?: return@withTransaction
            Cleanup.enqueue(listOf(Cleanup.photo(p.file)))
            dao.delete(p)
        }
        Cleanup.run()
    }

    suspend fun doc(db: AppDb, docId: String, beforeCommit: (suspend () -> Unit)? = null) {
        val dao = db.dao()
        db.withTransaction {
            val d = dao.docNow(docId) ?: return@withTransaction
            Cleanup.enqueue(listOf(Cleanup.doc(d.file)))
            dao.delete(d)
            beforeCommit?.invoke()
        }
        Cleanup.run()
    }
}
