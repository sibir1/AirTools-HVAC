package com.montazh.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import java.io.File

@Database(
    entities = [
        Client::class, Project::class, RoomItem::class, Appointment::class, Visit::class,
        TaskItem::class, Material::class, Photo::class, Doc::class, Quote::class, QuoteRevision::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): AppDao

    companion object {
        const val NAME = "montazh.db"

        @Volatile
        private var instance: AppDb? = null

        fun get(ctx: Context): AppDb = instance ?: synchronized(this) {
            instance ?: androidx.room.Room
                .databaseBuilder(ctx.applicationContext, AppDb::class.java, NAME)
                .build()
                .also { instance = it }
        }

        /** Закрыть базу перед восстановлением резервной копии. */
        fun close() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}

/** Единая точка доступа к базе и к папкам с файлами. */
object Repo {
    lateinit var db: AppDb
        private set
    lateinit var dao: AppDao
        private set
    lateinit var photoDir: File
        private set
    lateinit var docDir: File
        private set
    lateinit var thumbDir: File
        private set
    lateinit var filesDir: File
        private set

    fun init(ctx: Context) {
        use(AppDb.get(ctx), ctx)
    }

    /** Подключить готовую базу (в автопроверках — базу в памяти). */
    fun use(base: AppDb, ctx: Context) {
        db = base
        dao = base.dao()
        photoDir = File(ctx.filesDir, "photos").also { it.mkdirs() }
        docDir = File(ctx.filesDir, "docs").also { it.mkdirs() }
        thumbDir = File(ctx.cacheDir, "thumbs").also { it.mkdirs() }
        filesDir = ctx.filesDir
    }

    fun photoFile(p: Photo) = File(photoDir, p.file)
    fun docFile(d: Doc) = File(docDir, d.file)
    fun thumbFile(p: Photo) = thumbOf(p.file)
    fun thumbOf(file: String) = File(thumbDir, "t_$file")
}
