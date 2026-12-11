package com.montazh.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import com.montazh.app.ui.VisitDraft
import com.montazh.app.ui.VisitForm
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Сохранение результата выезда на настоящей базе Room (в памяти). */
@RunWith(RobolectricTestRunner::class)
class VisitSaveTest {
    private lateinit var db: AppDb
    private lateinit var dao: AppDao
    private val client = Client(first = "Иван", last = "Петров", phone = "050-123-4567")
    private val project = Project(clientId = client.id, city = "Хайфа", street = "Герцль", house = "10", apt = "5")

    @Before
    fun setUp() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries().build()
        dao = db.dao()
        dao.save(client)
        dao.save(project)
    }

    @After
    fun tearDown() = db.close()

    private fun input(
        visitId: String,
        appointmentId: String? = null,
        close: List<String> = emptyList(),
        add: List<Pair<String, String>> = emptyList(),
        photos: List<String> = emptyList(),
    ) = VisitInput(
        visitId = visitId, projectId = project.id, appointmentId = appointmentId,
        date = "2026-12-10", time = "10:00", did = "Проложили трассу", note = "",
        roomId = null, closeIds = close, newTasks = add, photoFiles = photos, stamp = 1_000L,
    )

    @Test
    fun pendingTextBecomesOneTask() = runBlocking {
        // Мастер ввёл текст и не нажал «+».
        val f = VisitForm()
        f.pending = "Привезти дренаж"
        dao.let { VisitSave.save(db, input(f.id, add = f.tasksToSave())) }
        val tasks = dao.tasksOfNow(project.id)
        assertEquals(listOf("Привезти дренаж"), tasks.map { it.text })
    }

    @Test
    fun plusLineAndPendingLineBothSavedOnce() = runBlocking {
        val f = VisitForm()
        f.pending = "Купить кронштейны"
        f.commitPending()
        assertEquals("", f.pending)
        f.pending = "Привезти дренаж"
        val inp = input(f.id, add = f.tasksToSave())
        VisitSave.save(db, inp)
        VisitSave.save(db, inp) // повтор того же результата
        val texts = dao.tasksOfNow(project.id).map { it.text }.sorted()
        assertEquals(listOf("Купить кронштейны", "Привезти дренаж"), texts)
    }

    @Test
    fun draftSurvivesRoundTripAndOldDraftsLoad() {
        val f = VisitForm()
        f.pending = "Привезти дренаж"
        val json = Json { ignoreUnknownKeys = true }
        val back = json.decodeFromString(VisitDraft.serializer(), json.encodeToString(VisitDraft.serializer(), f.dump()))
        val g = VisitForm().also { it.fill(back) }
        assertEquals("Привезти дренаж", g.pending)
        assertEquals(f.pendingId, g.pendingId)

        // Черновик из прошлой версии: полей addIds и pending в нём нет.
        val old = json.decodeFromString(VisitDraft.serializer(), """{"id":"v1","date":"2026-12-10","add":["Трасса"]}""")
        val h = VisitForm().also { it.fill(old) }
        assertEquals("", h.pending)
        assertEquals(1, h.tasksToSave().size)
    }

    @Test
    fun failureLeavesNothingAndRetrySavesOnce() = runBlocking {
        val appt = Appointment(clientId = client.id, projectId = project.id, date = "2026-12-10", start = "09:00")
        val old = TaskItem(projectId = project.id, text = "Старая задача")
        dao.save(appt)
        dao.save(old)
        val inp = input(
            visitId = "visit-1", appointmentId = appt.id, close = listOf(old.id),
            add = listOf("t-new" to "Новая задача"), photos = listOf("a.jpg", "b.jpg"),
        )

        // Сбой в самом конце записи.
        try {
            VisitSave.save(db, inp) { throw IllegalStateException("диск полон") }
        } catch (e: IllegalStateException) {
        }
        assertEquals(0, dao.appointmentNow(appt.id)!!.status)
        assertNull(dao.taskNow(old.id)!!.closedAt)
        assertNull(dao.visitFor(appt.id))
        assertEquals(1, dao.tasksOfNow(project.id).size)
        assertEquals(0, dao.photosOfVisitNow("visit-1").size)

        // Повтор: всё записано.
        VisitSave.save(db, inp)
        // И ещё раз — как будто приложение упало между записью и очисткой черновика.
        VisitSave.save(db, inp)

        assertEquals(1, dao.appointmentNow(appt.id)!!.status)
        assertTrue(dao.taskNow(old.id)!!.closedAt != null)
        assertEquals(1, dao.visitsOfNow(project.id).size)
        assertEquals(1, dao.tasksOfNow(project.id).count { it.text == "Новая задача" })
        assertEquals(listOf("a.jpg", "b.jpg"), dao.photosOfVisitNow("visit-1").map { it.file }.sorted())
    }

    @Test
    fun secondReportForHeldMeetingDoesNotOverwriteFirst() = runBlocking {
        val appt = Appointment(clientId = client.id, projectId = project.id, date = "2026-12-10")
        dao.save(appt)
        VisitSave.save(db, input("visit-a", appointmentId = appt.id))
        // Новый пустой отчёт по той же встрече не должен затереть записанный.
        val empty = input("visit-b", appointmentId = appt.id).copy(did = "")
        val e = runCatching { VisitSave.save(db, empty) }.exceptionOrNull() as? VisitConflict
        assertEquals(VisitConflict.Reason.ALREADY_HELD, e?.reason)
        assertEquals("visit-a", e?.existingVisitId)
        assertEquals(1, dao.visitsOfNow(project.id).size)
        assertEquals("Проложили трассу", dao.visitNow("visit-a")!!.did)
    }

    @Test
    fun unplannedVisitSavedTwiceIsOneVisit() = runBlocking {
        val inp = input("walk-in", add = listOf("t1" to "Доделать дренаж"), photos = listOf("c.jpg"))
        VisitSave.save(db, inp)
        VisitSave.save(db, inp)
        assertEquals(1, dao.visitsOfNow(project.id).size)
        assertEquals(1, dao.tasksOfNow(project.id).size)
        assertEquals(1, dao.photosOfVisitNow("walk-in").size)
    }

    @Test
    fun extraDoneWorkSavedClosedOnce() = runBlocking {
        val inp = input("v-extra").copy(doneTasks = listOf("d1" to "Заменил кабель питания"))
        VisitSave.save(db, inp)
        VisitSave.save(db, inp)
        val list = dao.tasksOfNow(project.id).filter { it.text == "Заменил кабель питания" }
        assertEquals(1, list.size)
        assertTrue(list[0].closedAt != null)
        assertEquals("v-extra", list[0].closedVisitId)
    }
}
