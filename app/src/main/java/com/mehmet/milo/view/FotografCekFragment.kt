package com.mehmet.milo.view

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.Navigation
import com.google.common.util.concurrent.ListenableFuture
import com.mehmet.milo.R
import com.mehmet.milo.data.AppDatabase
import com.mehmet.milo.databinding.FragmentFotografCekBinding
import com.mehmet.milo.model.Fotograf
import com.mehmet.milo.service.SpeechService
import com.mehmet.milo.util.PhotoSaver
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class FotografCekFragment : Fragment() {

    private var _binding: FragmentFotografCekBinding? = null
    private val binding get() = _binding!!

    private var selectedTarget: String? = null
    private var isCita: Boolean = false

    // bitmap + target + yüz + not
    private val pendingPhotos = mutableListOf<PendingPhoto>()

    private var isBound = false
    private var speechBinder: SpeechService.LocalBinder? = null
    private var cameraProviderFuture: ListenableFuture<ProcessCameraProvider>? = null
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var lastProcessedText = ""

    private var selectedYuz: String = "ön"

    // 🔹 Not ekleme ile ilgili değişkenler
    private var waitingForNote = false
    private var tempNoteBuffer: String = ""

    private val permissions = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO
    )

    private fun hasPermissions(): Boolean {
        return permissions.all {
            ContextCompat.checkSelfPermission(requireContext(), it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private val permissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val granted = results.values.all { it }
            if (granted) {
                startCamera()
                startListening()
                speak("Fotoğraf kayıt moduna hoş geldiniz. Lütfen 'Kayıt' deyin.")
            } else {
                Toast.makeText(requireContext(), "Kamera ve mikrofon izinleri gerekli.", Toast.LENGTH_LONG).show()
            }
        }

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): android.view.View {
        _binding = FragmentFotografCekBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: android.view.View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Intent(requireContext(), SpeechService::class.java).also {
            requireContext().bindService(it, connection, Context.BIND_AUTO_CREATE)
        }

        cameraExecutor = Executors.newSingleThreadExecutor()

        if (hasPermissions()) {
            startCamera()
            startListening()
            speak("Fotoğraf kayıt moduna hoş geldiniz. Lütfen 'Kayıt' deyin.")
        } else {
            permissionsLauncher.launch(permissions)
        }

        binding.btnCapture.setOnClickListener { takePhoto() }
        binding.btnSave.setOnClickListener { saveAllPhotos() }
    }

    private fun startCamera() {
        cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture?.addListener({
            val cameraProvider = cameraProviderFuture?.get()
            val preview = androidx.camera.core.Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }
            imageCapture = ImageCapture.Builder().build()
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(viewLifecycleOwner, cameraSelector, preview, imageCapture)
            } catch (exc: Exception) {
                Log.e("CameraX", "Camera binding failed", exc)
                Toast.makeText(requireContext(), "Camera binding failed: ${exc.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun takePhoto() {
        if (selectedTarget.isNullOrEmpty()) {
            Toast.makeText(requireContext(), "Önce kovan veya çıta seçin.", Toast.LENGTH_SHORT).show()
            speak("Önce kovan veya çıta seçin.")
            return
        }

        val imageCapture = imageCapture
        if (imageCapture == null) {
            Toast.makeText(requireContext(), "Camera hazır değil.", Toast.LENGTH_SHORT).show()
            return
        }

        imageCapture.takePicture(
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = imageProxyToBitmap(image)
                    if (bitmap != null) {
                        val target = selectedTarget ?: ""
                        pendingPhotos.add(PendingPhoto(bitmap, target, selectedYuz, ""))

                        binding.ivPhoto.setImageBitmap(bitmap)
                        speak("Fotoğraf kaydedildi..")
                        Toast.makeText(requireContext(), "Fotoğraf kaydedildi.", Toast.LENGTH_SHORT).show()
                    } else {
                        speak("Fotoğraf dönüştürülemedi.")
                        Toast.makeText(requireContext(), "Fotoğraf dönüştürülemedi.", Toast.LENGTH_SHORT).show()
                    }
                    image.close()
                }

                override fun onError(exception: ImageCaptureException) {
                    speak("Fotoğraf çekilemedi: ${exception.message}")
                    Toast.makeText(requireContext(), "Fotoğraf çekilemedi: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        val buffer = imageProxy.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    private fun startListening() {
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(requireContext())
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onResults(results: Bundle?) {
                val spokenText = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim() ?: ""

                if (spokenText.isNotBlank() && spokenText != lastProcessedText) {
                    lastProcessedText = spokenText
                    Toast.makeText(requireContext(), "Ses komutu: $spokenText", Toast.LENGTH_SHORT).show()
                    processVoiceCommand(spokenText)
                }

                if (isListening) restartListening(intent)
            }

            override fun onError(error: Int) {
                if (isListening) restartListening(intent)
            }

            override fun onEndOfSpeech() {}

            private fun restartListening(intent: Intent) {
                try {
                    speechRecognizer?.cancel()
                    speechRecognizer?.startListening(intent)
                } catch (_: Exception) {
                }
            }
        })

        isListening = true
        speechRecognizer?.startListening(intent)
    }

    private fun stopListening() {
        isListening = false
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
    }

    fun processVoiceCommand(command: String) {
        val text = convertTurkishNumberToDigit(command.lowercase(Locale("tr", "TR")).trim())
        binding.tvCommand.text = command
        Toast.makeText(requireContext(), "İşlenen komut: $text", Toast.LENGTH_SHORT).show()

        // 🔹 Not ekleme modunu kontrol
        if (waitingForNote) {
            when {
                text.contains("ekle") || text.contains("kaydet") || text.contains("tamam") -> {
                    if (tempNoteBuffer.isNotBlank() && pendingPhotos.isNotEmpty()) {
                        pendingPhotos.last().not = tempNoteBuffer
                        speak("Not kaydedildi.")
                        tempNoteBuffer = ""
                        waitingForNote = false
                    } else speak("Henüz bir not söylenmedi.")
                    return
                }
                else -> {
                    if (tempNoteBuffer.isNotEmpty()) tempNoteBuffer += " "
                    tempNoteBuffer += text
                    binding.tvCommand.text = "Not taslağı: $tempNoteBuffer"
                    return
                }
            }
        }

        when {
            text.contains("kayıt") -> speak("Numara?")
            text.matches(Regex("kovan\\s*\\d+")) -> {
                selectedTarget = text.replace("\\s".toRegex(), "")
                isCita = false
                binding.tvSelectedTarget.text = "Seçilen Kovan: $selectedTarget"
                speak("$selectedTarget seçildi. Fotoğraf çekebilirsiniz.")
            }

            text.matches(Regex("çıta\\s*\\d+\\s*(ön|arka)?")) || text.matches(Regex("cita\\s*\\d+\\s*(ön|arka)?")) -> {
                val num = Regex("(\\d+)").find(text)?.value ?: ""
                selectedTarget = "cita$num"
                selectedYuz = if (text.contains("arka")) "arka" else "ön"
                isCita = true
                binding.tvSelectedTarget.text = "Seçilen Çıta: $selectedTarget ($selectedYuz)"
                speak("Çıta $num $selectedYuz seçildi.")
            }

            text.contains("çek") || text.contains("bir tane daha") || text.contains("devam") -> takePhoto()

            text.contains("not ekle") || text.contains("not al") || text.contains("not") -> {
                if (pendingPhotos.isNotEmpty()) {
                    waitingForNote = true
                    tempNoteBuffer = ""
                    speak("Notunuzu söyleyin.")
                } else speak("Henüz kaydedilmiş bir fotoğraf yok.")
            }

            text.contains("değiştir") -> {
                val match = Regex("(kovan|çıta|cita)\\s*(\\d+)").find(text)
                if (match != null) {
                    val type = match.groupValues[1]
                    val num = match.groupValues[2]
                    selectedTarget = if (type == "kovan") "kovan$num" else "cita$num"
                    selectedYuz = "ön"
                    isCita = type != "kovan"
                    binding.tvSelectedTarget.text = "Seçilen: $selectedTarget ($selectedYuz)"
                    speak("$selectedTarget $selectedYuz seçildi.")
                }
            }

            text.contains("bitir") || text.contains("tamam") || text.contains("çık") -> {
                saveAllPhotos()
                speak("Kayıt tamamlandı. Ana menüye dönülüyor.")
                stopCamera()
                stopListening()
                safeNavigateToMainMenu()
            }

            text.contains("iptal") -> {
                pendingPhotos.clear()
                speak("İşlem iptal edildi. Kaydedilmemiş fotoğraflar silindi.")
            }
        }
    }

    private fun safeNavigateToMainMenu() {
        if (isAdded && view != null) {
            Navigation.findNavController(requireView())
                .navigate(R.id.action_fotografCekFragment_to_anaMenuFragment)
        }
    }

    private fun stopCamera() {
        cameraProviderFuture?.get()?.unbindAll()
    }

    private fun convertTurkishNumberToDigit(text: String): String {
        val map = mapOf(
            "bir" to "1",
            "iki" to "2",
            "üç" to "3",
            "dört" to "4",
            "beş" to "5",
            "altı" to "6",
            "yedi" to "7",
            "sekiz" to "8",
            "dokuz" to "9",
            "on" to "10"
        )
        var result = text
        map.forEach { (key, value) -> result = result.replace("\\b$key\\b".toRegex(), value) }
        return result
    }

    private fun saveAllPhotos() {
        if (pendingPhotos.isEmpty()) {
            speak("Kaydedilecek fotoğraf yok.")
            Toast.makeText(requireContext(), "Kaydedilecek fotoğraf yok.", Toast.LENGTH_SHORT).show()
            return
        }

        val db = AppDatabase.getDatabase(requireContext())
        val gson = com.google.gson.Gson()

        lifecycleScope.launch {
            pendingPhotos.forEach { p ->

                // Fotoğrafı kaydet
                val savedPath = PhotoSaver.savePhoto(
                    requireContext(),
                    p.bitmap,
                    if (p.target.startsWith("cita")) "cita" else "kovan",
                    Regex("\\d+").find(p.target)?.value?.toInt() ?: 0
                )

                if (savedPath != null) {
                    val foto = Fotograf(
                        url = savedPath,
                        tarih = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                            .format(System.currentTimeMillis()),
                        not = p.not,
                        yuz = p.yuz
                    )

                    if (p.target.startsWith("cita")) {
                        val dao = db.citaDao()
                        val citaId = Regex("\\d+").find(p.target)?.value?.toInt() ?: 0
                        val existing = dao.getCita(citaId)

                        val fotoJson = gson.toJson(foto.copy(yuz = p.yuz))

                        if (existing != null) {
                            val updatedFotos = existing.fotograflar.toMutableList()
                            updatedFotos.add(fotoJson)
                            dao.insert(existing.copy(fotograflar = updatedFotos))
                        } else {
                            val newCita = Cita(
                                citaId = citaId,
                                citaKonum = 0,
                                fotograflar = listOf(fotoJson)
                            )
                            dao.insert(newCita)
                        }

                    } else {
                        val dao = db.kovanDao()
                        val kovanId = Regex("\\d+").find(p.target)?.value?.toInt() ?: 0
                        val existing = dao.getKovan(kovanId)
                        if (existing != null) {
                            val fotosList = existing.fotograflar.toMutableList()
                            fotosList.add(gson.toJson(foto))
                            dao.insert(existing.copy(fotograflar = fotosList))
                        } else {
                            val newKovan = Kovan(
                                kovanId = kovanId,
                                fotograflar = listOf(gson.toJson(foto))
                            )
                            dao.insert(newKovan)
                        }
                    }
                }
            }

            pendingPhotos.clear()
            speak("Tüm fotoğraflar kaydedildi.")
        }
    }

    private val connection = object : android.content.ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: android.os.IBinder?) {
            speechBinder = service as? SpeechService.LocalBinder
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            speechBinder = null
            isBound = false
        }
    }

    private fun speak(message: String) {
        if (isBound) {
            speechBinder?.speak(message, "TTS_FOTOGRAF") {}
        } else {
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopListening()
        cameraExecutor.shutdown()
        stopCamera()
        speechRecognizer?.destroy()
        speechRecognizer = null
        if (isBound) {
            requireContext().unbindService(connection)
            isBound = false
        }
        _binding = null
    }
}

data class PendingPhoto(
    val bitmap: Bitmap,
    val target: String,
    val yuz: String = "ön",
    var not: String = ""
)
