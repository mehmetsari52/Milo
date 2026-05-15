package com.mehmet.milo.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.mehmet.milo.R
import com.mehmet.milo.data.AppDatabase
import kotlinx.coroutines.launch
import java.io.File

class KovanSilFragment : Fragment() {

    private lateinit var kovanNoText: EditText
    private lateinit var btnSil: Button

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_kovan_sil, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        kovanNoText = view.findViewById(R.id.kovanNoText)
        btnSil = view.findViewById(R.id.btnSil)

        btnSil.setOnClickListener {
            val kovanNo = kovanNoText.text.toString().trim()

            if (kovanNo.isEmpty()) {
                Toast.makeText(requireContext(), "Lütfen kovan numarasını girin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val db = AppDatabase.getDatabase(requireContext())

            lifecycleScope.launch {
                try {
                    val kovanId = kovanNo.toIntOrNull()
                    if (kovanId == null) {
                        Toast.makeText(requireContext(), "Geçerli bir kovan numarası girin", Toast.LENGTH_SHORT).show()
                        return@launch
                    }

                    // Veritabanından kovanı bul
                    val kovan = db.kovanKayitDao().getKovanById(kovanId)
                    if (kovan == null) {
                        Toast.makeText(requireContext(), "Kovan bulunamadı", Toast.LENGTH_SHORT).show()
                        return@launch
                    }

                    // Eğer resim yolu cihaz dosyalarında ise onu da silelim
                    kovan.kovanResimUrl?.let { path ->
                        if (path.startsWith("file:")) {
                            val file = File(path.removePrefix("file:"))
                            if (file.exists()) file.delete()
                        }
                    }

                    // Veritabanından kovanı sil
                    db.kovanKayitDao().deleteKovan(kovan)

                    Toast.makeText(requireContext(), "Kovan başarıyla silindi", Toast.LENGTH_SHORT).show()

                    // Başarıyla silindikten sonra listeye dön
                    findNavController().navigate(R.id.action_kovanSilFragment_to_tumKovanlarListeFragment)

                } catch (e: Exception) {
                    e.printStackTrace()
                    Toast.makeText(requireContext(), "Kovan silinirken hata oluştu", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
