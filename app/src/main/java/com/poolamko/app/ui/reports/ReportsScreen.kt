package com.poolamko.app.ui.reports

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.model.ReportData
import com.poolamko.app.ui.components.EmptyState
import com.poolamko.app.ui.components.ErrorState
import com.poolamko.app.ui.components.LoadingState
import com.poolamko.app.ui.components.MonthSelector
import com.poolamko.app.ui.components.SectionCard
import com.poolamko.app.ui.components.UiState
import com.poolamko.app.ui.components.charts.BarChart
import com.poolamko.app.ui.components.charts.BarEntry
import com.poolamko.app.ui.components.charts.DonutChart
import com.poolamko.app.ui.components.charts.DonutSlice
import com.poolamko.app.ui.components.charts.LineChart
import com.poolamko.app.ui.components.charts.LinePoint
import com.poolamko.app.ui.theme.LocalPoolamColors
import com.poolamko.app.util.JalaliDate
import com.poolamko.app.util.MoneyFormatter
import com.poolamko.app.util.PersianDigits

@Composable
fun ReportsScreen(container: AppContainer) {
    val vm: ReportsViewModel = viewModel(factory = container.viewModelFactory)
    val state by vm.state.collectAsStateWithLifecycle()
    val selectedKey by vm.selectedMonth.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val formatter = remember(settings.currencyUnit, settings.usePersianDigits) {
        MoneyFormatter(settings.currencyUnit, settings.usePersianDigits)
    }
    val label = JalaliDate.fromMonthKey(selectedKey).formatMonthYear()
    val monthLabel = if (settings.usePersianDigits) PersianDigits.toPersian(label) else label

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("گزارش‌ها و تحلیل", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(12.dp))
        MonthSelector(
            label = monthLabel,
            onPrev = vm::prev,
            onNext = vm::next,
            nextEnabled = selectedKey < vm.currentMonthKey,
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f)) {
            when (val s = state) {
                is UiState.Loading -> LoadingState()
                is UiState.Error -> ErrorState(s.message, onRetry = vm::retry)
                is UiState.Empty -> EmptyState("داده‌ای برای گزارش نیست", "تراکنش‌ها را ثبت کنید تا تحلیل‌ها ساخته شوند", icon = Icons.Rounded.BarChart)
                is UiState.Content -> {
                    val hasData = s.data.months.any { it.income > 0 || it.expense > 0 } || s.data.categoryStats.isNotEmpty()
                    if (!hasData) {
                        EmptyState("داده‌ای برای گزارش نیست", "تراکنش‌ها را ثبت کنید تا تحلیل‌ها ساخته شوند", icon = Icons.Rounded.BarChart)
                    } else {
                        ReportContent(s.data, formatter)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportContent(data: ReportData, formatter: MoneyFormatter) {
    val colors = LocalPoolamColors.current
    val shortLabel: (String) -> String = { it.substringBefore(' ') }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("هزینه ماه", formatter.format(data.selectedMonthExpense), colors.expense, Modifier.weight(1f))
                MetricCard("میانگین روزانه", formatter.format(data.dailyAverageExpense), colors.info, Modifier.weight(1f))
            }
        }
        item { ComparisonCard(data, formatter) }
        item {
            SectionCard(title = "سهم دسته‌ها از هزینه", subtitle = data.selectedMonthLabel) {
                if (data.categoryStats.isEmpty()) {
                    Text("هزینه‌ای در این ماه ثبت نشده", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(
                            slices = data.categoryStats.map { DonutSlice(it.category.name, it.total, Color(it.category.colorArgb.toInt())) },
                            centerTitle = "هزینه ماه",
                            centerValue = formatter.formatCompact(data.selectedMonthExpense),
                            modifier = Modifier.size(150.dp),
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            data.categoryStats.take(5).forEach { stat ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(stat.category.colorArgb.toInt())))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stat.category.name, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                                    Text(percent(stat.share, formatter.persianDigits), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            data.topCategory?.let { top ->
                SectionCard(title = "بیشترین دسته هزینه", subtitle = data.selectedMonthLabel) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.poolamko.app.ui.components.CategoryIconBubble(top.category, 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(top.category.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("${top.count} خرید · ${percent(top.share, formatter.persianDigits)} از هزینه‌ها", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(formatter.format(top.total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.expense)
                    }
                }
            }
        }
        item {
            SectionCard(title = "هزینه ماهانه", subtitle = "۶ ماه اخیر") {
                BarChart(
                    entries = data.months.map { BarEntry(shortLabel(it.label), it.expense, colors.expense) },
                    valueLabel = { formatter.formatCompact(it) },
                )
            }
        }
        item {
            SectionCard(title = "درآمد ماهانه", subtitle = "۶ ماه اخیر") {
                BarChart(
                    entries = data.months.map { BarEntry(shortLabel(it.label), it.income, colors.income) },
                    valueLabel = { formatter.formatCompact(it) },
                )
            }
        }
        item {
            SectionCard(title = "روند موجودی", subtitle = "پایان هر ماه") {
                LineChart(
                    points = data.balanceTrend.map { LinePoint(shortLabel(it.label), it.balance) },
                    color = colors.balance,
                )
            }
        }
        item {
            SectionCard(title = "تنوع خریدها", subtitle = "تعداد دسته‌های متمایز هر ماه") {
                BarChart(
                    entries = data.months.map { BarEntry(shortLabel(it.label), it.distinctExpenseCategories.toLong(), colors.info) },
                    valueLabel = { if (formatter.persianDigits) PersianDigits.toPersian(it.toString()) else it.toString() },
                )
            }
        }
        item {
            SectionCard(title = "تعداد خرید هر دسته", subtitle = data.selectedMonthLabel) {
                if (data.categoryStats.isEmpty()) {
                    Text("خریدی در این ماه ثبت نشده", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        data.categoryStats.forEach { stat ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                com.poolamko.app.ui.components.CategoryIconBubble(stat.category, 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(stat.category.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                    Text("${stat.count} خرید", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(formatter.format(stat.total), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun percent(share: Float, persianDigits: Boolean): String {
    val text = String.format(java.util.Locale.US, "%.0f٪", share * 100)
    return if (persianDigits) PersianDigits.toPersian(text) else text
}

@Composable
private fun MetricCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier.clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.height(10.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun ComparisonCard(data: ReportData, formatter: MoneyFormatter) {
    val colors = LocalPoolamColors.current
    val delta = data.expenseDeltaPercent
    SectionCard(title = "مقایسه با ماه قبل", subtitle = "هزینه ماه جاری نسبت به ماه گذشته") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ماه قبل", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatter.format(data.previousMonthExpense), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            if (delta != null) {
                val increased = delta > 0
                val color = if (increased) colors.expense else colors.income
                val sign = if (increased) "+" else "−"
                val text = "$sign${String.format(java.util.Locale.US, "%.0f", kotlin.math.abs(delta))}٪"
                Box(Modifier.clip(MaterialTheme.shapes.small).background(color.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(if (formatter.persianDigits) PersianDigits.toPersian(text) else text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
                }
            } else {
                Text("ماه قبل هزینه‌ای نبود", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}