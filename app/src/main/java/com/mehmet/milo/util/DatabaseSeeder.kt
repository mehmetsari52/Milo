package com.mehmet.milo.util

import android.content.Context
import com.mehmet.milo.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date

object DatabaseSeeder {
    /**
     * Eğer gelirler tablosu boşsa bir örnek kayıt ekler.
     * Çağırırken dikkat: sadece bir kere (ör. uygulama ilk çalıştırıldığında) çağırabilirsiniz.
     */
    fun seedIfEmpty(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getDatabase(context)
            val list = db.gelirlerDao().getAllGelirlerOnce()
            if (list.isEmpty()) {
                val sample = Gelirler(
                    tarihGelir = Date(),
                    gelirTuru = "Bal Satışı",
                    birimFiyatGelir = "21,02",
                    adetGelir = "3",
                    toplamTutarGelir = "63,06",
                    aciklamaGelir = "Örnek kayıt: Seyhan ablamın balı"
                )
                db.gelirlerDao().insertGelir(sample)
            }
        }
    }
}
