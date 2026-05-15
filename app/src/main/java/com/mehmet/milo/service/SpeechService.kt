package com.mehmet.milo.service

import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class SpeechService : Service(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private val binder = LocalBinder()
    private var onCompleteCallback: (() -> Unit)? = null

    inner class LocalBinder : Binder() {
        fun getService(): SpeechService = this@SpeechService

        fun speak(
            text: String,
            utteranceId: String = "DEFAULT_ID",
            onComplete: (() -> Unit)? = null
        ) {
            this@SpeechService.onCompleteCallback = onComplete
            speakTextInternal(text, utteranceId)
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        tts = TextToSpeech(this, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale("tr", "TR")
        } else {
            Log.e("SpeechService", "TTS init failed")
        }
    }

    private fun speakTextInternal(text: String, utteranceId: String) {
        tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onError(utteranceId: String?) {}
            override fun onDone(utteranceIdDone: String?) {
                onCompleteCallback?.invoke()
            }
        })
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
    }
}
