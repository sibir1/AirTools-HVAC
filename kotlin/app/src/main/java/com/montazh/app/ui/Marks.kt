package com.montazh.app.ui

import androidx.compose.runtime.mutableStateMapOf

/**
 * Задачи, отмеченные галочкой на экране проекта, но ещё не закрытые отчётом.
 * Это единственный источник отметок для отчёта: черновик их не копирует, поэтому
 * снятая на карточке галочка сразу пропадает и из «Сделано».
 * Три вида отметок, у каждого свой ключ:
 * - card = id встречи — отметки конкретной встречи (проект открыт из неё или она выбрана для отчёта);
 * - card = [WALKIN] — отметки внепланового отчёта;
 * - card = null — временный выбор на карточке проекта, открытого из «Проектов», пока встреча не выбрана.
 * Когда мастер выбирает, для чего отчёт, временный выбор один раз переносится к этой встрече
 * (или к внеплановому отчёту) и только потом очищается — см. [bind].
 * Хранятся в настройках и переживают перезапуск.
 */
object Marks {
    /** Ключ отметок внепланового отчёта. */
    const val WALKIN = "walkin"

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

    /**
     * Перенести отметки карточки [from] к отчёту [to]: объединить и одной записью в настройках
     * сохранить новые отметки и очистить прежние. Если [from] == [to], ничего не делает.
     */
    fun bind(projectId: String, from: String?, to: String) {
        if (from == to) return
        val moving = of(projectId, from)
        if (moving.isEmpty()) return
        val target = of(projectId, to) + moving
        val ok = Platform.api.prefs().edit()
            .putStringSet(key(projectId, to), target)
            .remove(key(projectId, from))
            .commit()
        if (ok) {
            cache[key(projectId, to)] = target
            cache[key(projectId, from)] = emptySet()
        }
    }

    /** Забыть прочитанное в памяти — как после перезапуска приложения. Для автопроверок. */
    internal fun forgetCache() = cache.clear()
}
