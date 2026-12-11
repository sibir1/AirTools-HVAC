package com.montazh.app.ui

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.montazh.app.ContactInfo
import com.montazh.app.data.ReportView
import com.montazh.app.data.TaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Пункт 4: галочки карточки проекта — единственный источник «Сделано» в отчёте. */
@RunWith(RobolectricTestRunner::class)
class MarksTest {
    private object Prefs : PlatformApi {
        override fun toast(text: String) {}
        override fun dial(phone: String) {}
        override fun whatsapp(phone: String) {}
        override fun mail(email: String) {}
        override fun waze(address: String) {}
        override fun pickContact(onResult: (ContactInfo) -> Unit) {}
        override fun pickDocument(onResult: (Uri) -> Unit) {}
        override fun takePhotos(onEach: (File) -> Unit) {}
        override fun pickImages(onResult: (List<Uri>) -> Unit) {}
        override fun pickDate(initial: String, onSet: (String) -> Unit) {}
        override fun pickTime(initial: String, onSet: (String) -> Unit) {}
        override fun openFile(file: File, mime: String) {}
        override fun fileName(uri: Uri, fallback: String) = fallback
        override fun mimeOf(uri: Uri) = ""
        override fun copyIn(uri: Uri, target: File) = false
        override fun remind(key: String, title: String, body: String, date: String, time: String) {}
        override fun prefs() = ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("montazh", Context.MODE_PRIVATE)
    }

    private val pid = "p-marks-" + System.nanoTime()
    private val tasks = listOf(
        TaskItem(id = "a", projectId = pid, text = "Дренаж"),
        TaskItem(id = "b", projectId = pid, text = "Наружный блок"),
        TaskItem(id = "done", projectId = pid, text = "Уже закрыта", closedAt = 1L),
    )

    @Before
    fun setUp() {
        Platform.api = Prefs
    }

    @Test
    fun unmarkingOnCardRemovesTaskFromReport() {
        val morning = "m-09"
        Marks.toggle(pid, "a", morning)
        Marks.toggle(pid, "b", morning)
        assertEquals(listOf("a", "b"), ReportView.toClose(tasks, pid, Marks.of(pid, morning)))
        // Вернулись на карточку и сняли одну галочку.
        Marks.toggle(pid, "b", morning)
        assertEquals(listOf("a"), ReportView.toClose(tasks, pid, Marks.of(pid, morning)))
        // Отметка пережила бы перезапуск: она лежит в настройках.
        assertEquals(setOf("a"), Prefs.prefs().getStringSet("marks:$pid:$morning", emptySet()))
        // Сняли обе — закрывать нечего, и в настройках пусто, а не «нет данных».
        Marks.toggle(pid, "a", morning)
        assertTrue(ReportView.toClose(tasks, pid, Marks.of(pid, morning)).isEmpty())
        assertTrue(Prefs.prefs().getStringSet("marks:$pid:$morning", emptySet())!!.isEmpty())
    }

    @Test
    fun morningMarksDoNotLeakIntoEveningMeeting() {
        Marks.toggle(pid, "a", "m-09")
        assertTrue(Marks.of(pid, "m-16").isEmpty())
        assertTrue(Marks.of(pid, null).isEmpty())
    }

    @Test
    fun closedOrForeignTasksAreNeverClosedAgain() {
        Marks.set(pid, setOf("a", "done", "чужая"), "m")
        assertEquals(listOf("a"), ReportView.toClose(tasks, pid, Marks.of(pid, "m")))
    }

    @Test
    fun draftDoesNotBringBackOldMarks() {
        val f = VisitForm()
        f.fill(VisitDraft(id = "v", date = "2026-12-10", close = listOf("a", "b")))
        assertTrue(f.close.isEmpty())
        assertEquals(2, f.dump().ver)
    }
}
