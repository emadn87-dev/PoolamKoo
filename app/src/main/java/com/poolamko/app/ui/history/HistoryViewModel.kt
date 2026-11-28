package com.poolamko.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.logic.BalanceCalculator
import com.poolamko.app.domain.logic.ReportCalculator
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.domain.model.BankCard
import com.poolamko.app.domain.model.HistoryMonth
import com.poolamko.app.domain.model.Transaction
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.ui.components.UiState
import com.poolamko.app.util.DateTimeUtils
import com.poolamko.app.util.EpochRange
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryFilters(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    val cardId: Long? = null,
    val range: EpochRange? = null,
) {
    val isFiltered: Boolean
        get() = query.isNotBlank() || type != null || categoryId != null || cardId != null || range != null
}

data class HistoryData(
    val months: List<HistoryMonth>,
    val balanceById: Map<Long, Long>,
    val totalCount: Int,
    val totalIncome: Long,
    val totalExpense: Long,
    val net: Long,
    val isFiltered: Boolean,
    val hasAnyData: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(private val container: AppContainer) : ViewModel() {

    private val refresh = MutableStateFlow(0)
    private val query = MutableStateFlow("")
    private val type = MutableStateFlow<TransactionType?>(null)
    private val categoryId = MutableStateFlow<Long?>(null)
    private val cardId = MutableStateFlow<Long?>(null)
    private val range = MutableStateFlow<EpochRange?>(null)

    val filters = combine(query, type, categoryId, range, cardId) { q, t, c, r, cd ->
        HistoryFilters(q, t, c, cd, r)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryFilters())

    val categories = container.categoryRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cards = container.bankCardRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings = container.settingsRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val state = refresh.flatMapLatest {
        combine(container.transactionRepository.observeAll(), filters, settings, cards) { txns, f, s, cd ->
            val filtered = txns.filter { t ->
                (f.query.isBlank() || t.title.contains(f.query, true) || t.note?.contains(f.query, true) == true) &&
                    (f.type == null || t.type == f.type) &&
                    (f.categoryId == null || t.categoryId == f.categoryId) &&
                    (f.cardId == null || t.cardId == f.cardId) &&
                    (f.range == null || t.timestamp in f.range)
            }
            // With a card filter, running balance makes sense only over that card's
            // transactions, seeded by the card's own initial balance.
            val card = f.cardId?.let { id -> cd.firstOrNull { it.id == id } }
            val ascSource = if (card != null) filtered else txns
            val seed = card?.initialBalance ?: s.initialBalance
            val asc = ascSource.sortedWith(compareBy({ it.timestamp }, { it.id }))
            val balances = BalanceCalculator.runningBalances(seed, asc)
            val balanceById = asc.zip(balances).associate { (t, b) -> t.id to b }
            val income = filtered.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
            val expense = filtered.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
            HistoryData(
                months = ReportCalculator.groupHistory(filtered, DateTimeUtils.zone()),
                balanceById = balanceById,
                totalCount = filtered.size,
                totalIncome = income,
                totalExpense = expense,
                net = income - expense,
                isFiltered = f.query.isNotBlank() || f.type != null || f.categoryId != null || f.cardId != null || f.range != null,
                hasAnyData = txns.isNotEmpty(),
            )
        }.map { UiState.Content(it) as UiState<HistoryData> }
            .catch { emit(UiState.Error(it.message ?: "خطا در بارگذاری تاریخچه")) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    private val _event = Channel<String>(Channel.BUFFERED)
    val event = _event.receiveAsFlow()
    private var lastDeleted: Transaction? = null

    fun setQuery(value: String) { query.value = value }
    fun setType(value: TransactionType?) { type.value = value }
    fun setCategory(value: Long?) { categoryId.value = value }
    fun setCard(value: Long?) { cardId.value = value }
    fun setRange(value: EpochRange?) { range.value = value }
    fun clearFilters() { query.value = ""; type.value = null; categoryId.value = null; cardId.value = null; range.value = null }
    fun retry() { refresh.value++ }

    fun delete(transaction: Transaction) {
        viewModelScope.launch {
            container.transactionRepository.delete(transaction.id)
            lastDeleted = transaction
            _event.send("deleted")
        }
    }

    fun undo() {
        viewModelScope.launch {
            lastDeleted?.let {
                container.transactionRepository.reinsert(it)
                lastDeleted = null
            }
        }
    }
}