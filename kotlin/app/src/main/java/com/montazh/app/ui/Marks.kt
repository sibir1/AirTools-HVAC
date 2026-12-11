package com.montazh.app.ui

import androidx.compose.runtime.mutableStateMapOf

/**
 * Задачи, отмеченные галочкой на экране проекта, но ещё не закрытые отчётом.
 * Хранятся в настройках, чтобы отметка не пропала, если отчёт не сохранили.
 */
object Marks {
    private val cache = mutableStateMapOf<String, Set<String>>()
    private fun key(projectId: String) = "marks:$projectId"

    fun of(projectId: String): Set<String> =
        cache[projectId] ?: (Platform.api.prefs().getStringSet(key(projectId), emptySet())?.toSet() ?: emptySet())
            .also { cache[projectId] = it }

    fun isMarked(projectId: String, taskId: String) = taskId in of(projectId)

    fun set(projectId: String, ids: Set<String>) {
        cache[projectId] = ids
        Platform.api.prefs().edit().putStringSet(key(projectId), ids).apply()
    }

    fun toggle(projectId: String, taskId: String) {
        val cur = of(projectId)
        set(projectId, if (taskId in cur) cur - taskId else cur + taskId)
    }

    fun remove(projectId: String, ids: Collection<String>) = set(projectId, of(projectId) - ids.toSet())
}
