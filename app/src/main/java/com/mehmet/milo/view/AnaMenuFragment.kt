package com.mehmet.milo.view

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.mehmet.milo.R
import com.mehmet.milo.databinding.FragmentAnaMenuBinding
import com.mehmet.milo.service.SpeechService
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class AnaMenuFragment : Fragment() {

    private var _binding: FragmentAnaMenuBinding? = null
    private val binding get() = _binding!!

    private val PREFS_NAME = "app_prefs"
    private val KEY_CONTINUOUS = "switch_continuous"
    private val RECORD_AUDIO_REQUEST_CODE = 101
    private val CAMERA_REQUEST_CODE = 102

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var lastProcessedText = ""

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnaMenuBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // ------------------- Room Seeder: Çıtalar -------------------
        val seededCitalar = prefs.getBoolean("citalar_seeded_room", false)
        if (!seededCitalar) {
            lifecycleScope.launch {
                val seeder = com.mehmet.milo.service.CitaSeederService(requireContext())
                val ok = seeder.seedCitalarSuspend(1000)
                if (ok) {
                    prefs.edit().putBoolean("citalar_seeded_room", true).apply()
                    Log.d("AnaMenuFragment", "✅ Citalar Room'a eklendi (1000 adet).")
                } else {
                    Log.d("AnaMenuFragment", "⚠️ Cita seeding skipped or failed.")
                }
            }
        }

        // ------------------- Room Seeder: Kovanlar -------------------
        val seededKovanlar = prefs.getBoolean("kovanlar_seeded_room", false)
        if (!seededKovanlar) {
            lifecycleScope.launch {
                val seeder = com.mehmet.milo.service.KovanSeederService(requireContext())
                val ok = seeder.seedKovanlarSuspend(50)
                if (ok) {
                    prefs.edit().putBoolean("kovanlar_seeded_room", true).apply()
                    Log.d("AnaMenuFragment", "✅ 50 Kovan Room'a eklendi.")
                } else {
                    Log.d("AnaMenuFragment", "⚠️ Kovan seeding skipped or failed.")
                }
            }
        }

        // ------------------- Ana klasörleri oluşturma: izin kontrolü -------------------
        checkPermissionsAndCreateFolders()

        // ------------------- Switch durumunu SharedPreferences'tan yükle -------------------
        binding.switchContinuous.isChecked = prefs.getBoolean(KEY_CONTINUOUS, false)

        // ------------------- Buton navigasyonları -------------------
        binding.btnKovanlar.setOnClickListener {
            findNavController().navigate(R.id.action_anaMenuFragment_to_tumKovanlarListeFragment)
        }

        binding.btnAriciTakvim.setOnClickListener {
            findNavController().navigate(R.id.action_anaMenuFragment_to_ariciTakvimFragment)
        }

        binding.btnNotlar.setOnClickListener {
            findNavController().navigate(R.id.action_anaMenuFragment_to_notlarFragment)
            if (binding.switchContinuous.isChecked) speak("Notlar sayfası açılıyor")
        }

        binding.btnGelirGider.setOnClickListener {
            findNavController().navigate(R.id.action_anaMenuFragment_to_gelirGiderFragment)
        }

        // ------------------- Sesli komut dinleme switch’i -------------------
        binding.switchContinuous.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_CONTINUOUS, isChecked).apply()
            if (isChecked) {
                speak("Sürekli dinleme aktif")
                requestMicrophonePermissionAndStart()
            } else {
                speak("Sürekli dinleme kapalı")
                stopListening()
            }
        }

        if (binding.switchContinuous.isChecked) {
            speak("Sürekli dinleme aktif")
            requestMicrophonePermissionAndStart()
        }
    }

    // ------------------- Ana klasör oluşturma -------------------
    private fun checkPermissionsAndCreateFolders() {
        val cameraPermission = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
        val micPermission = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO)

        if (cameraPermission == PackageManager.PERMISSION_GRANTED && micPermission == PackageManager.PERMISSION_GRANTED) {
            createPhotoFolders()
        } else {
            requestPermissions(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
                CAMERA_REQUEST_CODE
            )
        }
    }

    private fun createPhotoFolders() {
        val baseDir = File(requireContext().filesDir, "VizzBeesPhotos")
        val kovanlarDir = File(baseDir, "kovanlar")
        val citalarDir = File(baseDir, "citalar")

        if (!kovanlarDir.exists()) kovanlarDir.mkdirs()
        if (!citalarDir.exists()) citalarDir.mkdirs()

        Log.d("AnaMenuFragment", "✅ Ana klasörler oluşturuldu: ${baseDir.absolutePath}")
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_REQUEST_CODE) {
            val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            if (allGranted) {
                createPhotoFolders()
                speak("Kamera ve mikrofon izinleri verildi, klasörler oluşturuldu")
            } else {
                speak("İzinler verilmedi, fotoğraf çekme özelliği çalışmayacak")
            }
        } else if (requestCode == RECORD_AUDIO_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                speak("Mikrofon izni verildi")
                startContinuousListening()
            } else {
                speak("Mikrofon izni verilmedi, sesli komut kullanılamaz")
            }
        }
    }

    // ------------------- Sesli konuşma -------------------
    private fun speak(message: String) {
        val intent = Intent(requireContext(), SpeechService::class.java)
        intent.putExtra("speak", message)
        requireContext().startService(intent)
    }

    private fun requestMicrophonePermissionAndStart() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startContinuousListening()
        } else {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), RECORD_AUDIO_REQUEST_CODE)
        }
    }

    private fun startContinuousListening() {
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(requireContext())
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onEndOfSpeech() {}

            override fun onResults(results: Bundle?) {
                val spokenText = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.lowercase(Locale("tr", "TR"))?.trim()
                    ?.replace("\\s+".toRegex(), " ") ?: ""

                if (spokenText.isNotBlank() && spokenText != lastProcessedText) {
                    lastProcessedText = spokenText

                    when {
                        spokenText.contains("not ekle") -> {
                            findNavController().navigate(R.id.action_anaMenuFragment_to_notEkleFragment)
                            speak("Not ekleme sayfası açılıyor")
                        }
                        spokenText.contains("kayıt") ||
                                spokenText.contains("kayıt al") ||
                                spokenText.contains("fotoğraf çek") -> {
                            findNavController().navigate(R.id.action_anaMenuFragment_to_fotografCekFragment)
                            speak("Fotoğraf çekme sayfası açılıyor")
                        }
                    }
                }

                if (isListening) restartListening(intent)
            }

            override fun onError(error: Int) {
                Log.e("AnaMenuFragment", "Speech error: $error")
                if (isListening) restartListening(intent)
            }

            private fun restartListening(intent: Intent) {
                try {
                    speechRecognizer?.cancel()
                    speechRecognizer?.startListening(intent)
                } catch (e: Exception) {
                    Log.e("AnaMenuFragment", "Restart failed: ${e.localizedMessage}")
                }
            }
        })

        isListening = true
        speechRecognizer?.startListening(intent)
    }

    private fun stopListening() {
        isListening = false
        speechRecognizer?.stopListening()
        speechRecognizer?.cancel()
        speechRecognizer?.destroy()
        speechRecognizer = null
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopListening()
        _binding = null
    }
}
