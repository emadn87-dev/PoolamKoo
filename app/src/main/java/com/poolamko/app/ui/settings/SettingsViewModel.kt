package com.poolamko.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.domain.model.ThemeMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    val settings = container.settingsRepository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    private val _message = Channel<String>(Channel.BUFFERED)
    val message = _message.receiveAsFlow()

    fun setTheme(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun setCurrency(unit: String) = update { it.copy(currencyUnit = unit) }
    fun setPersianDigits(enabled: Boolean) = update { it.copy(usePersianDigits = enabled) }
    fun setInitialBalance(value: Long) = update { it.copy(initialBalance = value) }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settingsRepository.update(transform(settings.value)) }
    }

    fun suggestedJsonName(): String = container.backupManager.suggestedJsonName()
    fun suggestedCsvName(): String = container.backupManager.suggestedCsvName()

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            container.backupManager.exportJson(uri)
                .onSuccess { _message.send("پشتیبان JSON ذخیره شد") }
                .onFailure { _message.send("خطا در خروجی: ${it.message}") }
        }
    }

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            container.backupManager.exportCsv(uri)
                .onSuccess { _message.send("خروجی CSV ذخیره شد") }
                .onFailure { _message.send("خطا در خروجی: ${it.message}") }
        }
    }

    fun restore(uri: Uri) {
        viewModelScope.launch {
            container.backupManager.restore(uri)
                .onSuccess { count -> _message.send("بازیابی انجام شد: $count تراکنش") }
                .onFailure { _message.send("خطا در بازیابی: ${it.message}") }
        }
    }
}