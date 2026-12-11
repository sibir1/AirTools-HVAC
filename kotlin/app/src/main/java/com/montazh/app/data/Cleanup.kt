package com.montazh.app.data

import java.io.File

/**
 * Очередь отложенной очистки. Записи попадают сюда внутри транзакции удаления,
 * а файлы стираются только после её фиксации. Перед удалением файла проверяется,
 * что на него больше не ссылается ни одна запись базы и ни один черновик, поэтому
 * после отката транзакции (записи остались) файл не трогается, а повтор после
 * перезапуска безопасен. Отсутствующий файл считается уже обработанным.
 *
 * Строки очереди: «photo:<файл>», «doc:<файл>», «remind:<id встречи>».
 */
object Cleanup {
    private val lock = Any()

    /** Файлы фото в незаконченных черновиках: их не трогаем. Задаёт интерфейс. */
    @Volatile
    var protectedPhotos: () -> Set<String> = { emptySet() }

    /** Снять напоминание встречи. Задаёт Activity. */
    @Volatile
    var cancelReminder: (String) -> Unit = {}

    private fun file() = File(Repo.filesDir, "cleanup-queue.txt")

    fun pending(): Set<String> = synchronized(lock) {
        val f = file()
        if (!f.exists()) emptySet() else f.readLines().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    private fun write(items: Set<String>) {
        val f = file()
        if (items.isEmpty()) {
            f.delete()
            return
        }
        // Пишем во временный файл и переименовываем: очередь не окажется обрезанной.
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.writeText(items.joinToString("\n"))
        if (!tmp.renameTo(f)) {
            f.writeText(items.joinToString("\n"))
            tmp.delete()
        }
    }

    fun enqueue(items: Collection<String>) {
        if (items.isEmpty()) return
        synchronized(lock) { write(pending() + items) }
    }

    fun photo(file: String) = "photo:$file"
    fun doc(file: String) = "doc:$file"
    fun remind(appointmentId: String) = "remind:$appointmentId"

    /** Обработать очередь. Вызывается после удаления и при запуске приложения. */
    suspend fun run() {
        val dao = Repo.dao
        val items = pending()
        if (items.isEmpty()) return
        val keep = protectedPhotos()
        val done = mutableSetOf<String>()
        for (item in items) {
            try {
                val kind = item.substringBefore(':')
                val value = item.substringAfter(':')
                when (kind) {
                    "photo" -> if (dao.photoFileUses(value) == 0 && value !in keep) {
                        File(Repo.photoDir, value).delete()
                        Repo.thumbOf(value).delete()
                    }
                    "doc" -> if (dao.docFileUses(value) == 0) File(Repo.docDir, value).delete()
                    "remind" -> {
                        val a = dao.appointmentNow(value)
                        if (a == null || a.status != 0) cancelReminder(value)
                    }
                }
                done.add(item)
            } catch (e: Exception) {
                // Оставляем в очереди: попробуем при следующем запуске.
            }
        }
        synchronized(lock) { write(pending() - done) }
    }
}
