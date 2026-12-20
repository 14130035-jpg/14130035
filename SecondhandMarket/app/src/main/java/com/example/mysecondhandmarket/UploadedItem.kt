package com.example.mysecondhandmarket

data class UploadedItem(
    val id: Long,
    val name: String,
    val description: String,
    val price: Double,
    val category: String,
    val location: String,
    val imageUriString: String
)

object UploadedItemStore {
    private val _items = mutableListOf<UploadedItem>()
    val items: List<UploadedItem> get() = _items.toList()

    fun addItem(item: UploadedItem) {
        _items.add(0, item)
    }

    fun updateItem(index: Int, updatedItem: UploadedItem): Boolean {
        if (index in _items.indices) {
            _items[index] = updatedItem
            return true
        }
        return false
    }

    fun updateItemById(updatedItem: UploadedItem): Boolean {
        val index = _items.indexOfFirst { it.id == updatedItem.id }
        if (index != -1) {
            _items[index] = updatedItem
            return true
        }
        return false
    }
}
