package com.mehmet.milo.service

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.mehmet.milo.R
import com.mehmet.milo.view.AnaMenuFragmentDirections

class SpeechReceiverActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Temiz bir layout kullanıyoruz (NavHostFragment barındıran activity)
        setContentView(R.layout.activity_speech_receiver)

        val command = intent.getStringExtra("command")
        if (command != null) {
            handleCommand(command)
        }

        // Aktiviteyi açtıktan sonra kapatıyoruz (görünmez)
        finish()
    }

    private fun handleCommand(command: String) {
        // AnaMenuFragment üzerinde navigation yapmak için
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController: NavController = navHostFragment.navController

        when (command) {
            "not_ekle" -> {
                // Burada yetki ve yetkiliKovanlar varsayılan veya geçerli değerlerle geçilebilir
                val action = AnaMenuFragmentDirections
                    .actionAnaMenuFragmentToNotEkleFragment()
                navController.navigate(action)
            }
        }
    }
}
