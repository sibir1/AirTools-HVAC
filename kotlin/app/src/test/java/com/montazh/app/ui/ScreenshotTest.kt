package com.montazh.app.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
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
import java.io.File

/** Снимки экранов для проверки на глаз. Кладутся в app/build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h1300dp-xhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var db: AppDb
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    private val client = Client(first = "Иван", last = "Петров", phone = "050-123-4567", city = "Хайфа", street = "Герцль", house = "10")
    private val project = Project(clientId = client.id, city = "Хайфа", street = "Герцль", house = "10", apt = "5", floor = "3", status = 1)

    private object FakePlatform : PlatformApi {
        var nextTime = "08:00"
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
        override fun pickTime(initial: String, onSet: (String) -> Unit) = onSet(nextTime)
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
        db = Room.inMemoryDatabaseBuilder(ctx, AppDb::class.java).allowMainThreadQueries().build()
        Repo.use(db, ctx)
        Platform.api = FakePlatform
        val dao = db.dao()
        dao.save(client)
        dao.save(project)
        dao.save(TaskItem(id = "t-drain", projectId = project.id, text = "Прокинуть дренаж в спальне"))
        dao.save(TaskItem(projectId = project.id, text = "Повесить наружный блок"))
        val names = listOf(
            "Замер салона", "Замер спальни", "Штроба в салоне", "Штроба в спальне", "Трасса в салоне",
            "Трасса в спальне", "Кабель питания", "Внутренний блок, салон", "Внутренний блок, спальня",
            "Дренаж в салоне", "Вакуумирование", "Пусконаладка",
        )
        names.forEachIndexed { i, n ->
            dao.save(TaskItem(projectId = project.id, text = n, closedAt = 1_765_000_000_000L + i * 3_600_000L))
        }
        dao.save(Material(projectId = project.id, name = "Труба 1/4 + 3/8", unit = "м", required = 12.0, delivered = 5.0))
        dao.save(Material(projectId = project.id, name = "Кронштейны", unit = "шт.", required = 1.0))
        val anna = Client(first = "Анна", last = "Коэн", phone = "052-111-2233", city = "רמת גן", street = "ביאליק", house = "21")
        dao.save(anna)
        dao.save(Appointment(clientId = client.id, projectId = project.id, date = today(), start = "08:30", end = "11:00", purpose = "Монтаж"))
        dao.save(Appointment(clientId = anna.id, date = today(), start = "16:30", end = "17:30", purpose = "Замер"))
        dao.save(Appointment(clientId = anna.id, date = plusDays(-2), start = "10:00", purpose = "Доделка"))
        dao.save(Appointment(clientId = client.id, projectId = project.id, date = plusDays(4), start = "09:00", purpose = "Наружный блок"))
        dao.save(Appointment(clientId = anna.id, date = today(), start = "12:00", end = "13:30", purpose = "Чистка", status = 1))
        dao.save(Appointment(clientId = client.id, date = plusDays(1), start = "10:00", end = "12:00", purpose = "Монтаж"))
        dao.save(Appointment(clientId = anna.id, date = plusDays(1), start = "11:00", end = "12:00", purpose = "Замер"))
        dao.save(Appointment(clientId = anna.id, date = plusDays(-1), start = "14:00", end = "16:00", purpose = "Чистка", status = 1))
    }

    @After
    fun tearDown() = db.close()

    private fun show(lang: String, content: @Composable () -> Unit) {
        L.set(ctx, lang)
        rule.setContent {
            MontazhTheme {
                val dir = if (L.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                CompositionLocalProvider(LocalLayoutDirection provides dir) { content() }
            }
        }
    }

    /** Весь экран приложения с шапкой и фоном. */
    private fun app(lang: String, screen: Screen) {
        Nav.root(Screen.Today)
        if (screen != Screen.Today) Nav.go(screen)
        show(lang) { AppRoot { } }
    }

    @Test
    fun homeRu() {
        app("ru", Screen.Today)
        waitFor("Клиентов: 2")
        shot("0-glavnaya-ru")
    }

    @Test
    fun homeHe() {
        app("he", Screen.Today)
        waitFor("לקוחות: 2")
        shot("0-glavnaya-he")
    }

    @Test
    fun allMaterialsRu() {
        app("ru", Screen.AllMaterials)
        waitFor("Кронштейны")
        shot("14-privezti-ru")
    }

    private fun waitFor(text: String) {
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
    }

    private fun shot(name: String) {
        // captureToImage под Robolectric зависает, поэтому рисуем окно сами.
        rule.waitForIdle()
        val v = rule.activity.window.decorView.rootView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        val dir = File("build/screens").also { it.mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun projectCardCollapsedRu() {
        app("ru", Screen.ProjectView(project.id))
        waitFor("Выполнено · 12")
        shot("1-proekt-svernuto-ru")
    }

    @Test
    fun visitReportRu() {
        // Задача отмечена галочкой на экране проекта — в отчёте она в «Сделано сегодня».
        Marks.set(project.id, setOf("t-drain"), Marks.WALKIN)
        app("ru", Screen.VisitEdit(null, project.id, null))
        waitFor("Прокинуть дренаж")
        shot("6-otchet-ru")
    }

    @Test
    fun projectsListRu() {
        app("ru", Screen.Projects)
        waitFor("Иван Петров")
        shot("7-proekty-ru")
    }

    @Test
    fun calendarRu() {
        app("ru", Screen.Calendar)
        waitFor("Иван Петров")
        shot("8-kalendar-den-ru")
        rule.onNodeWithText("Неделя").performClick()
        rule.waitForIdle()
        shot("8-kalendar-nedelya-ru")
        rule.onNodeWithText("Месяц").performClick()
        rule.waitForIdle()
        shot("8-kalendar-mesyac-ru")
    }

    @Test
    fun materialsRu() {
        app("ru", Screen.Materials(project.id))
        waitFor("Кронштейны")
        shot("12-materialy-ru")
    }

    @Test
    fun photosViewOnlyRu() {
        app("ru", Screen.Photos(project.id))
        rule.waitForIdle()
        shot("14-foto-ru")
    }

    @Test
    fun menuAndSettingsRu() {
        app("ru", Screen.Today)
        waitFor("Клиентов: 2")
        rule.onNodeWithContentDescription("Меню").performClick()
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        shot("10-menyu-ru")
        rule.onAllNodesWithText("Настройки").onLast().performClick()
        rule.mainClock.advanceTimeBy(1000)
        waitFor("ЯЗЫК")
        shot("11-nastroyki-ru")
    }

    @Test
    fun calendarPickRu() {
        app("ru", Screen.CalendarPick(clientId = client.id, projectId = project.id))
        waitFor("Выберите время визита")
        shot("15-kalendar-vybor-ru")
    }

    @Test
    fun calendarHe() {
        app("he", Screen.Calendar)
        waitFor("Иван Петров")
        shot("9-kalendar-den-he")
        rule.onNodeWithText("שבוע").performClick()
        rule.waitForIdle()
        shot("9-kalendar-nedelya-he")
    }

    @Test
    fun projectCardExpandedThenReopenRu() {
        app("ru", Screen.ProjectView(project.id))
        waitFor("Выполнено · 12")
        rule.onNodeWithText("Выполнено · 12").performClick()
        waitFor("Пусконаладка")
        shot("2-proekt-raskryto-ru")
    }

    @Test
    fun projectCardCollapsedHe() {
        app("he", Screen.ProjectView(project.id))
        waitFor("בוצע · 12")
        shot("3-proekt-svernuto-he")
    }

    @Test
    fun meetingTimeErrorRu() {
        app("ru", Screen.MeetingEdit(clientId = client.id, projectId = project.id, date = "2026-12-14"))
        waitFor("Иван Петров")
        FakePlatform.nextTime = "08:00"
        rule.onNodeWithText("10:00").performClick()
        rule.onNodeWithText("Сохранить").performClick()
        waitFor("Окончание должно быть позже начала")
        shot("4-vstrecha-oshibka-ru")
    }

    @Test
    fun meetingTimeErrorHe() {
        app("he", Screen.MeetingEdit(clientId = client.id, projectId = project.id, date = "2026-12-14"))
        waitFor("Иван Петров")
        FakePlatform.nextTime = "09:00"
        rule.onNodeWithText("10:00").performClick()
        rule.onNodeWithText("שמירה").performClick()
        waitFor("שעת הסיום")
        shot("5-vstrecha-oshibka-he")
    }
}
