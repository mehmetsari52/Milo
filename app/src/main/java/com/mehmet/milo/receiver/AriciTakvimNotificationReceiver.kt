package com.mehmet.milo.receiver

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import com.mehmet.milo.data.AppDatabase
import com.mehmet.milo.view.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date

class AriciTakvimNotificationReceiver : BroadcastReceiver() {

    private val CHANNEL_ID = "ariciTakvimChannel"

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("AlarmManagerTest", "✅ Alarm tetiklendi: ${System.currentTimeMillis()}")

        // 🔹 Room DB işlemlerini coroutine ile arka planda çalıştır
        CoroutineScope(Dispatchers.IO).launch {
            val takvimDao = AppDatabase.getDatabase(context).ariciTakvimDao()
            val allTakvim: List<AriciTakvim> = takvimDao.getAllTakvimSnapshot()

            Log.d("AlarmManagerTest", "📋 Toplam takvim kaydı: ${allTakvim.size}")
            allTakvim.forEach { takvim ->
                Log.d(
                    "AlarmManagerTest",
                    "📝 Kayıt: id=${takvim.id}, baslik=${takvim.baslik}, hedefTarih=${takvim.hedefTarih}, yapildi=${takvim.yapildi}"
                )
            }

            val now = Calendar.getInstance()
            val today = now.time
            val sevenDaysLater = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 7) }.time

            if (allTakvim.isEmpty()) {
                Log.d("AlarmManagerTest", "⚠️ Takvim kaydı yok, bildirim gönderilmeyecek.")
            }

            for (takvim in allTakvim) {
                val hedefTarih = takvim.hedefTarih ?: continue
                if (takvim.yapildi) continue

                val notificationTitle: String = when {
                    hedefTarih.before(today) -> "Bakım tarihi geçti: ${takvim.baslik}"
                    isSameDay(hedefTarih, today) -> "Bugün bakım planınız var: ${takvim.baslik}"
                    hedefTarih.after(today) && hedefTarih <= sevenDaysLater -> "Yaklaşan bakım: ${takvim.baslik}"
                    else -> continue
                }

                createNotificationChannel(context)

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    putExtra("open_fragment", "ariciTakvim")
                }

                val pendingIntent = PendingIntent.getActivity(
                    context,
                    takvim.id,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(notificationTitle)
                    .setContentText("Arı bakım takvimi hatırlatması")
                    .setContentIntent(pendingIntent)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)

                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ActivityCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    Log.d("AlarmManagerTest", "📢 Bildirim gönderiliyor: ${takvim.baslik}")
                    val manager =
                        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(takvim.hashCode(), builder.build())
                } else {
                    Log.d("AlarmManagerTest", "⚠️ Bildirim izni yok: ${takvim.baslik}")
                }
            }
        }
    }

    private fun isSameDay(date1: Date, date2: Date): Boolean {
        val cal1 = Calendar.getInstance().apply { time = date1 }
        val cal2 = Calendar.getInstance().apply { time = date2 }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Arıcı Takvim Bildirimleri"
            val descriptionText = "Bakım hatırlatmaları"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance)
            channel.description = descriptionText
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        fun scheduleTestAlarm(context: Context) {
            val intent = Intent(context, AriciTakvimNotificationReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val triggerAtMillis = System.currentTimeMillis() + 5000 // 5 saniye sonra

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    Log.w("AlarmManagerTest", "⚠️ Exact alarm izni yok!")
                    return
                }
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } catch (e: SecurityException) {
                    Log.e("AlarmManagerTest", "⚠️ Exact alarm kurulamadı: ${e.message}")
                }
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }

            Log.d("AlarmManagerTest", "⏰ Test alarmı kuruldu, tetikleme: $triggerAtMillis")
        }
    }
}
