package com.montazh.app.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.montazh.app.ContactInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Экраны приложения. Первые четыре — разделы нижней панели. */
sealed interface Screen {
    data object Today : Screen
    data object Projects : Screen
    data object Calendar : Screen
    data object Clients : Screen
    data object Settings : Screen
    /** «Что привезти» по всем проектам в работе. */
    data object AllMaterials : Screen

    data class ClientView(val id: String) : Screen
    /** id = null — новый клиент. forNewProject — после сохранения продолжить создание проекта. */
    data class ClientEdit(val id: String?, val forNewProject: Boolean = false) : Screen
    data class NewProject(val clientId: String? = null) : Screen
    /** appointmentId — встреча, из которой открыли проект: отчёт закроет именно её. */
    data class ProjectView(val id: String, val appointmentId: String? = null) : Screen
    data class ProjectEdit(val id: String) : Screen
    data class Rooms(val projectId: String) : Screen
    data class Materials(val projectId: String) : Screen
    data class Photos(val projectId: String) : Screen
    data class Docs(val projectId: String) : Screen
    data class Journal(val projectId: String) : Screen

    /** id = null — новая встреча; остальные поля — что подставить. */
    data class MeetingEdit(
        val id: String? = null,
        val clientId: String? = null,
        val projectId: String? = null,
        val date: String? = null,
        /** Начало из нажатия на свободное время в календаре. */
        val start: String? = null,
    ) : Screen
    data class MeetingView(val id: String) : Screen
    /** Календарь для выбора времени визита: нажатие на свободное время открывает назначение с этим клиентом. */
    data class CalendarPick(
        val clientId: String? = null,
        val projectId: String? = null,
        /** Перенос: id визита, которому выбирают новое время. */
        val rescheduleId: String? = null,
    ) : Screen
    /** visitId = null — новое посещение (из встречи или внеплановое). */
    data class VisitEdit(
        val visitId: String?,
        val projectId: String,
        val appointmentId: String? = null,
        /** Чьи отметки задач закрывает отчёт: id встречи или [Marks.WALKIN] для внепланового. */
        val card: String = appointmentId ?: Marks.WALKIN,
    ) : Screen

    val isRoot: Boolean get() = this is Today || this is Projects || this is Calendar || this is Clients
}

/** Стек экранов: назад возвращает на предыдущий, раздел внизу сбрасывает стек. */
object Nav {
    val stack = mutableStateListOf<Screen>(Screen.Today)
    val current: Screen get() = stack.last()

    fun go(s: Screen) {
        stack.add(s)
    }

    /** Заменить текущий экран (например, после создания — сразу открыть результат). */
    fun replace(s: Screen) {
        if (stack.size > 1) stack.removeAt(stack.size - 1)
        stack.add(s)
    }

    fun root(s: Screen) {
        stack.clear()
        stack.add(s)
    }

    /** false — назад некуда, приложение можно свернуть. */
    fun back(): Boolean {
        if (stack.size <= 1) {
            return if (current != Screen.Today) {
                root(Screen.Today); true
            } else {
                false
            }
        }
        stack.removeAt(stack.size - 1)
        return true
    }

    /** Убрать из стека карточку проекта и все его внутренние экраны. */
    fun dropProject(id: String) = dropWhere { s ->
        when (s) {
            is Screen.ProjectView -> s.id == id
            is Screen.ProjectEdit -> s.id == id
            is Screen.Rooms -> s.projectId == id
            is Screen.Materials -> s.projectId == id
            is Screen.Photos -> s.projectId == id
            is Screen.Docs -> s.projectId == id
            is Screen.Journal -> s.projectId == id
            is Screen.VisitEdit -> s.projectId == id
            is Screen.MeetingEdit -> s.projectId == id
            is Screen.CalendarPick -> s.projectId == id
            else -> false
        }
    }

    /** Убрать из стека экраны удалённой записи. */
    fun dropWhere(pred: (Screen) -> Boolean) {
        val keep = stack.filterNot(pred)
        stack.clear()
        stack.addAll(if (keep.isEmpty()) listOf(Screen.Today) else keep)
    }
}

/** То, что умеет только Activity: системные окна, звонки, файлы. */
interface PlatformApi {
    fun toast(text: String)
    fun dial(phone: String)
    fun whatsapp(phone: String)
    fun mail(email: String)
    fun waze(address: String)
    fun pickContact(onResult: (ContactInfo) -> Unit)
    fun pickDocument(onResult: (Uri) -> Unit)
    /** Снимать подряд: после каждого снимка камера открывается снова, пока не нажмут «назад». */
    fun takePhotos(onEach: (File) -> Unit)
    fun pickImages(onResult: (List<Uri>) -> Unit)
    fun pickDate(initial: String, onSet: (String) -> Unit)
    fun pickTime(initial: String, onSet: (String) -> Unit)
    fun openFile(file: File, mime: String)
    fun fileName(uri: Uri, fallback: String): String
    fun mimeOf(uri: Uri): String
    fun copyIn(uri: Uri, target: File): Boolean
    /** Напоминание за час до встречи; пустая дата — снять напоминание. */
    fun remind(key: String, title: String, body: String, date: String, time: String)
    fun prefs(): android.content.SharedPreferences
}

object Platform {
    lateinit var api: PlatformApi
}

/** Индикатор «идёт загрузка» поверх всего экрана. */
object Busy {
    var text by mutableStateOf<String?>(null)
        private set

    fun start(label: String) {
        text = label
    }

    fun stop() {
        text = null
    }
}

/** Записи в базу не должны обрываться при уходе с экрана. */
val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

/** Последняя ошибка фоновой операции — для автопроверок. */
@Volatile
var lastIoError: Throwable? = null

fun io(block: suspend () -> Unit) {
    appScope.launch {
        try {
            block()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            lastIoError = e
            throw e
        }
    }
}

/** Тяжёлую работу (копирование файлов) — в фоне, результат — обратно на экран. */
fun <T> CoroutineScope.launchIo(work: suspend () -> T, done: (T) -> Unit) {
    launch {
        val r = withContext(Dispatchers.IO) { work() }
        done(r)
    }
}

/**
 * Подписка экрана на данные из базы. Поток создаётся один раз на key,
 * поэтому экран обновляется сам, когда меняются данные.
 */
@Composable
fun <T> watch(key: Any?, initial: T, make: () -> Flow<T>): State<T> {
    val flow = remember(key) { make() }
    return flow.collectAsState(initial)
}
