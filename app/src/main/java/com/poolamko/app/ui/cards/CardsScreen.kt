package com.poolamko.app.ui.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.poolamko.app.ui.components.CardEditorDialog
import com.poolamko.app.ui.components.CardIconBubble
import com.poolamko.app.ui.components.ConfirmDialog
import com.poolamko.app.ui.components.EmptyState
import com.poolamko.app.ui.components.SectionCard
import com.poolamko.app.ui.theme.LocalPoolamColors
import com.poolamko.app.util.MoneyFormatter
import com.poolamko.app.util.PersianDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardsScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: CardsViewModel = viewModel(factory = container.viewModelFactory)
    val cards by vm.cards.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val balances by vm.balances.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<BankCard?>(null) }
    var deleteTarget by remember { mutableStateOf<BankCard?>(null) }

    val formatter = remember(settings.currencyUnit, settings.usePersianDigits) {
        MoneyFormatter(settings.currencyUnit, settings.usePersianDigits)
    }

    LaunchedEffect(Unit) { vm.message.collect { snackbarHostState.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("کارت‌های بانکی") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "بازگشت")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingCard = null; showEditor = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "کارت جدید")
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (cards.isEmpty()) {
                EmptyState(
                    title = "هنوز کارتی تعریف نشده",
                    subtitle = "با دکمه + اولین کارت بانکی خود را اضافه کنید تا هزینه‌های هر کارت جدا دیده شود",
                    icon = Icons.Rounded.CreditCard,
                    actionLabel = "افزودن کارت",
                    onAction = { editingCard = null; showEditor = true },
                )
            } else {
                SectionCard(title = "کارت‌های من") {
                    Column {
                        cards.forEach { card ->
                            CardRow(
                                card = card,
                                count = counts[card.id] ?: 0,
                                balance = balances[card.id] ?: card.initialBalance,
                                formatter = formatter,
                                persianDigits = settings.usePersianDigits,
                                onEdit = { editingCard = card; showEditor = true },
                                onDelete = { deleteTarget = card },
                            )
                        }
                    }
                }
                Text(
                    "موجودی هر کارت = موجودی اولیهٔ کارت + درآمدهای آن − هزینه‌های آن",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(80.dp))
        }
    }

    if (showEditor) {
        CardEditorDialog(
            title = if (editingCard == null) "کارت جدید" else "ویرایش کارت",
            initialName = editingCard?.name ?: "",
            initialBankName = editingCard?.bankName ?: "",
            initialColorArgb = editingCard?.colorArgb ?: 0xFF118AB2,
            initialBalance = editingCard?.initialBalance ?: 0,
            currencyUnit = settings.currencyUnit,
            onSave = { name, bankName, color, initialBalance ->
                vm.save(name, bankName, color, initialBalance, editingCard?.id)
                showEditor = false
            },
            onDismiss = { showEditor = false },
        )
    }

    deleteTarget?.let { card ->
        ConfirmDialog(
            title = "حذف کارت",
            message = "«${card.name}» حذف شود؟ تراکنش‌های این کارت به حالت «بدون کارت» منتقل می‌شوند.",
            confirmLabel = "حذف",
            destructive = true,
            onConfirm = { vm.delete(card); deleteTarget = null },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun CardRow(
    card: BankCard,
    count: Int,
    balance: Long,
    formatter: MoneyFormatter,
    persianDigits: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalPoolamColors.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CardIconBubble(card, 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(card.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            val detail = buildList {
                card.bankName?.let { add(it) }
                add(if (count > 0) (if (persianDigits) PersianDigits.toPersian(count.toString()) else count.toString()) + " تراکنش" else "بدون تراکنش")
            }.joinToString(" · ")
            if (detail.isNotBlank()) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                "موجودی: ${formatter.format(balance)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = if (balance >= 0) MaterialTheme.colorScheme.onSurface else colors.expense,
            )
        }
        IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, contentDescription = "ویرایش", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
    }
}
