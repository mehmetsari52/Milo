package com.mehmet.milo.util

import android.content.Context
import com.mehmet.milo.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

object AriciTakvimSeeder {

    // Varsayılan: mevcut yıl için seed yap
    fun seedDatabase(context: Context, onComplete: (Boolean) -> Unit) {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        seedDatabaseForYear(context, year, onComplete)
    }

    fun seedDatabaseForYear(context: Context, year: Int, onComplete: (Boolean) -> Unit) {
        val db = AppDatabase.getDatabase(context)

        val taskList = listOf(
            "Arı kovanlarının kışlık durumu" to "15.01.$year",
            "Kovanlarda gıda kontrolü ve takviyesi" to "20.01.$year",
            "Varroa mücadelesi ve hijyen kontrolü" to "25.01.$year",
            "Kış uykusundaki arıların gözlemi" to "05.02.$year",
            "Kovanların açılması ve kontrolleri" to "10.03.$year",
            "Ana arı ve koloni sağlığı değerlendirmesi" to "15.03.$year",
            "İlk şeker takviyesi veya erken besleme" to "20.03.$year",
            "Varroa ve diğer hastalık kontrolleri" to "25.04.$year",
            "Çiçeklenmeye bağlı bal üretimine hazırlık" to "05.05.$year",
            "Kovan genişletme, çıta ekleme" to "15.05.$year",
            "Arıların uçuş alanının kontrolü" to "25.05.$year",
            "Koloni güçlendirme ve ana arı takvimi" to "10.06.$year",
            "Bal hasadı planlaması" to "10.07.$year",
            "Kovanın havalandırması ve nem kontrolü" to "20.07.$year",
            "Hastalık ve zararlı takibi" to "05.08.$year",
            "Arıların stresten korunması" to "20.08.$year",
            "Bal stoğu ve kışlık besleme" to "10.09.$year",
            "Kovan içi temizlik" to "20.09.$year",
            "Ana arı değiştirme ve kolonilerin güçlendirilmesi" to "01.10.$year",
            "Varroa ve diğer zararlılar için son uygulamalar" to "20.10.$year",
            "Kovan kapatma ve izolasyon" to "05.11.$year",
            "Kışlık besin takviyesi" to "20.11.$year",
            "Kış boyunca arıların izlenmesi" to "05.12.$year",
            "Gelecek sezon planlaması" to "20.12.$year"
        )


        val sdf = java.text.SimpleDateFormat("dd.MM.yyyy", java.util.Locale.getDefault())

        CoroutineScope(Dispatchers.IO).launch {
            try {
                taskList.forEach { (baslik, tarihStr) ->
                    val hedefTarih = try { sdf.parse(tarihStr) } catch (e: Exception) { null }
                    val takvimItem = AriciTakvim(
                        baslik = baslik,
                        hedefTarih = hedefTarih,
                        yapildi = false,
                        yapildiTarih = null
                    )
                    db.ariciTakvimDao().insert(takvimItem)
                }
                withContext(Dispatchers.Main) { onComplete(true) }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { onComplete(false) }
            }
        }
    }
}
