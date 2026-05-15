package com.mehmet.milo.service

import android.content.Context
import android.util.Log
import com.mehmet.milo.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CitaSeederService(private val context: Context) {

    private val db = AppDatabase.getDatabase(context)

    suspend fun seedCitalarSuspend(limit: Int = 1000): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val dao = db.citaDao()
                val existing = dao.count()
                if (existing > 0) {
                    Log.d("CitaSeederService", "Cita tablosunda $existing kayıt var — seeder atlandı.")
                    return@withContext false
                }

                for (i in 1..limit) {
                    val cita = Cita(
                        citaKonum = 0,                // Başlangıçta hepsi depoda
                        fotograflar = emptyList() // Seeder foto yok
                    )
                    dao.insert(cita)

                    if (i % 200 == 0) Log.d("CitaSeederService", "Inserted $i citalar")
                }

                Log.d("CitaSeederService", "✅ Seeding complete: $limit citalar added.")
                true
            } catch (e: Exception) {
                Log.e("CitaSeederService", "Exception: ${e.localizedMessage}")
                false
            }
        }
    }

    fun seedCitalar(limit: Int = 1000, onComplete: (Boolean) -> Unit) {
        CoroutineScope(Dispatchers.IO).launch {
            val result = seedCitalarSuspend(limit)
            withContext(Dispatchers.Main) {
                onComplete(result)
            }
        }
    }
}
