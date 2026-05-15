package com.mehmet.milo.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.mehmet.milo.databinding.FragmentNotDuzenleBinding
import com.mehmet.milo.model.Note
import com.mehmet.milo.viewmodel.NoteViewModel

class NotDuzenleFragment : Fragment() {

    private var _binding: FragmentNotDuzenleBinding? = null
    private val binding get() = _binding!!

    private val args: NotDuzenleFragmentArgs by navArgs()
    private val viewModel: NoteViewModel by viewModels()

    private var currentNote: Note? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotDuzenleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val noteId = args.noteId
        viewModel.getNoteById(noteId).observe(viewLifecycleOwner) { note ->
            note?.let {
                currentNote = it
                binding.editTextContent.setText(it.content)
            }
        }

        binding.buttonSave.setOnClickListener {
            val content = binding.editTextContent.text.toString().trim()
            if (content.isEmpty()) {
                Toast.makeText(requireContext(), "İçerik boş olamaz", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            currentNote?.let {
                val updatedNote = it.copy(content = content, notetimestamp = System.currentTimeMillis())
                viewModel.update(updatedNote)
                Toast.makeText(requireContext(), "Not güncellendi", Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
