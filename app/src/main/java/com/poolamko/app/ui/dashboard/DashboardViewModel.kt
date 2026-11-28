package com.poolamko.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.logic.CardCalculator
import com.poolamko.app.domain.logic.ReportCalculator
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.domain.model.CardBalance
import com.poolamko.app.domain.model.DashboardData
import com.poolamko.app.ui.components.UiState
import com.poolamko.app.util.DateTimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(container: AppContainer) : ViewModel() {

    private val refresh = MutableStateFlow(0)

    val settings = container.settingsRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val state = refresh.flatMapLatest {
        combine(
            container.transactionRepository.observeAll(),
            settings,
            container.bankCardRepository.observeAll(),
        ) { txns, s, cards ->
            val balances = CardCalculator.cardBalances(cards, txns)
            ReportCalculator.dashboard(
                initialBalance = s.initialBalance,
                transactions = txns,
                currentMonthKey = DateTimeUtils.currentMonthKey(),
                zone = DateTimeUtils.zone(),
            ).copy(
                cardBalances = cards.map { CardBalance(it, balances[it.id] ?: it.initialBalance) },
            )
        }.map { UiState.Content(it) as UiState<DashboardData> }
            .catch { emit(UiState.Error(it.message ?: "خطا در بارگذاری اطلاعات")) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun retry() { refresh.value++ }
}