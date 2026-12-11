package com.montazh.app.ui

import androidx.compose.runtime.mutableStateMapOf

/**
 * Задачи, отмеченные галочкой на экране проекта, но ещё не закрытые отчётом.
 * Это единственный источник отметок для отчёта: черновик их не копирует, поэтому
 * снятая на карточке галочка сразу пропадает и из «Сделано».
 * Отметки раздельные для каждой встречи, из которой открыли проект
 * (card = id встречи), и для проекта, открытого напрямую (card = null).
 * Хранятся в настройках и переживают перезапуск.
 */
object Marks {
    private val cache = mutableStateMapOf<String, Set<String>>()
    private fun key(projectId: String, card: String?) = "marks:$projectId" + (card?.let { ":$it" } ?: "")

    fun of(projectId: String, card: String? = null): Set<String> {
        val k = key(projectId, card)
        return cache[k] ?: (Platform.api.prefs().getStringSet(k, emptySet())?.toSet() ?: emptySet())
            .also { cache[k] = it }
    }

    fun isMarked(projectId: String, taskId: String, card: String? = null) = taskId in of(projectId, card)

    fun set(projectId: String, ids: Set<String>, card: String? = null) {
        val k = key(projectId, card)
        cache[k] = ids
        if (ids.isEmpty()) Platform.api.prefs().edit().remove(k).apply()
        else Platform.api.prefs().edit().putStringSet(k, ids).apply()
    }

    fun toggle(projectId: String, taskId: String, card: String? = null) {
        val cur = of(projectId, card)
        set(projectId, if (taskId in cur) cur - taskId else cur + taskId, card)
    }

    fun remove(projectId: String, ids: Collection<String>, card: String? = null) =
        set(projectId, of(projectId, card) - ids.toSet(), card)
}
