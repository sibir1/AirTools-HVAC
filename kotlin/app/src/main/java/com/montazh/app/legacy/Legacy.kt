package com.montazh.app.legacy

import kotlinx.serialization.Serializable

/*
 * Формат данных первой версии приложения (файл montazh.json).
 * Используется только для переноса в новую базу.
 */

@Serializable
data class LMat(val id: String = "", var n: String = "", var q: String = "1", var s: Int = 0)

@Serializable
data class LPhoto(val id: String = "", var file: String = "", var tg: Int = 0)

@Serializable
data class LDraw(
    val id: String = "",
    var name: String = "",
    var file: String = "",
    var kind: Int = 0,
)

@Serializable
data class LVisit(
    val id: String = "",
    var date: String = "",
    var time: String = "",
    var kind: Int = 0,
    var done: Boolean = false,
    var note: String = "",
    val ph: List<LPhoto> = emptyList(),
)

@Serializable
data class LWork(
    val id: String = "",
    var n: String = "",
    var s: Int = 0,
    var r: Int = -1,
    var due: String = "",
    var note: String = "",
    val ph: List<LPhoto> = emptyList(),
    val mat: List<LMat> = emptyList(),
)

@Serializable
data class LNote(val t: Long = 0L, val x: String = "")

@Serializable
data class LProject(
    val id: String = "",
    var fn: String = "",
    var ln: String = "",
    var phone: String = "",
    var email: String = "",
    var city: String = "",
    var addr: String = "",
    var model: String = "",
    var stage: Int = 0,
    val visits: List<LVisit> = emptyList(),
    val works: List<LWork> = emptyList(),
    val mat: List<LMat> = emptyList(),
    val draws: List<LDraw> = emptyList(),
    val log: List<LNote> = emptyList(),
)

@Serializable
data class LDb(val p: List<LProject> = emptyList())
