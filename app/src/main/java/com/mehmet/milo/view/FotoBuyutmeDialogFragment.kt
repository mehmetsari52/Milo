package com.mehmet.milo.dialogs

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment

import com.mehmet.milo.databinding.FragmentFotoBuyutmeDialogBinding
import com.squareup.picasso.Picasso

class FotoBuyutmeDialogFragment : DialogFragment() {

    private var _binding: FragmentFotoBuyutmeDialogBinding? = null
    private val binding get() = _binding!!

    companion object {
        private const val ARG_FOTO_URL = "foto_url"

        fun newInstance(fotoUrl: String): FotoBuyutmeDialogFragment {
            val fragment = FotoBuyutmeDialogFragment()
            val args = Bundle()
            args.putString(ARG_FOTO_URL, fotoUrl)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = FragmentFotoBuyutmeDialogBinding.inflate(layoutInflater)

        val fotoUrl = arguments?.getString(ARG_FOTO_URL)

        if (fotoUrl != null) {
            Picasso.get().load(fotoUrl).into(binding.imageViewBuyutme)
        }

        return AlertDialog.Builder(requireContext())
            .setView(binding.root)
            .setPositiveButton("Kapat") { dialog, _ -> dialog.dismiss() }
            .create()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
