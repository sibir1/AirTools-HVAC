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

    /** Удаление файла; в автопроверках подменяется, чтобы изобразить отказ файловой системы. */
    @Volatile
    internal var deleteFile: (File) -> Boolean = { it.delete() }

    /** true — файла больше нет на диске. */
    private fun removeFile(f: File): Boolean {
        if (!f.exists()) return true
        deleteFile(f)
        return !f.exists()
    }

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
                // Задание выполнено, только если файл удалён или его уже нет.
                // File.delete() может вернуть false без исключения — тогда задание остаётся в очереди.
                val finished = when (kind) {
                    "photo" -> if (dao.photoFileUses(value) > 0 || value in keep) {
                        true // файл снова нужен записи или черновику — не трогаем
                    } else {
                        // Оригинал и миниатюру проверяем отдельно: оба должны исчезнуть.
                        val original = removeFile(File(Repo.photoDir, value))
                        val thumb = removeFile(Repo.thumbOf(value))
                        original && thumb
                    }
                    "doc" -> dao.docFileUses(value) > 0 || removeFile(File(Repo.docDir, value))
                    "remind" -> {
                        val a = dao.appointmentNow(value)
                        if (a == null || a.status != 0) cancelReminder(value)
                        true
                    }
                    else -> true
                }
                if (finished) done.add(item)
            } catch (e: Exception) {
                // Оставляем в очереди: попробуем при следующем запуске.
            }
        }
        synchronized(lock) { write(pending() - done) }
    }
}
