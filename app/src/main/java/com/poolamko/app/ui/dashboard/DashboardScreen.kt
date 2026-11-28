package com.poolamko.app.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.model.CardBalance
import com.poolamko.app.domain.model.DashboardData
import com.poolamko.app.domain.model.AppSettings
import com.poolamko.app.ui.components.CardIconBubble
import com.poolamko.app.ui.components.EmptyState
import com.poolamko.app.ui.components.ErrorState
import com.poolamko.app.ui.components.LoadingState
import com.poolamko.app.ui.components.SectionCard
import com.poolamko.app.ui.components.TransactionRow
import com.poolamko.app.ui.components.TrendBadge
import com.poolamko.app.ui.components.UiState
import com.poolamko.app.ui.components.charts.BarGroup
import com.poolamko.app.ui.components.charts.GroupedBarChart
import com.poolamko.app.ui.components.rememberAnimatedLong
import com.poolamko.app.ui.theme.LocalPoolamColors
import com.poolamko.app.util.DateTimeUtils
import com.poolamko.app.util.MoneyFormatter
import java.time.ZoneId

@Composable
fun DashboardScreen(
    container: AppContainer,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onSeeAll: () -> Unit,
) {
    val vm: DashboardViewModel = viewModel(factory = container.viewModelFactory)
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val formatter = remember(settings.currencyUnit, settings.usePersianDigits) {
        MoneyFormatter(settings.currencyUnit, settings.usePersianDigits)
    }
    val zone = remember { DateTimeUtils.zone() }

    Box(Modifier.fillMaxSize()) {
        when (val s = state) {
            is UiState.Loading -> LoadingState()
            is UiState.Error -> ErrorState(s.message, onRetry = vm::retry)
            is UiState.Empty -> EmptyState("هنوز تراکنشی ثبت نشده", "اولین تراکنش خود را ثبت کنید", actionLabel = "ثبت تراکنش", onAction = onAdd)
            is UiState.Content -> DashboardContent(s.data, settings, formatter, zone, onEdit, onSeeAll, onAdd)
        }
        FloatingActionButton(
            onClick = onAdd,
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "ثبت تراکنش جدید")
        }
    }
}

@Composable
private fun DashboardContent(
    data: DashboardData,
    settings: AppSettings,
    formatter: MoneyFormatter,
    zone: ZoneId,
    onEdit: (Long) -> Unit,
    onSeeAll: () -> Unit,
    onAdd: () -> Unit,
) {
    val colors = LocalPoolamColors.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("پولم‌کو؟!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("مدیریت مالی شخصی", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { BalanceCard(data.balance, formatter) }
        if (data.cardBalances.isNotEmpty()) {
            item {
                SectionCard(title = "کارت‌های بانکی") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(data.cardBalances, key = { it.card.id }) { cb ->
                            CardBalanceChip(cb, formatter)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("درآمد این ماه", data.monthIncome, colors.income, Icons.Rounded.ArrowUpward, formatter, Modifier.weight(1f))
                StatCard("هزینه این ماه", data.monthExpense, colors.expense, Icons.Rounded.ArrowDownward, formatter, Modifier.weight(1f))
            }
        }
        item {
            SectionCard(title = "تغییر این ماه", subtitle = "نسبت به پایان ماه گذشته") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("خالص این ماه", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        TrendBadge(data.monthNet, formatter)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ماه گذشته", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            formatter.formatSigned(kotlin.math.abs(data.previousMonthNet), if (data.previousMonthNet >= 0) com.poolamko.app.domain.model.TransactionType.INCOME else com.poolamko.app.domain.model.TransactionType.EXPENSE),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        item {
            SectionCard(title = "خلاصه ۶ ماه اخیر", subtitle = "درآمد و هزینه") {
                val groups = data.summaryMonths.map { BarGroup(it.label.substringBefore(' '), listOf(it.income, it.expense)) }
                GroupedBarChart(
                    groups = groups,
                    colors = listOf(colors.income, colors.expense),
                    seriesNames = listOf("درآمد", "هزینه"),
                )
            }
        }
        item {
            SectionCard(
                title = "آخرین تراکنش‌ها",
                action = { TextButton(onClick = onSeeAll) { Text("مشاهده همه") } },
            ) {
                if (data.recent.isEmpty()) {
                    EmptyState(
                        title = "تراکنشی نیست",
                        subtitle = "با دکمه + اولین تراکنش را ثبت کنید",
                        icon = Icons.Rounded.TrendingUp,
                        actionLabel = "ثبت تراکنش",
                        onAction = onAdd,
                    )
                } else {
                    Column {
                        data.recent.forEach { t ->
                            TransactionRow(t, formatter, zone, onClick = { onEdit(t.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardBalanceChip(cardBalance: CardBalance, formatter: MoneyFormatter) {
    Row(
        Modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CardIconBubble(cardBalance.card, 36.dp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                cardBalance.card.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                formatter.format(cardBalance.balance),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BalanceCard(balance: Long, formatter: MoneyFormatter) {
    val animated = rememberAnimatedLong(balance)
    Box(
        Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)))
            .padding(24.dp),
    ) {
        Column {
            Text("موجودی کل", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f))
            Spacer(Modifier.height(8.dp))
            Text(
                formatter.format(animated),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "موجودی اولیه + درآمدها − هزینه‌ها",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    amount: Long,
    color: Color,
    icon: ImageVector,
    formatter: MoneyFormatter,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(MaterialTheme.shapes.small).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            formatter.format(amount),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}