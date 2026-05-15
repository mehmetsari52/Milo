package com.mehmet.milo.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.Navigation
import androidx.recyclerview.widget.LinearLayoutManager
import com.mehmet.milo.adapter.NoteAdapter
import com.mehmet.milo.databinding.FragmentNotlarBinding
import com.mehmet.milo.viewmodel.NoteViewModel

class NotlarFragment : Fragment() {

    private var _binding: FragmentNotlarBinding? = null
    private val binding get() = _binding!!

    private val viewModel: NoteViewModel by viewModels()
    private lateinit var noteAdapter: NoteAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotlarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        noteAdapter = NoteAdapter(emptyList()) { note ->
            viewModel.delete(note)
        }

        binding.recyclerViewNotes.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = noteAdapter
        }

        viewModel.allNotes.observe(viewLifecycleOwner) { notes ->
            noteAdapter.setNotes(notes)
        }

        binding.fabAddNote.setOnClickListener {
            val action = NotlarFragmentDirections.actionNotlarFragmentToNotEkleFragment()
            Navigation.findNavController(it).navigate(action)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
