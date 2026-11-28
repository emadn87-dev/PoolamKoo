package com.poolamko.app.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.model.Category
import com.poolamko.app.domain.model.TransactionType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CategoriesViewModel(private val container: AppContainer) : ViewModel() {

    val categories = container.categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val counts = container.transactionRepository.observeAll()
        .map { txns -> txns.groupBy { it.categoryId }.mapValues { it.value.size } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap<Long, Int>())

    private val _message = Channel<String>(Channel.BUFFERED)
    val message = _message.receiveAsFlow()

    fun save(name: String, type: TransactionType, iconKey: String, colorArgb: Long, editingId: Long?) {
        viewModelScope.launch {
            if (editingId == null) {
                container.categoryRepository.add(name, type, iconKey, colorArgb)
                _message.send("دسته‌بندی ساخته شد")
            } else {
                val existing = container.categoryRepository.getById(editingId)
                if (existing != null) {
                    container.categoryRepository.update(existing.copy(name = name, iconKey = iconKey, colorArgb = colorArgb))
                    _message.send("دسته‌بندی ویرایش شد")
                }
            }
        }
    }

    fun delete(category: Category) {
        viewModelScope.launch {
            if (category.isFallback) {
                _message.send("این دسته‌بندی پیش‌فرض قابل حذف نیست")
                return@launch
            }
            val count = container.transactionRepository.countByCategory(category.id)
            val fallback = container.categoryRepository.getFallback(category.type)
            if (count > 0 && fallback != null && fallback.id != category.id) {
                container.transactionRepository.reassignCategory(category.id, fallback.id)
            }
            container.categoryRepository.delete(category)
            _message.send(
                if (count > 0) "دسته حذف شد و $count تراکنش به «${fallback?.name ?: "سایر"}» منتقل شد"
                else "دسته‌بندی حذف شد"
            )
        }
    }
}