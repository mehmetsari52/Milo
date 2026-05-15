package com.mehmet.milo.view

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.Navigation
import com.mehmet.milo.R
import com.mehmet.milo.databinding.FragmentNotEkleBinding
import com.mehmet.milo.model.Note
import com.mehmet.milo.service.SpeechService
import com.mehmet.milo.viewmodel.NoteViewModel
import java.util.Locale

class NotEkleFragment : Fragment() {

    private var _binding: FragmentNotEkleBinding? = null
    private val binding get() = _binding!!

    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var lastProcessedText = ""

    private var isBound = false
    private var speechBinder: SpeechService.LocalBinder? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotEkleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        Intent(requireContext(), SpeechService::class.java).also {
            requireContext().bindService(it, connection, Context.BIND_AUTO_CREATE)
        }

        binding.editTextContent.requestFocus()
        startContinuousListening()

        binding.buttonSave.setOnClickListener {
            saveNote()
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

            override fun onResults(results: Bundle?) {
                val spokenText = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.lowercase(Locale("tr", "TR"))?.trim()
                    ?.replace("\\s+".toRegex(), " ") ?: ""

                if (spokenText.isNotBlank() && spokenText != lastProcessedText) {
                    lastProcessedText = spokenText
                    when {
                        spokenText.contains("kaydet") -> {
                            stopListening()
                            saveNote()
                        }
                        else -> {
                            appendText(binding.editTextContent, spokenText)
                        }
                    }
                }

                if (isListening) restartListening(intent)
            }

            override fun onError(error: Int) {
                Log.e("NotEkleFragment", "Speech error: $error")
                if (isListening) restartListening(intent)
            }

            override fun onEndOfSpeech() {}

            private fun restartListening(intent: Intent) {
                try {
                    speechRecognizer?.cancel()
                    speechRecognizer?.startListening(intent)
                } catch (e: Exception) {
                    Log.e("NotEkleFragment", "Restart failed: ${e.localizedMessage}")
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
        } catch (_: Exception) {}
    }

    private fun saveNote() {
        val content = binding.editTextContent.text.toString().trim()
        if (content.isEmpty()) {
            speak("İçerik boş olamaz")
            return
        }

        val newNote = Note(
            content = content,
            notetimestamp = System.currentTimeMillis()
        )

        val viewModel = ViewModelProvider(this)[NoteViewModel::class.java]
        viewModel.insert(newNote)

        stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null

        if (isBound) {
            speechBinder?.speak("Not kaydedildi", "TTS_NOT_EKLE") {
                safeNavigateToMainMenu()
            }
        } else {
            Toast.makeText(requireContext(), "Not kaydedildi", Toast.LENGTH_SHORT).show()
            safeNavigateToMainMenu()
        }
    }

    private fun safeNavigateToMainMenu() {
        if (isAdded && view != null) {
            Navigation.findNavController(requireView())
                .navigate(R.id.action_notEkleFragment_to_anaMenuFragment)
        }
    }

    private fun appendText(editText: EditText, text: String) {
        editText.append(if (editText.text.isNullOrBlank()) text else " $text")
        editText.setSelection(editText.text?.length ?: 0)
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            speechBinder = service as? SpeechService.LocalBinder
            isBound = true
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            speechBinder = null
            isBound = false
        }
    }

    private fun speak(message: String) {
        stopListening()
        if (isBound) {
            speechBinder?.speak(message, "TTS_NOT_EKLE") {}
        } else {
            Toast.makeText(requireContext(), "TTS servisi bağlı değil!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onStop() {
        super.onStop()
        stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        if (isBound) {
            requireContext().unbindService(connection)
            isBound = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        _binding = null
    }
}
