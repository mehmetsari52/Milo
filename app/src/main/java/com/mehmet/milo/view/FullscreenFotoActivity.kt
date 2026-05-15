package com.mehmet.milo.view

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.mehmet.milo.R
import com.ortiz.touchview.TouchImageView
import com.squareup.picasso.Picasso
import java.io.File

class FullscreenFotoActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FOTO_URL = "extra_foto_url"
        private const val TAG = "FullscreenFotoActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fullscreen_foto)

        val fotoUrl = intent.getStringExtra(EXTRA_FOTO_URL)
        Log.d(TAG, "Intent ile gelen fotoUrl: $fotoUrl")

        val touchImageView = findViewById<TouchImageView>(R.id.touchImageView)

        if (!fotoUrl.isNullOrEmpty()) {
            val file = File(fotoUrl)
            if (file.exists()) {
                Log.d(TAG, "Dosya bulundu: ${file.absolutePath}")
                Picasso.get()
                    .load(file)
                    .placeholder(android.R.color.darker_gray)
                    .fit()
                    .centerInside()
                    .into(touchImageView)
            } else {
                Log.e(TAG, "Dosya bulunamadı: ${file.absolutePath}")
                touchImageView.setImageResource(android.R.color.darker_gray)
            }
        } else {
            Log.e(TAG, "fotoUrl null veya boş")
            touchImageView.setImageResource(android.R.color.darker_gray)
        }

        // Tıklayınca Activity kapanacak
        touchImageView.setOnClickListener { finish() }
    }
}
