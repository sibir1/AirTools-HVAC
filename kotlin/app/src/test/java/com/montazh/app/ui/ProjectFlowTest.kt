package com.montazh.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.hasText
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import android.graphics.Canvas
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.montazh.app.ContactInfo
import com.montazh.app.L
import com.montazh.app.MontazhTheme
import com.montazh.app.data.AppDb
import com.montazh.app.data.Appointment
import com.montazh.app.data.Client
import com.montazh.app.data.Material
import com.montazh.app.data.Project
import com.montazh.app.data.Repo
import com.montazh.app.data.TaskItem
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

/**
 * Пункт 1 задания 2.9: настоящий экран проекта, открытого из «Проектов».
 * Галочки до выбора встречи переходят к выбранному выезду и не попадают в другой.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h1300dp-xhdpi")
class ProjectFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDb
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val client = Client(first = "Иван", last = "Петров")
    private val project = Project(clientId = client.id, city = "Хайфа", street = "Герцль", house = "10", status = 1)
    private val morning = Appointment(clientId = client.id, projectId = project.id, date = today(), start = "09:00", purpose = "Утро")
    private val evening = Appointment(clientId = client.id, projectId = project.id, date = today(), start = "16:00", purpose = "Вечер")
    private val route = TaskItem(id = "route", projectId = project.id, text = "Проложить трассу")
    private val drain = TaskItem(id = "drain", projectId = project.id, text = "Проверить дренаж")

    private object Fake : PlatformApi {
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

    @Before
    fun setUp() = runBlocking {
        // Свои потоки для базы: общий пул Room не забит хвостами других проверок.
        db = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries()
            .setQueryExecutor(java.util.concurrent.Executors.newFixedThreadPool(2))
            .setTransactionExecutor(java.util.concurrent.Executors.newSingleThreadExecutor())
            .build()
        Repo.use(db, ctx)
        Platform.api = Fake
        Fake.prefs().edit().clear().commit()
        Marks.forgetCache()
        val dao = db.dao()
        dao.save(client)
        dao.save(project)
        dao.save(route)
        dao.save(drain)
        dao.save(morning)
        dao.save(evening)
        L.set(ctx, "ru")
    }

    @After
    fun tearDown() {
        rule.waitForIdle()
        Thread.sleep(300)
        db.close()
    }

    private fun waitFor(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun exists(text: String) = rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()

    private fun waitScreen(check: (Screen) -> Boolean) {
        try {
            rule.waitUntil(10_000) { check(Nav.current) }
        } catch (e: Throwable) {
            throw AssertionError("экран ${Nav.current}, стек ${Nav.stack.toList()}, ошибка io: ${lastIoError?.stackTraceToString()?.take(2500)}, " +
                    "встречи: ${runBlocking { Repo.dao.appointmentsOfNow(project.id) }}\n" + tree(), e)
        }
        rule.waitForIdle()
    }

    /** Открыть проект так, как его открывают из списка «Проекты». */
    private fun openFromProjects() {
        rule.runOnIdle { Nav.go(Screen.ProjectView(project.id)) }
        waitScreen { it == Screen.ProjectView(project.id) }
        waitFor("Проложить трассу")
    }

    /** Краткое дерево экрана: только узлы, текст и действия. */
    private fun tree(): String = rule.onRoot().printToString(maxDepth = 30).lines()
        .filter { "Node #" in it || "Text =" in it || "Actions" in it }.joinToString("\n").take(6000)

    /** Кнопка отчёта: на ней дата выезда или «выбрать дату». */
    private fun tapReport() {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("Закрыть выезд", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(hasText("Закрыть выезд", substring = true)).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        rule.waitForIdle()
    }

    private fun tap(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
        try {
            rule.onNodeWithText(text).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        } catch (e: AssertionError) {
            throw AssertionError("tap('$text') на ${Nav.current}: ${e.message}\n" + tree(), e)
        }
        rule.waitForIdle()
    }

    private fun reportFor(purpose: String?) {
        tapReport()
        waitFor("Для какой встречи отчёт?")
        if (purpose == null) {
            rule.onNode(hasText("Внеплановый выезд") and hasAnyAncestor(isDialog())).performClick()
        } else {
            // Ищем пункт именно в окне выбора: та же встреча может быть видна в строке «Следующий визит».
            rule.onNode(hasText(purpose, substring = true) and hasAnyAncestor(isDialog())).performClick()
        }
        waitScreen { it is Screen.VisitEdit }
        waitFor("Задачи на следующий раз".uppercase())
    }

    private fun start() {
        Nav.root(Screen.Projects)
        rule.setContent { MontazhTheme { AppRoot { } } }
        rule.waitForIdle()
    }

    @Test
    fun marksMadeBeforeChoosingStayWithThatMeeting() {
        start()
        // 1. Отметили трассу, выбрали 09:00: задача в «Сделано» утреннего отчёта. Вышли без сохранения.
        openFromProjects()
        // Две встречи уже наступили — кнопка предлагает выбрать дату; «Запланировать» нет, раз визит есть.
        assertTrue(exists("Закрыть выезд — выбрать дату"))
        assertTrue(exists("ПО ЭТОМУ ОБЪЕКТУ · ХАЙФА, ГЕРЦЛЬ 10") || exists("По этому объекту · Хайфа, Герцль 10"))
        tap("Проложить трассу")
        reportFor("Утро")
        assertEquals(morning.id, (Nav.current as Screen.VisitEdit).card)
        assertTrue(exists("Проложить трассу"))
        assertTrue(!exists("• Проложить трассу"))
        assertTrue(exists("• Проверить дренаж"))
        assertEquals(setOf("route"), Marks.of(project.id, morning.id))
        assertTrue(Marks.of(project.id, null).isEmpty())
        rule.runOnIdle { Nav.back() }

        // 2. Тем же путём — 16:00: утренней галочки нет. Для вечера отмечаем дренаж.
        waitScreen { it == Screen.ProjectView(project.id) }
        reportFor("Вечер")
        assertTrue(exists("• Проложить трассу"))
        assertTrue(Marks.of(project.id, evening.id).isEmpty())
        rule.runOnIdle { Nav.back() }
        waitScreen { it == Screen.ProjectView(project.id) }
        tap("Проверить дренаж")
        reportFor("Вечер")
        assertTrue(exists("• Проложить трассу"))
        assertTrue(!exists("• Проверить дренаж"))
        assertEquals(setOf("drain"), Marks.of(project.id, evening.id))
        rule.runOnIdle { Nav.back() }
        waitScreen { it == Screen.ProjectView(project.id) }

        // 3. «Перезапуск»: прочитанное в памяти забыто, отметки читаются из настроек.
        Marks.forgetCache()
        rule.runOnIdle { Nav.go(Screen.VisitEdit(null, project.id, morning.id)) }
        waitFor("Задачи на следующий раз".uppercase())
        assertTrue(exists("• Проверить дренаж"))
        assertTrue(!exists("• Проложить трассу"))
        rule.runOnIdle { Nav.back() }
        rule.runOnIdle { Nav.go(Screen.VisitEdit(null, project.id, evening.id)) }
        waitFor("Задачи на следующий раз".uppercase())
        assertTrue(exists("• Проложить трассу"))
        assertTrue(!exists("• Проверить дренаж"))
        rule.runOnIdle { Nav.back() }

        // Сохраняем утренний отчёт: закрыта только трасса, вечер не тронут.
        rule.runOnIdle { Nav.go(Screen.VisitEdit(null, project.id, morning.id)) }
        waitFor("Задачи на следующий раз".uppercase())
        tap("Сохранить")
        rule.waitUntil(10_000) { runBlocking { db.dao().appointmentNow(morning.id)!!.status == 1 } }
        runBlocking {
            assertEquals(morning.id, db.dao().visitFor(morning.id)?.appointmentId)
            assertNotNull(db.dao().taskNow("route")!!.closedAt)
            assertNull(db.dao().taskNow("drain")!!.closedAt)
            assertEquals(0, db.dao().appointmentNow(evening.id)!!.status)
        }
        assertEquals(setOf("drain"), Marks.of(project.id, evening.id))
    }

    @Test
    fun calendarEntryUnplannedAndCancelledChoice() {
        start()
        // Вход из календаря: проект открыт из встречи — галочки сразу этой встречи, без вопроса.
        rule.runOnIdle { Nav.go(Screen.ProjectView(project.id, evening.id)) }
        waitFor("Проверить дренаж")
        tap("Проверить дренаж")
        assertEquals(setOf("drain"), Marks.of(project.id, evening.id))
        tapReport()
        waitScreen { it is Screen.VisitEdit }
        assertEquals(evening.id, (Nav.current as Screen.VisitEdit).appointmentId)
        waitFor("Задачи на следующий раз".uppercase())
        assertTrue(!exists("• Проверить дренаж"))
        rule.runOnIdle { Nav.back() }

        // Сняли галочку на карточке встречи — после возврата она сама не появляется.
        waitScreen { it is Screen.ProjectView }
        tap("Проверить дренаж")
        assertTrue(Marks.of(project.id, evening.id).isEmpty())
        Marks.forgetCache()
        assertTrue(Marks.of(project.id, evening.id).isEmpty())
        rule.runOnIdle { Nav.back() }

        // Из «Проектов»: отметили, открыли выбор и отменили — временный выбор на месте.
        openFromProjects()
        tap("Проложить трассу")
        tapReport()
        waitFor("Для какой встречи отчёт?")
        rule.onNodeWithText("Отмена").performClick()
        rule.waitForIdle()
        assertEquals(setOf("route"), Marks.of(project.id, null))
        assertTrue(Marks.of(project.id, morning.id).isEmpty())

        // Внеплановый выезд забирает временный выбор себе.
        reportFor(null)
        assertEquals(Marks.WALKIN, (Nav.current as Screen.VisitEdit).card)
        assertNull((Nav.current as Screen.VisitEdit).appointmentId)
        assertTrue(!exists("• Проложить трассу"))
        assertEquals(setOf("route"), Marks.of(project.id, Marks.WALKIN))
        assertTrue(Marks.of(project.id, null).isEmpty())
        assertTrue(Marks.of(project.id, morning.id).isEmpty())
    }
}
