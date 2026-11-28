package com.poolamko.app.ui.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.logic.CardCalculator
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.domain.model.BankCard
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CardsViewModel(private val container: AppContainer) : ViewModel() {

    val cards = container.bankCardRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings = container.settingsRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val counts = container.transactionRepository.observeAll()
        .map { txns -> txns.groupBy { it.cardId }.mapValues { it.value.size } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap<Long?, Int>())

    val balances = combine(cards, container.transactionRepository.observeAll()) { cards, txns ->
        CardCalculator.cardBalances(cards, txns)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap<Long, Long>())

    private val _message = Channel<String>(Channel.BUFFERED)
    val message = _message.receiveAsFlow()

    fun save(name: String, bankName: String?, colorArgb: Long, initialBalance: Long, editingId: Long?) {
        viewModelScope.launch {
            if (editingId == null) {
                container.bankCardRepository.add(name, bankName, colorArgb, initialBalance)
                _message.send("کارت ساخته شد")
            } else {
                val existing = container.bankCardRepository.getById(editingId)
                if (existing != null) {
                    container.bankCardRepository.update(
                        existing.copy(name = name, bankName = bankName, colorArgb = colorArgb, initialBalance = initialBalance)
                    )
                    _message.send("کارت ویرایش شد")
                }
            }
        }
    }

    fun delete(card: BankCard) {
        viewModelScope.launch {
            // FK ON DELETE SET_NULL: the card's transactions become unassigned automatically.
            val count = counts.value[card.id] ?: 0
            container.bankCardRepository.delete(card)
            _message.send(
                if (count > 0) "کارت حذف شد و $count تراکنش آن «بدون کارت» شد"
                else "کارت حذف شد"
            )
        }
    }
}
