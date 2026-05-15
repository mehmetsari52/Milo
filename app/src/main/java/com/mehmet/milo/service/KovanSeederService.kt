package com.mehmet.milo.service

import android.content.Context
import android.util.Log
import com.mehmet.milo.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class KovanSeederService(private val context: Context) {

    private val db = AppDatabase.getDatabase(context)

    suspend fun seedKovanlarSuspend(limit: Int = 100): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val dao = db.kovanDao()
            val existing = dao.count()
            if (existing > 0) {
                Log.d("KovanSeederService", "Kovan tablosunda $existing kayıt var — seeder atlandı.")
                return@withContext false
            }

            for (i in 1..limit) {
                val kovan = Kovan(
                    konum = 0,                // Başlangıçta depoda olabilir
                    citalar = emptyList(),    // Çitalar sonradan eklenecek
                    fotograflar = emptyList() // Seeder foto yok
                )
                dao.insert(kovan)
            }

            Log.d("KovanSeederService", "✅ $limit kovan Room'a eklendi.")
            true
        } catch (e: Exception) {
            Log.e("KovanSeederService", "Seeder hatası: ${e.localizedMessage}")
            false
        }
    }
}
