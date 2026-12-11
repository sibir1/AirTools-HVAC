package com.montazh.app.data

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * Приёмка пунктов 1–3, 5 и 6 аудита 2.8 на настоящей базе Room (в памяти)
 * и настоящих файлах во временной папке приложения.
 */
@RunWith(RobolectricTestRunner::class)
class IntegrityTest {
    private lateinit var db: AppDb
    private lateinit var dao: AppDao
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val client = Client(first = "Иван", last = "Петров")
    private val flatA = Project(clientId = client.id, street = "Герцль", house = "10", apt = "5")
    private val flatB = Project(clientId = client.id, street = "Герцль", house = "10", apt = "7")
    private val cancelled = mutableListOf<String>()
    private val draftPhotos = mutableSetOf<String>()

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries().build()
        Repo.use(db, ctx)
        dao = db.dao()
        File(Repo.filesDir, "cleanup-queue.txt").delete()
        Cleanup.protectedPhotos = { draftPhotos.toSet() }
        Cleanup.cancelReminder = { cancelled += it }
        dao.save(client)
        dao.save(flatA)
        dao.save(flatB)
    }

    @After
    fun tearDown() {
        Cleanup.deleteFile = { it.delete() }
        db.close()
    }

    private fun input(visitId: String, projectId: String = flatA.id, appointmentId: String? = null) = VisitInput(
        visitId = visitId, projectId = projectId, appointmentId = appointmentId,
        date = "2026-12-10", time = "11:00", did = "", note = "", roomId = null,
        closeIds = emptyList(), newTasks = emptyList(), photoFiles = emptyList(), stamp = 1_000L,
    )

    private fun photoFile(name: String) = File(Repo.photoDir, name).also { it.writeText("jpg") }
    private fun docFile(name: String) = File(Repo.docDir, name).also { it.writeText("pdf") }

    /* ------------------------------------------------ 1. выбранная встреча */

    @Test
    fun reportClosesOnlyTheChosenMeeting() = runBlocking {
        val morning = Appointment(clientId = client.id, projectId = flatA.id, date = "2026-12-10", start = "09:00")
        val evening = Appointment(clientId = client.id, projectId = flatA.id, date = "2026-12-10", start = "16:00")
        dao.save(morning)
        dao.save(evening)

        VisitSave.save(db, input("v-morning", appointmentId = morning.id))
        VisitSave.save(db, input("v-morning", appointmentId = morning.id)) // повторное «Сохранить»
        assertEquals(1, dao.appointmentNow(morning.id)!!.status)
        assertEquals(0, dao.appointmentNow(evening.id)!!.status)
        assertEquals(1, dao.visitsOfNow(flatA.id).size)

        // Внеплановый выезд не трогает запланированные встречи.
        VisitSave.save(db, input("v-walkin"))
        assertEquals(0, dao.appointmentNow(evening.id)!!.status)
        assertNull(dao.visitNow("v-walkin")!!.appointmentId)

        // Вторая встреча — своим отчётом.
        VisitSave.save(db, input("v-evening", appointmentId = evening.id))
        assertEquals(1, dao.appointmentNow(evening.id)!!.status)
        assertEquals("v-morning", dao.visitFor(morning.id)!!.id)
        assertEquals(3, dao.visitsOfNow(flatA.id).size)
    }

    @Test
    fun meetingOfAnotherSiteOrCancelledIsRefused() = runBlocking {
        val other = Appointment(clientId = client.id, projectId = flatB.id, date = "2026-12-10")
        val cancelledMeeting = Appointment(clientId = client.id, projectId = flatA.id, date = "2026-12-10", status = 2)
        dao.save(other)
        dao.save(cancelledMeeting)
        val r1 = runCatching { VisitSave.save(db, input("v1", appointmentId = other.id)) }.exceptionOrNull() as? VisitConflict
        assertEquals(VisitConflict.Reason.OTHER_PROJECT, r1?.reason)
        val r2 = runCatching { VisitSave.save(db, input("v2", appointmentId = cancelledMeeting.id)) }.exceptionOrNull() as? VisitConflict
        assertEquals(VisitConflict.Reason.CANCELLED, r2?.reason)
        val r3 = runCatching { VisitSave.save(db, input("v3", appointmentId = "нет-такой")) }.exceptionOrNull() as? VisitConflict
        assertEquals(VisitConflict.Reason.MEETING_MISSING, r3?.reason)
        assertEquals(0, dao.visitsOfNow(flatA.id).size)
        assertEquals(0, dao.appointmentNow(other.id)!!.status)
    }

    @Test
    fun meetingWithoutSiteGetsTheReportSite() = runBlocking {
        val loose = Appointment(clientId = client.id, date = "2026-12-10")
        dao.save(loose)
        VisitSave.save(db, input("v1", appointmentId = loose.id))
        val a = dao.appointmentNow(loose.id)!!
        assertEquals(1, a.status)
        assertEquals(flatA.id, a.projectId)
    }

    /* ------------------------------------------------ 2. удаление проекта */

    @Test
    fun deletingProjectRemovesOnlyItsMeetingsAndFiles() = runBlocking {
        val a1 = Appointment(clientId = client.id, projectId = flatA.id, date = "2026-12-20")
        val a2 = Appointment(clientId = client.id, projectId = flatA.id, date = "2026-12-21")
        val b1 = Appointment(clientId = client.id, projectId = flatB.id, date = "2026-12-22")
        val loose = Appointment(clientId = client.id, date = "2026-12-23")
        listOf(a1, a2, b1, loose).forEach { dao.save(it) }
        val fa = photoFile("a.jpg")
        val fb = photoFile("b.jpg")
        val da = docFile("a.pdf")
        VisitSave.save(db, input("va").copy(photoFiles = listOf("a.jpg")))
        VisitSave.save(db, input("vb", projectId = flatB.id).copy(photoFiles = listOf("b.jpg")))
        dao.save(Doc(projectId = flatA.id, title = "Смета", file = "a.pdf"))

        val impact = Deletes.projectImpact(db, flatA.id)
        assertEquals(Deletes.ProjectImpact(meetings = 2, reports = 1, photos = 1, docs = 1), impact)

        Deletes.project(db, flatA.id)

        assertNull(dao.projectNow(flatA.id))
        assertNull(dao.appointmentNow(a1.id))
        assertNull(dao.appointmentNow(a2.id))
        assertNotNull(dao.appointmentNow(b1.id))
        assertNotNull(dao.appointmentNow(loose.id))
        assertNotNull(dao.projectNow(flatB.id))
        assertEquals(setOf(a1.id, a2.id), cancelled.toSet())
        assertFalse(fa.exists())
        assertFalse(da.exists())
        assertTrue(fb.exists())
        assertTrue(Cleanup.pending().isEmpty())
    }

    @Test
    fun failedProjectDeleteKeepsEverything() = runBlocking {
        val a1 = Appointment(clientId = client.id, projectId = flatA.id, date = "2026-12-20")
        dao.save(a1)
        val fa = photoFile("a.jpg")
        VisitSave.save(db, input("va").copy(photoFiles = listOf("a.jpg")))

        runCatching { Deletes.project(db, flatA.id) { throw IllegalStateException("сбой") } }
        assertNotNull(dao.projectNow(flatA.id))
        assertNotNull(dao.appointmentNow(a1.id))
        assertEquals(1, dao.photosOfNow(flatA.id).size)
        // Перезапуск: очередь обрабатывается, но файлы ещё нужны записям — не трогаем.
        Cleanup.run()
        assertTrue(fa.exists())
        assertTrue(cancelled.isEmpty())
        assertTrue(Cleanup.pending().isEmpty())
    }

    /* ------------------------------------------------ 3. удаление отчёта */

    @Test
    fun deletingReportRestoresConsistentHistory() = runBlocking {
        val meeting = Appointment(clientId = client.id, projectId = flatA.id, date = "2026-12-10")
        dao.save(meeting)
        val before = TaskItem(id = "before", projectId = flatA.id, text = "Было раньше")
        dao.save(before)
        // Отчёт А: закрыл «before», оставил две задачи, добавил выполненное сверх списка.
        VisitSave.save(
            db,
            input("A", appointmentId = meeting.id).copy(
                closeIds = listOf("before"),
                newTasks = listOf("left-open" to "Осталась открытой", "closed-later" to "Закрыта позже"),
                doneTasks = listOf("extra" to "Проверил дренаж"),
                photoFiles = listOf("pa.jpg"),
            ),
        )
        photoFile("pa.jpg")
        // Отчёт Б закрыл одну из задач А.
        VisitSave.save(db, input("B").copy(closeIds = listOf("closed-later"), stamp = 2_000L))

        assertEquals(1, Deletes.visitExtraDone(db, "A"))
        Deletes.visit(db, "A")

        val b = dao.taskNow("before")!!
        assertNull(b.closedAt)
        assertNull(b.closedVisitId)
        val open = dao.taskNow("left-open")!!
        assertNull(open.createdVisitId)
        assertNull(open.closedAt)
        val later = dao.taskNow("closed-later")!!
        assertNull(later.createdVisitId)
        assertEquals("B", later.closedVisitId)
        assertNull(dao.taskNow("extra"))
        assertEquals(0, dao.appointmentNow(meeting.id)!!.status)
        assertNull(dao.visitNow("A"))
        assertTrue(dao.tasksOfNow(flatA.id).none { it.createdVisitId == "A" || it.closedVisitId == "A" })
        assertFalse(File(Repo.photoDir, "pa.jpg").exists())
        // Журнал Б не изменился.
        assertEquals(listOf("closed-later"), ReportView.done(dao.tasksOfNow(flatA.id), "B").map { it.id })
    }

    @Test
    fun failedReportDeleteChangesNothing() = runBlocking {
        val meeting = Appointment(clientId = client.id, projectId = flatA.id, date = "2026-12-10")
        dao.save(meeting)
        dao.save(TaskItem(id = "before", projectId = flatA.id, text = "Было раньше"))
        photoFile("pa.jpg")
        VisitSave.save(
            db,
            input("A", appointmentId = meeting.id).copy(
                closeIds = listOf("before"), doneTasks = listOf("extra" to "Проверил дренаж"), photoFiles = listOf("pa.jpg"),
            ),
        )
        runCatching { Deletes.visit(db, "A") { throw IllegalStateException("сбой") } }
        Cleanup.run()
        assertNotNull(dao.visitNow("A"))
        assertEquals("A", dao.taskNow("before")!!.closedVisitId)
        assertNotNull(dao.taskNow("extra"))
        assertEquals(1, dao.appointmentNow(meeting.id)!!.status)
        assertEquals(1, dao.photosOfVisitNow("A").size)
        assertTrue(File(Repo.photoDir, "pa.jpg").exists())
    }

    /* ------------------------------------------------ 5. журнал */

    @Test
    fun journalShowsExtraWorkOnceAndKeepsHistoricalRemainder() = runBlocking {
        VisitSave.save(
            db,
            input("A").copy(doneTasks = listOf("drain" to "Проверил дренаж"), newTasks = listOf("grille" to "Установить решётку")),
        )
        VisitSave.save(db, input("B").copy(closeIds = listOf("grille"), stamp = 2_000L))
        val tasks = dao.tasksOfNow(flatA.id)
        assertEquals(listOf("drain"), ReportView.done(tasks, "A").map { it.id })
        assertEquals(listOf("grille"), ReportView.left(tasks, "A").map { it.id })
        assertEquals(listOf("grille"), ReportView.done(tasks, "B").map { it.id })
        assertTrue(ReportView.left(tasks, "B").isEmpty())
    }

    /* ------------------------------------------------ 6. файлы */

    @Test
    fun cleanupAfterCommitFinishesOnRestart() = runBlocking {
        val keepOther = photoFile("other.jpg")
        val inDraft = photoFile("draft.jpg")
        VisitSave.save(db, input("vb", projectId = flatB.id).copy(photoFiles = listOf("other.jpg")))
        photoFile("gone.jpg")
        VisitSave.save(db, input("va").copy(photoFiles = listOf("gone.jpg")))
        val doc = Doc(projectId = flatA.id, title = "PDF", file = "x.pdf")
        docFile("x.pdf")
        dao.save(doc)
        draftPhotos += "draft.jpg"

        // Транзакция зафиксирована, а до очистки приложение «упало».
        db.withTransaction {
            Cleanup.enqueue(listOf(Cleanup.photo("gone.jpg"), Cleanup.doc("x.pdf"), Cleanup.photo("draft.jpg"), Cleanup.photo("missing.jpg")))
            dao.photosOfNow(flatA.id).forEach { dao.delete(it) }
            dao.delete(doc)
        }
        assertTrue(File(Repo.photoDir, "gone.jpg").exists())
        assertEquals(4, Cleanup.pending().size)

        // Перезапуск.
        Cleanup.run()
        assertFalse(File(Repo.photoDir, "gone.jpg").exists())
        assertFalse(File(Repo.docDir, "x.pdf").exists())
        assertTrue(keepOther.exists())
        assertTrue(inDraft.exists())
        assertTrue(Cleanup.pending().isEmpty())
    }

    @Test
    fun deletingOnePhotoAndOneDocument() = runBlocking {
        val f1 = photoFile("p1.jpg")
        val f2 = photoFile("p2.jpg")
        VisitSave.save(db, input("va").copy(photoFiles = listOf("p1.jpg", "p2.jpg")))
        val doc = Doc(projectId = flatA.id, title = "PDF", file = "d.pdf")
        val df = docFile("d.pdf")
        dao.save(doc)
        Deletes.photo(db, VisitSave.photoId("va", "p1.jpg"))
        assertFalse(f1.exists())
        assertTrue(f2.exists())
        runCatching { Deletes.doc(db, doc.id) { throw IllegalStateException("сбой") } }
        assertTrue(df.exists())
        assertNotNull(dao.docNow(doc.id))
        Deletes.doc(db, doc.id)
        assertFalse(df.exists())
        assertNull(dao.docNow(doc.id))
    }

    @Test
    fun deletingClientRemovesProjectsMeetingsAndFiles() = runBlocking {
        val other = Client(first = "Анна")
        dao.save(other)
        val otherProject = Project(clientId = other.id, street = "Бялик")
        dao.save(otherProject)
        val mine = Appointment(clientId = client.id, date = "2026-12-20")
        val hers = Appointment(clientId = other.id, date = "2026-12-20")
        dao.save(mine)
        dao.save(hers)
        val fa = photoFile("a.jpg")
        val fo = photoFile("o.jpg")
        VisitSave.save(db, input("va").copy(photoFiles = listOf("a.jpg")))
        VisitSave.save(db, input("vo", projectId = otherProject.id).copy(photoFiles = listOf("o.jpg")))
        Deletes.client(db, client.id)
        assertNull(dao.clientNow(client.id))
        assertNull(dao.appointmentNow(mine.id))
        assertNotNull(dao.appointmentNow(hers.id))
        assertFalse(fa.exists())
        assertTrue(fo.exists())
        assertEquals(listOf(mine.id), cancelled)
    }

    /* ------------------------------------------------ 2.9, пункт 2: отказ файловой системы */

    /** File.delete() вернул false без исключения: файл и задание остаются до следующего запуска. */
    @Test
    fun refusedDeleteKeepsTaskUntilNextRun() = runBlocking {
        val stuck = photoFile("stuck.jpg")
        val stuckThumb = Repo.thumbOf("stuck.jpg").also { it.parentFile?.mkdirs(); it.writeText("t") }
        val fine = photoFile("fine.jpg")
        val pdf = docFile("stuck.pdf")
        val refuse = mutableSetOf("stuck.jpg", "stuck.pdf")
        Cleanup.deleteFile = { f -> if (f.name in refuse) false else f.delete() }
        Cleanup.enqueue(listOf(Cleanup.photo("stuck.jpg"), Cleanup.photo("fine.jpg"), Cleanup.doc("stuck.pdf")))

        Cleanup.run()
        assertTrue(stuck.exists())
        assertFalse(stuckThumb.exists()) // миниатюру удалить удалось
        assertTrue(pdf.exists())
        assertFalse(fine.exists()) // отказ одного файла не мешает остальным
        assertEquals(setOf(Cleanup.photo("stuck.jpg"), Cleanup.doc("stuck.pdf")), Cleanup.pending())

        // Причину устранили — следующий запуск доделывает.
        refuse.clear()
        Cleanup.run()
        assertFalse(stuck.exists())
        assertFalse(pdf.exists())
        assertTrue(Cleanup.pending().isEmpty())
    }

    /** Оригинал фото уже удалён, а миниатюра не удалилась: задание ждёт, пока уйдёт и она. */
    @Test
    fun thumbnailLeftAloneIsRetried() = runBlocking {
        val thumb = Repo.thumbOf("half.jpg").also { it.parentFile?.mkdirs(); it.writeText("t") }
        var refuse = true
        Cleanup.deleteFile = { f -> if (refuse && f == thumb) false else f.delete() }
        Cleanup.enqueue(listOf(Cleanup.photo("half.jpg")))
        Cleanup.run()
        assertTrue(thumb.exists())
        assertEquals(setOf(Cleanup.photo("half.jpg")), Cleanup.pending())
        refuse = false
        Cleanup.run()
        assertFalse(thumb.exists())
        assertTrue(Cleanup.pending().isEmpty())
    }

    /** Отсутствующий файл — уже обработан; файл другого объекта и черновика не трогаем. */
    @Test
    fun missingSharedAndDraftFilesFinishTasksWithoutDeleting() = runBlocking {
        val shared = photoFile("shared.jpg")
        VisitSave.save(db, input("vb", projectId = flatB.id).copy(photoFiles = listOf("shared.jpg")))
        val draft = photoFile("draft2.jpg")
        draftPhotos += "draft2.jpg"
        Cleanup.deleteFile = { false } // даже если бы удаление отказало, задания должны закрыться
        Cleanup.enqueue(listOf(Cleanup.photo("absent.jpg"), Cleanup.doc("absent.pdf"), Cleanup.photo("shared.jpg"), Cleanup.photo("draft2.jpg")))
        Cleanup.run()
        assertTrue(shared.exists())
        assertTrue(draft.exists())
        assertTrue(Cleanup.pending().isEmpty())
    }
}
