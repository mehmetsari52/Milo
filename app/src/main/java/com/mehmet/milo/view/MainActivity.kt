package com.mehmet.milo.view

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import com.mehmet.milo.R
import com.mehmet.milo.databinding.ActivityMainBinding
import com.mehmet.milo.receiver.AriciTakvimNotificationReceiver
import java.util.Calendar

private lateinit var binding: ActivityMainBinding

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

//        // 🔹 Buraya ekle: ilk yüklemede veritabanını doldur
//        val prefs = getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
//        val firstRun = prefs.getBoolean("first_run_arici_takvim", true)
//        if (firstRun) {
//            com.mehmet.milo.util.AriciTakvimSeeder.seedDatabase(this) { success ->
//                if (success) {
//                    prefs.edit().putBoolean("first_run_arici_takvim", false).apply()
//                    Log.d("Seeder", "✅ AriciTakvim veritabanı ilk kez dolduruldu.")
//                } else {
//                    Log.e("Seeder", "❌ AriciTakvim veritabanı doldurulamadı!")
//                }
//            }
//        }


        //cancelDailyMorningAlarm(this)
        // 🔹 Günlük alarmı kontrol et ve gerekirse kur
        scheduleDailyMorningAlarm(this)
        handleIntent(intent)

        // 🔹 Kurulu alarmı kontrol et
        checkDailyMorningAlarm(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        when (intent.getStringExtra("open_fragment")) {
            "ariciTakvim" -> {
                navController.navigate(R.id.action_global_ariciTakvimFragment)
            }
        }
    }

    fun scheduleDailyMorningAlarm(context: Context, hour: Int = 10, minute: Int = 10) {
        val intent = Intent(context, AriciTakvimNotificationReceiver::class.java)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Önce varsa eski alarmı iptal et
        val existingPendingIntent = PendingIntent.getBroadcast(
            context,
            9999,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existingPendingIntent != null) {
            alarmManager.cancel(existingPendingIntent)
            Log.d("AlarmTest", "❌ Eski alarm iptal edildi")
        }

        // Yeni alarmı kur
        val newPendingIntent = PendingIntent.getBroadcast(
            context,
            9999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
        }
        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            newPendingIntent
        )

        val dateFormat = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
        Log.d("AlarmTest", "⏰ Yeni alarm kuruldu, tetikleme zamanı: ${dateFormat.format(calendar.time)}")
    }

    fun cancelDailyMorningAlarm(context: Context) {
        val intent = Intent(context, AriciTakvimNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            9999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        Log.d("AlarmTest", "❌ Günlük alarm iptal edildi")
    }

    // 🔹 Yeni fonksiyon: Alarmın kurulu olup olmadığını kontrol eder
    fun checkDailyMorningAlarm(context: Context) {
        val intent = Intent(context, AriciTakvimNotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            9999,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null) {
            Log.d("AlarmTest", "✅ Günlük alarm hâlâ kurulu.")
        } else {
            Log.d("AlarmTest", "⚠️ Günlük alarm bulunamadı, kurulu değil.")
        }



    }
}
