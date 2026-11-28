package com.poolamko.app.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.logic.ReportCalculator
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.domain.model.ReportData
import com.poolamko.app.ui.components.UiState
import com.poolamko.app.util.DateTimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(container: AppContainer) : ViewModel() {

    private val refresh = MutableStateFlow(0)
    private val selectedKey = MutableStateFlow(DateTimeUtils.currentMonthKey())

    val selectedMonth = selectedKey.asStateFlow()
    val currentMonthKey: Int get() = DateTimeUtils.currentMonthKey()

    val settings = container.settingsRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val state = refresh.flatMapLatest {
        combine(container.transactionRepository.observeAll(), settings, selectedKey) { txns, s, k ->
            ReportCalculator.report(s.initialBalance, txns, k, DateTimeUtils.zone())
        }.map { UiState.Content(it) as UiState<ReportData> }
            .catch { emit(UiState.Error(it.message ?: "خطا در تولید گزارش")) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState.Loading)

    fun prev() { selectedKey.value-- }
    fun next() { if (selectedKey.value < currentMonthKey) selectedKey.value++ }
    fun retry() { refresh.value++ }
}