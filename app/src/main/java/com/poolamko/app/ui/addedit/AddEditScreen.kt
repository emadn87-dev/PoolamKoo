package com.poolamko.app.ui.addedit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.ui.components.CardEditorDialog
import com.poolamko.app.ui.components.CardIconBubble
import com.poolamko.app.ui.components.CardPickerDialog
import com.poolamko.app.ui.components.CategoryEditorDialog
import com.poolamko.app.ui.components.CategoryIconBubble
import com.poolamko.app.ui.components.CategoryPickerDialog
import com.poolamko.app.ui.components.JalaliDatePickerDialog
import com.poolamko.app.util.MoneyFormatter
import com.poolamko.app.util.PersianDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(container: AppContainer, onDone: () -> Unit) {
    val vm: AddEditViewModel = viewModel(factory = container.viewModelFactory)
    val form by vm.form.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val cards by vm.cards.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val saving by vm.saving.collectAsStateWithLifecycle()
    val formatter = remember(settings.currencyUnit, settings.usePersianDigits) {
        MoneyFormatter(settings.currencyUnit, settings.usePersianDigits)
    }

    var showDatePicker by remember { mutableStateOf(false) }
    var showCategoryPicker by remember { mutableStateOf(false) }
    var showCategoryEditor by remember { mutableStateOf(false) }
    var showCardPicker by remember { mutableStateOf(false) }
    var showCardEditor by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.done.collect { onDone() } }

    val selectedCategory = categories.firstOrNull { it.id == form.categoryId }
    val selectedCard = cards.firstOrNull { it.id == form.cardId }
    val typeCategories = categories.filter { it.type == form.type }
    val dateText = if (settings.usePersianDigits) PersianDigits.toPersian(form.date.formatLong()) else form.date.formatLong()
    val parsedAmount = PersianDigits.parseAmount(form.amountText)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (vm.isEdit) "ویرایش تراکنش" else "ثبت تراکنش") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = form.type == TransactionType.EXPENSE,
                    onClick = { vm.setType(TransactionType.EXPENSE) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("هزینه") }
                SegmentedButton(
                    selected = form.type == TransactionType.INCOME,
                    onClick = { vm.setType(TransactionType.INCOME) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("درآمد") }
            }

            OutlinedTextField(
                value = form.amountText,
                onValueChange = vm::setAmount,
                label = { Text("مبلغ (${settings.currencyUnit})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = errors.amount != null,
                supportingText = {
                    when {
                        errors.amount != null -> Text(errors.amount!!)
                        parsedAmount != null && parsedAmount > 0 -> Text(formatter.format(parsedAmount))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = form.title,
                onValueChange = vm::setTitle,
                label = { Text(if (form.type == TransactionType.EXPENSE) "عنوان خرید" else "عنوان درآمد") },
                singleLine = true,
                isError = errors.title != null,
                supportingText = { errors.title?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
            )

            Column {
                OutlinedCard(onClick = { showCategoryPicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (selectedCategory != null) {
                            CategoryIconBubble(selectedCategory, 40.dp)
                        } else {
                            Icon(Icons.Rounded.Category, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            selectedCategory?.name ?: "انتخاب دسته‌بندی",
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selectedCategory != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                errors.category?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
                }
            }

            OutlinedCard(onClick = { showCardPicker = true }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (selectedCard != null) {
                        CardIconBubble(selectedCard, 40.dp)
                    } else {
                        Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        selectedCard?.name ?: "کارت (اختیاری)",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selectedCard != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedCard(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("تاریخ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(dateText, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedTextField(
                value = form.note,
                onValueChange = vm::setNote,
                label = { Text("یادداشت (اختیاری)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = vm::save,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth().height(54.dp),
            ) {
                if (saving) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Text(if (vm.isEdit) "ذخیره تغییرات" else "ثبت تراکنش", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initial = form.date,
            onConfirm = { vm.setDate(it); showDatePicker = false },
            onDismiss = { showDatePicker = false },
        )
    }
    if (showCategoryPicker) {
        CategoryPickerDialog(
            categories = typeCategories,
            selectedId = form.categoryId,
            onSelect = { vm.setCategory(it.id); showCategoryPicker = false },
            onCreateNew = { showCategoryPicker = false; showCategoryEditor = true },
            onDismiss = { showCategoryPicker = false },
        )
    }
    if (showCategoryEditor) {
        CategoryEditorDialog(
            title = "دسته‌بندی جدید",
            initialName = "",
            initialIconKey = "more",
            initialColorArgb = 0xFF0B6E4F,
            onSave = { name, iconKey, color -> vm.createCategory(name, iconKey, color); showCategoryEditor = false },
            onDismiss = { showCategoryEditor = false },
        )
    }
    if (showCardPicker) {
        CardPickerDialog(
            cards = cards,
            selectedCardId = form.cardId,
            onSelect = { vm.setCard(it?.id); showCardPicker = false },
            onCreateNew = { showCardPicker = false; showCardEditor = true },
            onDismiss = { showCardPicker = false },
        )
    }
    if (showCardEditor) {
        CardEditorDialog(
            title = "کارت جدید",
            initialName = "",
            initialBankName = "",
            initialColorArgb = 0xFF118AB2,
            initialBalance = 0,
            currencyUnit = settings.currencyUnit,
            onSave = { name, bankName, color, initialBalance ->
                vm.createCard(name, bankName, color, initialBalance)
                showCardEditor = false
            },
            onDismiss = { showCardEditor = false },
        )
    }
}