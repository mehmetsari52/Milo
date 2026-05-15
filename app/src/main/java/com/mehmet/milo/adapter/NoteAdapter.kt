package com.mehmet.milo.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.navigation.Navigation
import androidx.recyclerview.widget.RecyclerView
import com.mehmet.milo.R
import com.mehmet.milo.databinding.ItemNoteBinding
import com.mehmet.milo.model.Note
import com.mehmet.milo.view.NotlarFragmentDirections
import java.text.SimpleDateFormat
import java.util.Locale

class NoteAdapter(
    private var notes: List<Note>,
    private val onDelete: (Note) -> Unit
) : RecyclerView.Adapter<NoteAdapter.NoteViewHolder>() {

    inner class NoteViewHolder(val binding: ItemNoteBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NoteViewHolder {
        val binding = ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NoteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NoteViewHolder, position: Int) {
        val note = notes[position]

        holder.binding.textViewContent.text = note.content

        val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        val dateString = sdf.format(note.notetimestamp)
        holder.binding.textViewDate.text = dateString

        val colors = listOf(
            "#FFFFE0", "#E0FFFF", "#F0FFF0", "#FFF0F5",
            "#FFF5EE", "#F5F5DC", "#FAFAD2"
        )
        val randomColor = colors.random()
        holder.binding.root.setCardBackgroundColor(android.graphics.Color.parseColor(randomColor))

        holder.itemView.setOnLongClickListener { view ->
            val popup = androidx.appcompat.widget.PopupMenu(view.context, view)
            popup.menuInflater.inflate(R.menu.menu_note_item, popup.menu)
            popup.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.menu_duzenle -> {
                        val action = NotlarFragmentDirections
                            .actionNotlarFragmentToNotDuzenleFragment(note.id)
                        Navigation.findNavController(view).navigate(action)
                        true
                    }
                    R.id.menu_sil -> {
                        onDelete(note)
                        Toast.makeText(view.context, "Not silindi", Toast.LENGTH_SHORT).show()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
            true
        }
    }

    override fun getItemCount(): Int = notes.size

    fun setNotes(newNotes: List<Note>) {
        notes = newNotes
        notifyDataSetChanged()
    }
}
