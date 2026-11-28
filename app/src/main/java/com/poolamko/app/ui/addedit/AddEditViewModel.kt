package com.poolamko.app.ui.addedit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.util.DateTimeUtils
import com.poolamko.app.util.JalaliDate
import com.poolamko.app.util.PersianDigits
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransactionForm(
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val title: String = "",
    val categoryId: Long? = null,
    val cardId: Long? = null,
    val date: JalaliDate = JalaliDate.today(DateTimeUtils.zone()),
    val note: String = "",
)

data class FormErrors(
    val amount: String? = null,
    val title: String? = null,
    val category: String? = null,
)

class AddEditViewModel(
    private val container: AppContainer,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val transactionId: Long = savedStateHandle.get<Long>("transactionId") ?: -1L
    val isEdit: Boolean = transactionId > 0

    private val _form = MutableStateFlow(TransactionForm())
    val form = _form.asStateFlow()

    private val _errors = MutableStateFlow(FormErrors())
    val errors = _errors.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()

    val categories = container.categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cards = container.bankCardRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings = container.settingsRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _done = Channel<Unit>(Channel.BUFFERED)
    val done = _done.receiveAsFlow()

    init {
        viewModelScope.launch {
            if (isEdit) {
                val t = container.transactionRepository.getById(transactionId)
                if (t != null) {
                    _form.value = TransactionForm(
                        type = t.type,
                        amountText = t.amount.toString(),
                        title = t.title,
                        categoryId = t.categoryId,
                        cardId = t.cardId,
                        date = JalaliDate.fromEpoch(t.timestamp, DateTimeUtils.zone()),
                        note = t.note ?: "",
                    )
                }
            }
            val cats = container.categoryRepository.observeAll().first()
            if (_form.value.categoryId == null) {
                _form.update { f -> f.copy(categoryId = cats.firstOrNull { it.type == f.type }?.id) }
            }
        }
    }

    fun setType(type: TransactionType) {
        _form.update { f ->
            f.copy(type = type, categoryId = categories.value.firstOrNull { it.type == type }?.id)
        }
    }

    fun setAmount(text: String) {
        _form.update { it.copy(amountText = text) }
        _errors.update { it.copy(amount = null) }
    }

    fun setTitle(text: String) {
        _form.update { it.copy(title = text) }
        _errors.update { it.copy(title = null) }
    }

    fun setCategory(id: Long) {
        _form.update { it.copy(categoryId = id) }
        _errors.update { it.copy(category = null) }
    }

    fun setCard(id: Long?) {
        _form.update { it.copy(cardId = id) }
    }

    fun setDate(date: JalaliDate) { _form.update { it.copy(date = date) } }

    fun setNote(text: String) { _form.update { it.copy(note = text) } }

    fun createCategory(name: String, iconKey: String, colorArgb: Long) {
        viewModelScope.launch {
            val id = container.categoryRepository.add(name, _form.value.type, iconKey, colorArgb)
            _form.update { it.copy(categoryId = id) }
        }
    }

    fun createCard(name: String, bankName: String?, colorArgb: Long, initialBalance: Long) {
        viewModelScope.launch {
            val id = container.bankCardRepository.add(name, bankName, colorArgb, initialBalance)
            _form.update { it.copy(cardId = id) }
        }
    }

    fun save() {
        val f = _form.value
        val amount = PersianDigits.parseAmount(f.amountText)
        val errs = FormErrors(
            amount = if (amount == null || amount <= 0L) "مبلغ معتبر وارد کنید" else null,
            title = if (f.title.isBlank()) "عنوان را وارد کنید" else null,
            category = if (f.categoryId == null) "دسته‌بندی را انتخاب کنید" else null,
        )
        _errors.value = errs
        if (errs.amount != null || errs.title != null || errs.category != null) return

        viewModelScope.launch {
            _saving.value = true
            try {
                val ts = f.date.toEpochStartOfDay(DateTimeUtils.zone())
                val note = f.note.trim().ifBlank { null }
                if (isEdit) {
                    val existing = container.transactionRepository.getById(transactionId)
                    if (existing != null) {
                        container.transactionRepository.update(
                            existing.copy(
                                type = f.type, amount = amount!!, title = f.title.trim(),
                                categoryId = f.categoryId!!, cardId = f.cardId,
                                timestamp = ts, note = note,
                            )
                        )
                    }
                } else {
                    container.transactionRepository.add(
                        type = f.type, amount = amount!!, title = f.title.trim(),
                        categoryId = f.categoryId!!, timestamp = ts, note = note,
                        cardId = f.cardId,
                    )
                }
                _done.send(Unit)
            } finally {
                _saving.value = false
            }
        }
    }
}