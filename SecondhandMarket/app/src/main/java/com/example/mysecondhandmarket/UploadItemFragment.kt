package com.example.mysecondhandmarket

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import java.io.File

class UploadItemFragment : Fragment() {

    private var ivPreview: ImageView? = null
    private var editIndex: Int = -1
    private var editingItem: UploadedItem? = null
    private var currentImageUriString: String = ""
    private var selectedImageUri: Uri? = null
    private var pendingPhotoUri: Uri? = null


    private val pickMediaLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri != null) {
                selectedImageUri = uri
                currentImageUriString = uri.toString()
                ivPreview?.setImageURI(uri)
            } else {
                Toast.makeText(requireContext(), "未選取圖片", Toast.LENGTH_SHORT).show()
            }
        }

    private val takePictureLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
            val photoUri = pendingPhotoUri
            if (success && photoUri != null) {
                selectedImageUri = photoUri
                currentImageUriString = photoUri.toString()
                ivPreview?.setImageURI(photoUri)
            } else {
                pendingPhotoUri = null
                Toast.makeText(requireContext(), "已取消拍照或未取得照片", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_upload_item, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val ivPreview = view.findViewById<ImageView>(R.id.ivPreview)


        val btnPickGallery = view.findViewById<Button>(R.id.btnPickGallery)
        val btnTakePhoto = view.findViewById<Button>(R.id.btnTakePhoto)
        val actvCategory = view.findViewById<MaterialAutoCompleteTextView>(R.id.actvCategory)
        val etItemName = view.findViewById<TextInputEditText>(R.id.etItemName)
        val etDescription = view.findViewById<TextInputEditText>(R.id.etDescription)
        val etPrice = view.findViewById<TextInputEditText>(R.id.etPrice)
        val etLocation = view.findViewById<TextInputEditText>(R.id.etLocation)
        val btnSubmit = view.findViewById<Button>(R.id.btnSubmit)
        val btnUpdate = view.findViewById<Button>(R.id.btnUpdate)

        val categories = listOf("教科書", "3C", "生活雜貨")
        actvCategory?.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categories)
        )

        btnPickGallery?.setOnClickListener {
            pickMediaLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        btnTakePhoto?.setOnClickListener {
            val photoUri = createTempPhotoUri()
            pendingPhotoUri = photoUri
            takePictureLauncher.launch(photoUri)
        }

        // 檢查是否從「編輯」按鈕帶入 edit_index
        editIndex = arguments?.getInt("edit_index", -1) ?: -1
        val targetItem = UploadedItemStore.items.getOrNull(editIndex)

        if (editIndex >= 0 && targetItem != null) {
            editingItem = targetItem
            currentImageUriString = targetItem.imageUriString
            if (currentImageUriString.isNotBlank()) {
                selectedImageUri = Uri.parse(currentImageUriString)
                runCatching {
                    ivPreview?.setImageURI(Uri.parse(currentImageUriString))
                }
            }

            etItemName?.setText(targetItem.name)
            etDescription?.setText(targetItem.description)
            etPrice?.setText(targetItem.price.toString())
            actvCategory?.setText(targetItem.category, false)
            etLocation?.setText(targetItem.location)

            btnSubmit?.visibility = View.GONE
            btnUpdate?.visibility = View.VISIBLE
        } else {
            editingItem = null
            currentImageUriString = ""
            btnSubmit?.visibility = View.VISIBLE
            btnUpdate?.visibility = View.GONE
        }

        btnSubmit?.setOnClickListener {
            val itemName = etItemName?.text?.toString()?.trim().orEmpty()
            val description = etDescription?.text?.toString()?.trim().orEmpty()
            val priceText = etPrice?.text?.toString()?.trim().orEmpty()
            val category = actvCategory?.text?.toString()?.trim().orEmpty()
            val location = etLocation?.text?.toString()?.trim().orEmpty()
            val price = priceText.toDoubleOrNull()

            etItemName?.error = null
            etPrice?.error = null
            actvCategory?.error = null

            if (itemName.isEmpty()) {
                etItemName?.error = "請輸入商品名稱"
                etItemName?.requestFocus()
                return@setOnClickListener
            }

            if (price == null || price <= 0.0) {
                etPrice?.error = "請輸入大於 0 的有效價格"
                etPrice?.requestFocus()
                return@setOnClickListener
            }

            if (category.isEmpty()) {
                actvCategory?.error = "請選擇商品分類"
                actvCategory?.requestFocus()
                return@setOnClickListener
            }

            val finalUriString = selectedImageUri?.toString() ?: currentImageUriString
            if (finalUriString.isBlank()) {
                Toast.makeText(requireContext(), "請先從相簿選圖或拍照", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSubmit.isEnabled = false
            playSubmitFeedbackAnimation(btnSubmit, ivPreview)

            val newItem = UploadedItem(
                id = System.currentTimeMillis(),
                name = itemName,
                description = description,
                price = price,
                category = category,
                location = location,
                imageUriString = finalUriString
            )
            UploadedItemStore.addItem(newItem)

            Toast.makeText(
                requireContext(),
                "已上架「${newItem.name}」（共 ${UploadedItemStore.items.size} 件）",
                Toast.LENGTH_SHORT
            ).show()

            btnSubmit.postDelayed({
                if (!isAdded) return@postDelayed
                btnSubmit.isEnabled = true
                resetForm(etItemName, etDescription, etPrice, actvCategory, etLocation)

                runCatching {
                    findNavController().navigate(R.id.FirstFragment)
                }
            }, 350)
        }

        btnUpdate?.setOnClickListener {
            val oldItem = editingItem ?: UploadedItemStore.items.getOrNull(editIndex) ?: return@setOnClickListener

            val itemName = etItemName?.text?.toString()?.trim().orEmpty()
            val description = etDescription?.text?.toString()?.trim().orEmpty()
            val priceText = etPrice?.text?.toString()?.trim().orEmpty()
            val category = actvCategory?.text?.toString()?.trim().orEmpty()
            val location = etLocation?.text?.toString()?.trim().orEmpty()
            val price = priceText.toDoubleOrNull()

            etItemName?.error = null
            etPrice?.error = null
            actvCategory?.error = null

            if (itemName.isEmpty()) {
                etItemName?.error = "請輸入商品名稱"
                etItemName?.requestFocus()
                return@setOnClickListener
            }

            if (price == null || price <= 0.0) {
                etPrice?.error = "請輸入大於 0 的有效價格"
                etPrice?.requestFocus()
                return@setOnClickListener
            }

            if (category.isEmpty()) {
                actvCategory?.error = "請選擇商品分類"
                actvCategory?.requestFocus()
                return@setOnClickListener
            }

            val finalUriString = selectedImageUri?.toString().orEmpty().ifBlank {
                currentImageUriString.ifBlank { oldItem.imageUriString }
            }

            if (finalUriString.isBlank()) {
                Toast.makeText(requireContext(), "請先從相簿選圖或拍照", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnUpdate.isEnabled = false
            playSubmitFeedbackAnimation(btnUpdate, ivPreview)

            val updatedItem = oldItem.copy(
                name = itemName,
                description = description,
                price = price,
                category = category,
                location = location,
                imageUriString = finalUriString
            )

            UploadedItemStore.updateItem(editIndex, updatedItem)

            Toast.makeText(
                requireContext(),
                "已更新「${updatedItem.name}」",
                Toast.LENGTH_SHORT
            ).show()

            btnUpdate.postDelayed({
                if (!isAdded) return@postDelayed
                btnUpdate.isEnabled = true
                resetForm(etItemName, etDescription, etPrice, actvCategory, etLocation)

                runCatching {
                    findNavController().navigate(R.id.FirstFragment)
                }
            }, 350)
        }
    }

    private fun playSubmitFeedbackAnimation(submitButton: Button, previewView: ImageView?) {
        submitButton.animate()
            .scaleX(0.94f)
            .scaleY(0.94f)
            .alpha(0.85f)
            .setDuration(110)
            .withEndAction {
                submitButton.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(140)
                    .start()
            }
            .start()

        previewView?.animate()
            ?.scaleX(1.03f)
            ?.scaleY(1.03f)
            ?.setDuration(130)
            ?.withEndAction {
                previewView.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(130)
                    .start()
            }
            ?.start()
    }

    private fun createTempPhotoUri(): Uri {
        val imageDir = File(requireContext().cacheDir, "images").apply {
            if (!exists()) mkdirs()
        }
        val tempFile = File.createTempFile("item_", ".jpg", imageDir)
        val authority = "${requireContext().packageName}.fileprovider"
        return FileProvider.getUriForFile(requireContext(), authority, tempFile)
    }

    private fun readImageBytes(uri: Uri): ByteArray? {
        return requireContext().contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes()
        }
    }

    private fun resetForm(
        etItemName: TextInputEditText?,
        etDescription: TextInputEditText?,
        etPrice: TextInputEditText?,
        actvCategory: MaterialAutoCompleteTextView?,
        etLocation: TextInputEditText?
    ) {
        etItemName?.text?.clear()
        etDescription?.text?.clear()
        etPrice?.text?.clear()
        actvCategory?.text?.clear()
        etLocation?.text?.clear()
        editIndex = -1
        editingItem = null
        currentImageUriString = ""
        selectedImageUri = null
        pendingPhotoUri = null
        ivPreview?.setImageDrawable(null)
    }
}
