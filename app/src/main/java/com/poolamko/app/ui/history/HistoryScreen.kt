package com.poolamko.app.ui.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.model.BankCard
import com.poolamko.app.domain.model.Category
import com.poolamko.app.domain.model.HistoryDay
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.ui.components.CardIconBubble
import com.poolamko.app.ui.components.CategoryIconBubble
import com.poolamko.app.ui.components.EmptyState
import com.poolamko.app.ui.components.ErrorState
import com.poolamko.app.ui.components.JalaliDatePickerDialog
import com.poolamko.app.ui.components.LoadingState
import com.poolamko.app.ui.components.TransactionRow
import com.poolamko.app.ui.components.UiState
import com.poolamko.app.ui.theme.LocalPoolamColors
import com.poolamko.app.util.DateTimeUtils
import com.poolamko.app.util.EpochRange
import com.poolamko.app.util.JalaliDate
import com.poolamko.app.util.MoneyFormatter
import com.poolamko.app.util.PersianDigits
import java.time.ZoneId

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HistoryScreen(container: AppContainer, onEdit: (Long) -> Unit, onAdd: () -> Unit) {
    val vm: HistoryViewModel = viewModel(factory = container.viewModelFactory)
    val state by vm.state.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val cards by vm.cards.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val formatter = remember(settings.currencyUnit, settings.usePersianDigits) {
        MoneyFormatter(settings.currencyUnit, settings.usePersianDigits)
    }
    val zone = remember { DateTimeUtils.zone() }
    val snackbarHostState = remember { SnackbarHostState() }
    var showCategoryFilter by remember { mutableStateOf(false) }
    var showCardFilter by remember { mutableStateOf(false) }
    var showRangePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.event.collect { ev ->
            if (ev == "deleted") {
                val result = snackbarHostState.showSnackbar("تراکنش حذف شد", actionLabel = "بازگردانی", duration = SnackbarDuration.Long)
                if (result == SnackbarResult.ActionPerformed) vm.undo()
            }
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(16.dp)) {
            Text("تاریخچه", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = filters.query,
                onValueChange = vm::setQuery,
                placeholder = { Text("جستجو در عنوان یا یادداشت…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (filters.query.isNotEmpty()) {
                        IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Rounded.Close, contentDescription = "پاک کردن") }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filters.type == null, onClick = { vm.setType(null) }, label = { Text("همه") })
                FilterChip(selected = filters.type == TransactionType.INCOME, onClick = { vm.setType(TransactionType.INCOME) }, label = { Text("درآمد") })
                FilterChip(selected = filters.type == TransactionType.EXPENSE, onClick = { vm.setType(TransactionType.EXPENSE) }, label = { Text("هزینه") })
                FilterChip(
                    selected = filters.categoryId != null,
                    onClick = { showCategoryFilter = true },
                    label = { Text(categories.firstOrNull { it.id == filters.categoryId }?.name ?: "دسته") },
                    leadingIcon = { Icon(Icons.Rounded.Category, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                FilterChip(
                    selected = filters.cardId != null,
                    onClick = { showCardFilter = true },
                    label = { Text(cards.firstOrNull { it.id == filters.cardId }?.name ?: "کارت") },
                    leadingIcon = { Icon(Icons.Rounded.CreditCard, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                FilterChip(
                    selected = filters.range != null,
                    onClick = { showRangePicker = true },
                    label = { Text(rangeLabel(filters.range, zone, settings.usePersianDigits)) },
                    leadingIcon = { Icon(Icons.Rounded.DateRange, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                if (filters.isFiltered) {
                    AssistChip(onClick = vm::clearFilters, label = { Text("پاک کردن فیلترها") }, leadingIcon = { Icon(Icons.Rounded.FilterAltOff, contentDescription = null, modifier = Modifier.size(18.dp)) })
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.weight(1f)) {
                when (val s = state) {
                    is UiState.Loading -> LoadingState()
                    is UiState.Error -> ErrorState(s.message, onRetry = vm::retry)
                    is UiState.Empty -> EmptyState("هنوز تراکنشی ثبت نشده", "اولین تراکنش خود را ثبت کنید", actionLabel = "ثبت تراکنش", onAction = onAdd)
                    is UiState.Content -> {
                        val d = s.data
                        when {
                            !d.hasAnyData -> EmptyState("هنوز تراکنشی ثبت نشده", "با دکمه + در داشبورد شروع کنید", actionLabel = "ثبت تراکنش", onAction = onAdd)
                            d.months.isEmpty() -> EmptyState("نتیجه‌ای یافت نشد", "فیلترها یا جستجو را تغییر دهید", actionLabel = "پاک کردن فیلترها", onAction = vm::clearFilters)
                            else -> Column {
                                SummaryCard(d.totalCount, d.totalIncome, d.totalExpense, d.net, formatter)
                                Spacer(Modifier.height(8.dp))
                                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    d.months.forEach { month ->
                                        stickyHeader(key = "m${month.monthKey}") {
                                            Text(
                                                month.label,
                                                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(vertical = 8.dp),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        month.days.forEach { day ->
                                            item(key = "d${day.date.formatShort()}") { DayHeader(day, formatter, settings.usePersianDigits) }
                                            items(day.transactions, key = { it.id }) { t ->
                                                TransactionRow(
                                                    transaction = t,
                                                    formatter = formatter,
                                                    zone = zone,
                                                    onClick = { onEdit(t.id) },
                                                    onDelete = { vm.delete(t) },
                                                    balanceAfter = d.balanceById[t.id],
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoryFilter) {
        CategoryFilterDialog(categories, filters.categoryId, onSelect = { vm.setCategory(it); showCategoryFilter = false }, onDismiss = { showCategoryFilter = false })
    }
    if (showCardFilter) {
        CardFilterDialog(cards, filters.cardId, onSelect = { vm.setCard(it); showCardFilter = false }, onDismiss = { showCardFilter = false })
    }
    if (showRangePicker) {
        RangePickerDialog(
            initial = filters.range,
            zone = zone,
            persianDigits = settings.usePersianDigits,
            onApply = { vm.setRange(it); showRangePicker = false },
            onClear = { vm.setRange(null); showRangePicker = false },
            onDismiss = { showRangePicker = false },
        )
    }
}

private fun rangeLabel(range: EpochRange?, zone: ZoneId, persianDigits: Boolean): String {
    if (range == null) return "بازه زمانی"
    val start = JalaliDate.fromEpoch(range.start, zone).formatShort()
    val end = JalaliDate.fromEpoch(range.endExclusive - 1, zone).formatShort()
    val text = "$start تا $end"
    return if (persianDigits) PersianDigits.toPersian(text) else text
}

@Composable
private fun SummaryCard(count: Int, income: Long, expense: Long, net: Long, formatter: MoneyFormatter) {
    val colors = LocalPoolamColors.current
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SummaryItem("تعداد", if (formatter.persianDigits) PersianDigits.toPersian(count.toString()) else count.toString(), MaterialTheme.colorScheme.onSurface)
            SummaryItem("درآمد", formatter.formatNumber(income), colors.income)
            SummaryItem("هزینه", formatter.formatNumber(expense), colors.expense)
            SummaryItem("خالص", formatter.formatNumber(net), MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SummaryItem(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayHeader(day: HistoryDay, formatter: MoneyFormatter, persianDigits: Boolean) {
    val colors = LocalPoolamColors.current
    val dateStr = if (persianDigits) PersianDigits.toPersian(day.date.formatLong()) else day.date.formatLong()
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(dateStr, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (day.income > 0) Text("+${formatter.formatNumber(day.income)}", style = MaterialTheme.typography.labelSmall, color = colors.income)
        Spacer(Modifier.width(8.dp))
        if (day.expense > 0) Text("−${formatter.formatNumber(day.expense)}", style = MaterialTheme.typography.labelSmall, color = colors.expense)
    }
}

@Composable
private fun CategoryFilterDialog(categories: List<Category>, selectedId: Long?, onSelect: (Long?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فیلتر دسته‌بندی") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().clickable { onSelect(null) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("همه دسته‌ها", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (selectedId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    if (selectedId == null) Icon(Icons.Rounded.Check, contentDescription = "انتخاب شده", tint = MaterialTheme.colorScheme.primary)
                }
                categories.forEach { c ->
                    Row(Modifier.fillMaxWidth().clickable { onSelect(c.id) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CategoryIconBubble(c, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(c.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (c.id == selectedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
    )
}

@Composable
private fun CardFilterDialog(cards: List<BankCard>, selectedId: Long?, onSelect: (Long?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("فیلتر کارت") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().clickable { onSelect(null) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("همه کارت‌ها", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (selectedId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    if (selectedId == null) Icon(Icons.Rounded.Check, contentDescription = "انتخاب شده", tint = MaterialTheme.colorScheme.primary)
                }
                cards.forEach { card ->
                    Row(Modifier.fillMaxWidth().clickable { onSelect(card.id) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CardIconBubble(card, 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(card.name, style = MaterialTheme.typography.bodyLarge, color = if (card.id == selectedId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                            card.bankName?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (card.id == selectedId) Icon(Icons.Rounded.Check, contentDescription = "انتخاب شده", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
    )
}

@Composable
private fun RangePickerDialog(initial: EpochRange?, zone: ZoneId, persianDigits: Boolean, onApply: (EpochRange) -> Unit, onClear: () -> Unit, onDismiss: () -> Unit) {
    val today = remember { JalaliDate.today(zone) }
    var start by remember { mutableStateOf(initial?.let { JalaliDate.fromEpoch(it.start, zone) } ?: today) }
    var end by remember { mutableStateOf(initial?.let { JalaliDate.fromEpoch(it.endExclusive - 1, zone) } ?: today) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    fun fmt(d: JalaliDate) = if (persianDigits) PersianDigits.toPersian(d.formatShort()) else d.formatShort()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("بازه زمانی") },
        text = {
            Column {
                Row(Modifier.fillMaxWidth().clickable { pickingStart = true }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("از تاریخ", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmt(start), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                }
                Row(Modifier.fillMaxWidth().clickable { pickingEnd = true }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("تا تاریخ", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(fmt(end), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val s = start.toEpochStartOfDay(zone)
                val e = end.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                onApply(EpochRange(minOf(s, e - 1), maxOf(s, e)))
            }) { Text("اعمال") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onClear) { Text("حذف بازه") }
                TextButton(onClick = onDismiss) { Text("انصراف") }
            }
        },
    )
    if (pickingStart) JalaliDatePickerDialog(start, onConfirm = { start = it; pickingStart = false }, onDismiss = { pickingStart = false })
    if (pickingEnd) JalaliDatePickerDialog(end, onConfirm = { end = it; pickingEnd = false }, onDismiss = { pickingEnd = false })
}