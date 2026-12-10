package com.montazh.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.random.Random

@Serializable
data class Mat(
    val id: String = newId(),
    var n: String = "",
    var q: String = "1",
    var s: Int = 0,
)

@Serializable
data class Photo(
    val id: String = newId(),
    var file: String = "",
    var tg: Int = 0,
)

@Serializable
data class Draw(
    val id: String = newId(),
    var name: String = "",
    var file: String = "",
    /** 0 чертёж, 1 смета, 2 подписанная смета, 3 акт, 4 счёт, 5 другое */
    var kind: Int = 0,
    var num: String = "",
    var sum: String = "",
    var date: String = "",
)

@Serializable
data class Visit(
    val id: String = newId(),
    var date: String = "",
    var time: String = "",
    /** 0 замер, 1 монтаж, 2 доделка, 3 сервис */
    var kind: Int = 0,
    var done: Boolean = false,
    var note: String = "",
    val ph: MutableList<Photo> = mutableListOf(),
)

@Serializable
data class Work(
    val id: String = newId(),
    var n: String = "",
    var s: Int = 0,
    var r: Int = -1,
    var due: String = "",
    var note: String = "",
    val ph: MutableList<Photo> = mutableListOf(),
    val mat: MutableList<Mat> = mutableListOf(),
)

@Serializable
data class Note(val t: Long = 0L, val x: String = "")

@Serializable
data class Project(
    val id: String = newId(),
    var fn: String = "",
    var ln: String = "",
    var phone: String = "",
    var email: String = "",
    var city: String = "",
    var addr: String = "",
    var model: String = "",
    /** 0 замер, 1 смета отправлена, 2 согласовано, 3 монтаж, 4 закрыт */
    var stage: Int = 0,
    val visits: MutableList<Visit> = mutableListOf(),
    val works: MutableList<Work> = mutableListOf(),
    val mat: MutableList<Mat> = mutableListOf(),
    val draws: MutableList<Draw> = mutableListOf(),
    val log: MutableList<Note> = mutableListOf(),
) {
    val title: String
        get() = listOf(fn, ln).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "—" }

    val place: String
        get() = listOf(city, addr).filter { it.isNotBlank() }.joinToString(", ")

    val done: Int get() = works.count { it.s == 3 }

    val percent: Int
        get() = if (works.isEmpty()) 0 else Math.round(done * 100f / works.size)

    /** Ближайший незакрытый визит. */
    val nextVisit: Visit?
        get() = visits.filter { !it.done && it.date.isNotBlank() }.minByOrNull { it.date + it.time }
}

@Serializable
data class Db(val p: MutableList<Project> = mutableListOf())

fun newId(): String =
    System.currentTimeMillis().toString(36) + Random.nextInt(0, 46656).toString(36)

object Store {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var file: File
    lateinit var photoDir: File
        private set
    lateinit var docDir: File
        private set

    var db = Db()
        private set

    /** Увеличивается при каждом сохранении: экраны следят за ним и перерисовываются. */
    var rev by mutableIntStateOf(0)
        private set

    var sort by mutableIntStateOf(0)
        private set

    fun init(ctx: Context) {
        file = File(ctx.filesDir, "montazh.json")
        photoDir = File(ctx.filesDir, "photos").also { it.mkdirs() }
        docDir = File(ctx.filesDir, "docs").also { it.mkdirs() }
        db = try {
            if (file.exists()) json.decodeFromString<Db>(file.readText()) else Db()
        } catch (e: Exception) {
            Db()
        }
        sort = ctx.getSharedPreferences("montazh", Context.MODE_PRIVATE).getInt("sort", 0)
    }

    fun save() {
        try {
            file.writeText(json.encodeToString(db))
        } catch (e: Exception) {
            // Запись не удалась — данные остаются в памяти до следующей попытки.
        }
        rev++
    }

    fun setSort(ctx: Context, v: Int) {
        sort = v
        ctx.getSharedPreferences("montazh", Context.MODE_PRIVATE).edit().putInt("sort", v).apply()
    }

    fun project(id: String?): Project? = db.p.firstOrNull { it.id == id }

    fun visit(p: Project?, id: String?): Visit? = p?.visits?.firstOrNull { it.id == id }

    /** Все незакрытые визиты всех проектов, по дате. */
    fun agenda(): List<Pair<Project, Visit>> =
        db.p.flatMap { p -> p.visits.filter { !it.done && it.date.isNotBlank() }.map { p to it } }
            .sortedBy { it.second.date + it.second.time }

    fun work(p: Project?, id: String?): Work? = p?.works?.firstOrNull { it.id == id }

    fun log(p: Project, text: String) {
        p.log.add(0, Note(System.currentTimeMillis(), text))
        if (p.log.size > 400) p.log.removeAt(p.log.size - 1)
    }

    fun sorted(): List<Project> = when (sort) {
        1 -> db.p.sortedBy { it.fn.lowercase() }
        2 -> db.p.sortedBy { it.ln.lowercase() }
        3 -> db.p.sortedBy { it.city.lowercase() }
        else -> db.p
    }

    fun photoFile(p: Photo): File = File(photoDir, p.file)

    fun docFile(d: Draw): File = File(docDir, d.file)

    fun deleteProject(p: Project) {
        p.works.forEach { w -> w.ph.forEach { photoFile(it).delete() } }
        p.visits.forEach { v -> v.ph.forEach { photoFile(it).delete() } }
        p.draws.forEach { docFile(it).delete() }
        db.p.remove(p)
        save()
    }

    fun deleteWork(p: Project, w: Work) {
        w.ph.forEach { photoFile(it).delete() }
        p.works.remove(w)
        save()
    }
}
