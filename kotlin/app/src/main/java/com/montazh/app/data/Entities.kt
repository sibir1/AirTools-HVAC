package com.montazh.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.random.Random

fun newId(): String =
    System.currentTimeMillis().toString(36) + Random.nextLong(0, 2_000_000_000L).toString(36)

fun now(): Long = System.currentTimeMillis()

@Entity(tableName = "clients", indices = [Index("phoneNorm")])
data class Client(
    @PrimaryKey val id: String = newId(),
    val first: String = "",
    val last: String = "",
    val phone: String = "",
    val phoneNorm: String = "",
    val email: String = "",
    val city: String = "",
    val street: String = "",
    val house: String = "",
    val apt: String = "",
    val note: String = "",
    val createdAt: Long = now(),
)

/** Имя и фамилия одной строкой. Вынесено из класса, чтобы база не считала это столбцом. */
val Client.name: String get() = listOf(first, last).filter { it.isNotBlank() }.joinToString(" ")

/** Статус проекта: 0 — не начат, 1 — в работе, 2 — завершён. */
@Entity(
    tableName = "projects",
    foreignKeys = [ForeignKey(Client::class, ["id"], ["clientId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("clientId"), Index("status")],
)
data class Project(
    @PrimaryKey val id: String = newId(),
    val clientId: String,
    val title: String = "",
    val city: String = "",
    val street: String = "",
    val house: String = "",
    val entrance: String = "",
    val floor: String = "",
    val apt: String = "",
    /** 0 квартира, 1 частный дом, 2 офис, 3 магазин, 4 другое */
    val objType: Int = 0,
    val roomsDeclared: Int? = null,
    val access: String = "",
    val status: Int = 0,
    val createdAt: Long = now(),
    val updatedAt: Long = now(),
)

@Entity(
    tableName = "rooms",
    foreignKeys = [ForeignKey(Project::class, ["id"], ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId")],
)
data class RoomItem(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val name: String,
    /** null — не замерено, 0.0 — замерено и равно нулю */
    val area: Double? = null,
    val note: String = "",
    val sort: Int = 0,
)

/** Встреча — то, что запланировано. Статус: 0 запланирована, 1 проведена, 2 отменена. */
@Entity(
    tableName = "appointments",
    foreignKeys = [ForeignKey(Client::class, ["id"], ["clientId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("clientId"), Index("projectId"), Index("date")],
)
data class Appointment(
    @PrimaryKey val id: String = newId(),
    val clientId: String,
    val projectId: String? = null,
    val date: String,
    val start: String = "",
    val end: String = "",
    val purpose: String = "",
    val note: String = "",
    val status: Int = 0,
    val createdAt: Long = now(),
)

/** Посещение — то, что на самом деле произошло на объекте. */
@Entity(
    tableName = "visits",
    foreignKeys = [ForeignKey(Project::class, ["id"], ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId"), Index(value = ["appointmentId"], unique = true)],
)
data class Visit(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val appointmentId: String? = null,
    val date: String,
    val time: String = "",
    val did: String = "",
    val note: String = "",
    val createdAt: Long = now(),
)

/** Задача из списка «Осталось сделать». */
@Entity(
    tableName = "tasks",
    foreignKeys = [ForeignKey(Project::class, ["id"], ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId")],
)
data class TaskItem(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val text: String,
    val createdVisitId: String? = null,
    val closedVisitId: String? = null,
    val createdAt: Long = now(),
    val closedAt: Long? = null,
)

@Entity(
    tableName = "materials",
    foreignKeys = [ForeignKey(Project::class, ["id"], ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId")],
)
data class Material(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val name: String,
    val unit: String = "шт.",
    val required: Double = 1.0,
    val delivered: Double = 0.0,
    val note: String = "",
    val createdAt: Long = now(),
)

/** Сколько ещё привезти. */
val Material.left: Double get() = Logic.remaining(required, delivered)

@Entity(
    tableName = "photos",
    foreignKeys = [ForeignKey(Visit::class, ["id"], ["visitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("visitId"), Index("projectId"), Index("roomId")],
)
data class Photo(
    @PrimaryKey val id: String = newId(),
    val visitId: String,
    val projectId: String,
    val roomId: String? = null,
    val file: String,
    val caption: String = "",
    val takenAt: Long = now(),
)

/** Категория: 0 сметы, 1 чертежи, 2 прочее. */
@Entity(
    tableName = "documents",
    foreignKeys = [ForeignKey(Project::class, ["id"], ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId")],
)
data class Doc(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val category: Int = 1,
    val title: String,
    val date: String = "",
    val file: String,
    val mime: String = "application/pdf",
    val rotation: Int = 0,
    val revisionId: String? = null,
    val createdAt: Long = now(),
)

/** Смета. Статус: 0 черновик, 1 отправлена, 2 согласована. */
@Entity(
    tableName = "quotes",
    foreignKeys = [ForeignKey(Project::class, ["id"], ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId")],
)
data class Quote(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val number: String = "",
    val status: Int = 0,
    val createdAt: Long = now(),
)

/** Редакция сметы хранит полный снимок: реквизиты, адрес, строки, цены, налог. */
@Entity(
    tableName = "quote_revisions",
    foreignKeys = [ForeignKey(Quote::class, ["id"], ["quoteId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("quoteId")],
)
data class QuoteRevision(
    @PrimaryKey val id: String = newId(),
    val quoteId: String,
    val rev: Int = 1,
    val date: String = "",
    val snapshot: String = "",
    val pdfDocId: String? = null,
    val signedDocId: String? = null,
    val createdAt: Long = now(),
)
