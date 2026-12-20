package com.example.mysecondhandmarket

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.example.mysecondhandmarket.databinding.FragmentFirstBinding
import android.widget.TextView
import android.net.Uri
import android.widget.ImageView
/**
 * A simple [Fragment] subclass as the default destination in the navigation.
 */
class FirstFragment : Fragment() {

    private var _binding: FragmentFirstBinding? = null

    // This property is only valid between onCreateView and
    // onDestroyView.
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentFirstBinding.inflate(inflater, container, false)
        return binding.root

    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonFirst.setOnClickListener {
            findNavController().navigate(R.id.action_FirstFragment_to_SecondFragment)
        }
        val tvUploadedItems = view.findViewById<TextView>(R.id.tvUploadedItems)
        val items = UploadedItemStore.items

        if (items.isEmpty()) {
            tvUploadedItems?.text = "目前尚無已上架商品"
            view.findViewById<ImageView>(R.id.ivUploadedItem)?.setImageDrawable(null)
        } else {

            val displayText = items.joinToString(separator = "\n\n") { item ->
                val locationPart = if (item.location.isNotBlank()) "｜地點：${item.location}" else ""
                val descPart = if (item.description.isNotBlank()) "\n說明：${item.description}" else ""
                "• ${item.name}（$${item.price}）｜${item.category}$locationPart$descPart"
            }
            tvUploadedItems?.text = "已上架商品（共 ${items.size} 件）：\n\n$displayText"

            val ivUploadedItem = view.findViewById<ImageView>(R.id.ivUploadedItem)
            val latestImageUri = items.firstOrNull()?.imageUriString

            if (!latestImageUri.isNullOrBlank()) {
                runCatching {
                    ivUploadedItem?.setImageURI(Uri.parse(latestImageUri))
                }.onFailure {
                    ivUploadedItem?.setImageDrawable(null)
                }
            } else {
                ivUploadedItem?.setImageDrawable(null)
                tvUploadedItems?.text = "已上架商品（共 ${items.size} 件）：\n$displayText"
            }
        }
    }

override fun onDestroyView() {
    super.onDestroyView()
    _binding = null
    }
}