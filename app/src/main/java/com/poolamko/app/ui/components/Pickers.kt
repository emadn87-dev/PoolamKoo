package com.poolamko.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.poolamko.app.domain.model.BankCard
import com.poolamko.app.domain.model.Category
import com.poolamko.app.util.DateTimeUtils
import com.poolamko.app.util.IconCatalog
import com.poolamko.app.util.JalaliDate
import com.poolamko.app.util.PersianDigits

@Composable
fun JalaliDatePickerDialog(
    initial: JalaliDate,
    onConfirm: (JalaliDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var year by remember { mutableIntStateOf(initial.year) }
    var month by remember { mutableIntStateOf(initial.month) }
    var day by remember { mutableIntStateOf(initial.day) }
    val today = remember { JalaliDate.today(DateTimeUtils.zone()) }

    fun changeMonth(delta: Int) {
        var m = month + delta
        var y = year
        if (m < 1) { m = 12; y-- }
        if (m > 12) { m = 1; y++ }
        month = m
        year = y
        day = day.coerceAtMost(JalaliDate.daysInMonth(y, m))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب تاریخ") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { changeMonth(-1) }) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = "ماه قبل")
                    }
                    Text(
                        "${JalaliDate.MONTH_NAMES[month - 1]} ${PersianDigits.toPersian(year.toString())}",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                    IconButton(onClick = { changeMonth(1) }) {
                        Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = "ماه بعد")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth()) {
                    JalaliDate.WEEKDAY_SHORT.forEach {
                        Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(4.dp))
                val offset = JalaliDate.weekDayIndex(JalaliDate(year, month, 1).toLocalDate())
                val dim = JalaliDate.daysInMonth(year, month)
                val cells = mutableListOf<Int?>()
                repeat(offset) { cells.add(null) }
                for (d in 1..dim) cells.add(d)
                while (cells.size % 7 != 0) cells.add(null)
                cells.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { d ->
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                                if (d != null) {
                                    val selected = d == day
                                    val isToday = year == today.year && month == today.month && d == today.day
                                    Box(
                                        Modifier.fillMaxSize().clip(CircleShape)
                                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                            .then(if (isToday && !selected) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                                            .clickable { day = d },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            PersianDigits.toPersian(d.toString()),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(JalaliDate(year, month, day)) }) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )
}

@Composable
fun CategoryPickerDialog(
    categories: List<Category>,
    selectedId: Long?,
    onSelect: (Category) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب دسته‌بندی") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                categories.forEach { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(c) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CategoryIconBubble(c, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(c.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        if (c.id == selectedId) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "انتخاب شده", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onCreateNew, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("دسته‌بندی جدید")
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
    )
}

@Composable
fun CardPickerDialog(
    cards: List<BankCard>,
    selectedCardId: Long?,
    onSelect: (BankCard?) -> Unit,
    onCreateNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب کارت") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                Row(
                    Modifier.fillMaxWidth().clickable { onSelect(null) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("بدون کارت", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (selectedCardId == null) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "انتخاب شده", tint = MaterialTheme.colorScheme.primary)
                    }
                }
                cards.forEach { card ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(card) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CardIconBubble(card, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(card.name, style = MaterialTheme.typography.bodyLarge)
                            card.bankName?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (card.id == selectedCardId) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "انتخاب شده", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onCreateNew, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("کارت جدید")
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
    )
}

@Composable
fun IconPickerDialog(
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب آیکون") },
        text = {
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                IconCatalog.pickerKeys.chunked(5).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { key ->
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(4.dp), contentAlignment = Alignment.Center) {
                                val selected = key == selectedKey
                                Box(
                                    Modifier.size(48.dp).clip(CircleShape)
                                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { onSelect(key) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        IconCatalog.icon(key),
                                        contentDescription = key,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
    )
}

private val ColorPalette = listOf(
    0xFF0B6E4F, 0xFF06A77D, 0xFF118AB2, 0xFF2D7FF9, 0xFF3A86FF,
    0xFF7B5EA7, 0xFF9B5DE5, 0xFFEF476F, 0xFFE76F51, 0xFFEF8354,
    0xFFE09F1F, 0xFFFFB703, 0xFFD64550, 0xFF8A6D00, 0xFF414942, 0xFF0E7C7B,
)

@Composable
fun ColorPickerDialog(
    selectedArgb: Long,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("انتخاب رنگ") },
        text = {
            Column {
                ColorPalette.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { argb ->
                            Box(Modifier.weight(1f).aspectRatio(1f).padding(4.dp), contentAlignment = Alignment.Center) {
                                val selected = argb == selectedArgb
                                Box(
                                    Modifier.fillMaxSize().clip(CircleShape).background(Color(argb.toInt()))
                                        .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                        .clickable { onSelect(argb) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("بستن") } },
    )
}