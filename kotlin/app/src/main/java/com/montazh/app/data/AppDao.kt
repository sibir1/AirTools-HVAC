package com.montazh.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AppDao {

    /* ---------- клиенты ---------- */

    @Query("SELECT * FROM clients ORDER BY first COLLATE NOCASE, last COLLATE NOCASE")
    abstract fun clients(): Flow<List<Client>>

    @Query("SELECT * FROM clients WHERE id = :id")
    abstract fun client(id: String): Flow<Client?>

    @Query("SELECT * FROM clients WHERE id = :id")
    abstract suspend fun clientNow(id: String): Client?

    @Query("SELECT * FROM clients WHERE phoneNorm = :norm AND phoneNorm != ''")
    abstract suspend fun clientsByPhone(norm: String): List<Client>

    @Upsert
    abstract suspend fun save(c: Client)

    @Delete
    abstract suspend fun delete(c: Client)

    /* ---------- проекты ---------- */

    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    abstract fun projects(): Flow<List<Project>>

    @Query("SELECT * FROM projects WHERE id = :id")
    abstract fun project(id: String): Flow<Project?>

    @Query("SELECT * FROM projects WHERE id = :id")
    abstract suspend fun projectNow(id: String): Project?

    @Query("SELECT * FROM projects WHERE clientId = :clientId ORDER BY updatedAt DESC")
    abstract fun projectsOf(clientId: String): Flow<List<Project>>

    @Upsert
    abstract suspend fun save(p: Project)

    @Delete
    abstract suspend fun delete(p: Project)

    @Query("UPDATE projects SET updatedAt = :t WHERE id = :id")
    abstract suspend fun touch(id: String, t: Long = now())

    /* ---------- комнаты ---------- */

    @Query("SELECT * FROM rooms WHERE projectId = :projectId ORDER BY sort, rowid")
    abstract fun rooms(projectId: String): Flow<List<RoomItem>>

    @Upsert
    abstract suspend fun save(r: RoomItem)

    @Delete
    abstract suspend fun delete(r: RoomItem)

    /* ---------- встречи ---------- */

    @Query("SELECT * FROM appointments ORDER BY date, start")
    abstract fun appointments(): Flow<List<Appointment>>

    @Query("SELECT * FROM appointments WHERE id = :id")
    abstract fun appointment(id: String): Flow<Appointment?>

    @Query("SELECT * FROM appointments WHERE id = :id")
    abstract suspend fun appointmentNow(id: String): Appointment?

    @Query("SELECT * FROM appointments WHERE projectId = :projectId ORDER BY date, start")
    abstract fun appointmentsOf(projectId: String): Flow<List<Appointment>>

    @Query("SELECT * FROM appointments WHERE clientId = :clientId ORDER BY date, start")
    abstract fun appointmentsOfClient(clientId: String): Flow<List<Appointment>>

    @Upsert
    abstract suspend fun save(a: Appointment)

    @Delete
    abstract suspend fun delete(a: Appointment)

    /* ---------- посещения ---------- */

    @Query("SELECT * FROM visits WHERE projectId = :projectId ORDER BY date DESC, time DESC")
    abstract fun visitsOf(projectId: String): Flow<List<Visit>>

    @Query("SELECT * FROM visits WHERE id = :id")
    abstract fun visit(id: String): Flow<Visit?>

    @Query("SELECT * FROM visits WHERE id = :id")
    abstract suspend fun visitNow(id: String): Visit?

    @Query("SELECT * FROM visits WHERE projectId = :projectId")
    abstract suspend fun visitsOfNow(projectId: String): List<Visit>

    @Query("SELECT * FROM visits WHERE appointmentId = :appointmentId")
    abstract suspend fun visitFor(appointmentId: String): Visit?

    @Upsert
    abstract suspend fun save(v: Visit)

    @Delete
    abstract suspend fun delete(v: Visit)

    /* ---------- задачи ---------- */

    @Query("SELECT * FROM tasks WHERE projectId = :projectId ORDER BY createdAt")
    abstract fun tasksOf(projectId: String): Flow<List<TaskItem>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    abstract suspend fun taskNow(id: String): TaskItem?

    @Query("SELECT * FROM tasks WHERE projectId = :projectId")
    abstract suspend fun tasksOfNow(projectId: String): List<TaskItem>

    @Query("SELECT * FROM photos WHERE id = :id")
    abstract suspend fun photoNow(id: String): Photo?

    @Query("SELECT * FROM tasks")
    abstract fun tasks(): Flow<List<TaskItem>>

    @Upsert
    abstract suspend fun save(t: TaskItem)

    @Delete
    abstract suspend fun delete(t: TaskItem)

    /* ---------- материалы ---------- */

    @Query("SELECT * FROM materials WHERE projectId = :projectId ORDER BY createdAt")
    abstract fun materialsOf(projectId: String): Flow<List<Material>>

    @Query("SELECT * FROM materials")
    abstract fun materials(): Flow<List<Material>>

    @Upsert
    abstract suspend fun save(m: Material)

    @Delete
    abstract suspend fun delete(m: Material)

    /* ---------- фото ---------- */

    @Query("SELECT * FROM photos WHERE projectId = :projectId ORDER BY takenAt DESC")
    abstract fun photosOf(projectId: String): Flow<List<Photo>>

    @Query("SELECT * FROM photos WHERE visitId = :visitId ORDER BY takenAt")
    abstract fun photosOfVisit(visitId: String): Flow<List<Photo>>

    @Query("SELECT * FROM photos WHERE projectId = :projectId")
    abstract suspend fun photosOfNow(projectId: String): List<Photo>

    @Query("SELECT * FROM photos WHERE visitId = :visitId")
    abstract suspend fun photosOfVisitNow(visitId: String): List<Photo>

    @Upsert
    abstract suspend fun save(ph: Photo)

    @Delete
    abstract suspend fun delete(ph: Photo)

    /* ---------- документы ---------- */

    @Query("SELECT * FROM documents WHERE projectId = :projectId ORDER BY category, date DESC, createdAt DESC")
    abstract fun docsOf(projectId: String): Flow<List<Doc>>

    @Query("SELECT * FROM documents WHERE id = :id")
    abstract suspend fun docNow(id: String): Doc?

    @Query("SELECT * FROM documents WHERE projectId = :projectId")
    abstract suspend fun docsOfNow(projectId: String): List<Doc>

    @Upsert
    abstract suspend fun save(d: Doc)

    @Delete
    abstract suspend fun delete(d: Doc)

    /* ---------- сметы ---------- */

    @Query("SELECT * FROM quotes WHERE projectId = :projectId ORDER BY createdAt")
    abstract fun quotesOf(projectId: String): Flow<List<Quote>>

    @Query("SELECT * FROM quote_revisions WHERE quoteId = :quoteId ORDER BY rev")
    abstract fun revisionsOf(quoteId: String): Flow<List<QuoteRevision>>

    @Upsert
    abstract suspend fun save(q: Quote)

    @Upsert
    abstract suspend fun save(r: QuoteRevision)

    /* ---------- для удаления и очистки ---------- */

    @Query("SELECT COUNT(*) FROM photos WHERE file = :file")
    abstract suspend fun photoFileUses(file: String): Int

    @Query("SELECT COUNT(*) FROM documents WHERE file = :file")
    abstract suspend fun docFileUses(file: String): Int

    @Query("SELECT * FROM appointments WHERE projectId = :projectId")
    abstract suspend fun appointmentsOfNow(projectId: String): List<Appointment>

    @Query("SELECT * FROM appointments WHERE clientId = :clientId")
    abstract suspend fun appointmentsOfClientNow(clientId: String): List<Appointment>

    @Query("DELETE FROM appointments WHERE projectId = :projectId")
    abstract suspend fun deleteAppointmentsOf(projectId: String)

    @Query("SELECT * FROM projects WHERE clientId = :clientId")
    abstract suspend fun projectsOfNow(clientId: String): List<Project>

    @Query("SELECT * FROM tasks WHERE createdVisitId = :visitId OR closedVisitId = :visitId")
    abstract suspend fun tasksOfVisitNow(visitId: String): List<TaskItem>

    @Query("SELECT * FROM appointments")
    abstract suspend fun appointmentsNow(): List<Appointment>

    /* ---------- служебное ---------- */

    @Query("SELECT COUNT(*) FROM clients")
    abstract suspend fun clientCount(): Int

    @Transaction
    open suspend fun closeAppointmentWithVisit(a: Appointment, v: Visit) {
        save(v)
        save(a.copy(status = 1))
    }
}
