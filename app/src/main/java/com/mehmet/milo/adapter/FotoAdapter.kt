package com.mehmet.milo.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.mehmet.milo.databinding.RecyclerImageItemBinding
import com.squareup.picasso.Picasso

class FotoAdapter(private val fotoList: List<KovanDetayUI>) :
    RecyclerView.Adapter<FotoAdapter.FotoViewHolder>() {

    private var onFotoClickListener: ((String) -> Unit)? = null

    fun setOnFotoClickListener(listener: (String) -> Unit) {
        onFotoClickListener = listener
    }

    class FotoViewHolder(val binding: RecyclerImageItemBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FotoViewHolder {
        val binding = RecyclerImageItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return FotoViewHolder(binding)
    }

    override fun getItemCount(): Int = fotoList.size

    override fun onBindViewHolder(holder: FotoViewHolder, position: Int) {
        val foto = fotoList[position]

        // Fotoğraf yükleme
        if (foto.url.isNotEmpty()) {
            val file = java.io.File(foto.url)
            if (file.exists()) {
                Picasso.get()
                    .load(file)
                    .placeholder(android.R.color.darker_gray)
                    .fit()
                    .centerCrop()
                    .into(holder.binding.imageViewSingle)
            } else {
                holder.binding.imageViewSingle.setImageResource(android.R.color.darker_gray)
            }
        } else {
            holder.binding.imageViewSingle.setImageResource(android.R.color.darker_gray)
        }

        // Notu göster
        holder.binding.textViewNot.text = foto.not ?: ""

        // Kaynak + id göstermek
        holder.binding.textViewKaynakId.text = when (foto.kaynak) {
            "kovan" -> "Kovan ${foto.targetNo}"
            "cita" -> {
                val yuzBilgi = if (!foto.yuz.isNullOrEmpty()) " (${foto.yuz})" else ""
                "Çıta ${foto.targetNo}$yuzBilgi"
            }
            else -> foto.kaynak
        }

        // Foto tıklama
        holder.binding.imageViewSingle.setOnClickListener {
            if (foto.url.isNotEmpty() && java.io.File(foto.url).exists()) {
                onFotoClickListener?.invoke(foto.url)
            }
        }
    }
}
