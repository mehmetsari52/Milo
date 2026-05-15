package com.mehmet.milo.util

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhotoSaver {

    // kovan veya cita klasörüne fotoğraf kaydet
    fun savePhoto(context: Context, bitmap: Bitmap, type: String, number: Int): String? {
        // type: "kovan" veya "cita"
        val baseDir = File(context.filesDir, "VizzBeesPhotos/$type${number}")
        if (!baseDir.exists()) baseDir.mkdirs()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "${type}_${number}_$timestamp.jpg"
        val file = File(baseDir, fileName)

        return try {
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            file.absolutePath // Room’da saklanacak path
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }
}
