package com.montazh.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

private const val MAX_SIDE = 1600
private const val JPEG_QUALITY = 72

fun fileUri(ctx: Context, f: File): Uri =
    FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)

/** Сжимает снимок на месте, чтобы фото не занимали лишнего. */
fun shrinkInPlace(f: File) {
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, bounds)
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return
        var sample = 1
        while (longest / sample > MAX_SIDE * 2) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeFile(f.absolutePath, opts) ?: return
        val scale = MAX_SIDE.toFloat() / maxOf(bmp.width, bmp.height)
        val out = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        } else {
            bmp
        }
        FileOutputStream(f).use { out.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        if (out !== bmp) out.recycle()
        bmp.recycle()
    } catch (e: Exception) {
        // Файл остаётся как есть — хуже по размеру, но рабочий.
    }
}

fun copyToFile(ctx: Context, uri: Uri, target: File): Boolean = try {
    ctx.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(target).use { input.copyTo(it) }
    }
    target.exists() && target.length() > 0
} catch (e: Exception) {
    false
}

fun loadBitmap(f: File, maxSide: Int): Bitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.absolutePath, bounds)
    var sample = 1
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    while (longest / sample > maxSide * 2) sample *= 2
    BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
} catch (e: Exception) {
    null
}

fun openPdf(ctx: Context, f: File): Boolean = openFile(ctx, f, "application/pdf")

fun openFile(ctx: Context, f: File, mime: String): Boolean = try {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(fileUri(ctx, f), mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    ctx.startActivity(intent)
    true
} catch (e: Exception) {
    false
}

/** Маленькая копия снимка для сеток: грузится быстро и не занимает память. */
fun thumbFor(src: File, dst: File, side: Int = 360): File {
    if (dst.exists() && dst.lastModified() >= src.lastModified()) return dst
    try {
        val bmp = loadBitmap(src, side) ?: return src
        val scale = side.toFloat() / maxOf(bmp.width, bmp.height)
        val out = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        } else {
            bmp
        }
        FileOutputStream(dst).use { out.compress(Bitmap.CompressFormat.JPEG, 70, it) }
        if (out !== bmp) out.recycle()
        bmp.recycle()
        return dst
    } catch (e: Exception) {
        return src
    }
}

fun fileNameFromUri(ctx: Context, uri: Uri, fallback: String): String = try {
    var name = fallback
    ctx.contentResolver.query(uri, null, null, null, null)?.use { cur ->
        val idx = cur.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cur.moveToFirst()) {
            val v = cur.getString(idx)
            if (!v.isNullOrBlank()) name = v
        }
    }
    name
} catch (e: Exception) {
    fallback
}
