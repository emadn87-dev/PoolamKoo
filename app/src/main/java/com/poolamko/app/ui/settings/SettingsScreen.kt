package com.poolamko.app.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poolamko.app.R
import com.poolamko.app.di.AppContainer
import com.poolamko.app.domain.model.ThemeMode
import com.poolamko.app.ui.components.ConfirmDialog
import com.poolamko.app.ui.components.SectionCard
import com.poolamko.app.util.MoneyFormatter
import com.poolamko.app.util.PersianDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(container: AppContainer, onManageCategories: () -> Unit, onManageCards: () -> Unit) {
    val vm: SettingsViewModel = viewModel(factory = container.viewModelFactory)
    val settings by vm.settings.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showBalanceDialog by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val formatter = remember(settings.currencyUnit, settings.usePersianDigits) {
        MoneyFormatter(settings.currencyUnit, settings.usePersianDigits)
    }

    val jsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let { vm.exportJson(it) } }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri -> uri?.let { vm.exportCsv(it) } }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { pendingRestore = it } }

    LaunchedEffect(Unit) { vm.message.collect { snackbarHostState.showSnackbar(it) } }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("تنظیمات", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)

            SectionCard(title = "ظاهر", subtitle = "تم روشن و تاریک") {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    SegmentedButton(selected = settings.themeMode == ThemeMode.LIGHT, onClick = { vm.setTheme(ThemeMode.LIGHT) }, shape = SegmentedButtonDefaults.itemShape(0, 3)) { Text("روشن") }
                    SegmentedButton(selected = settings.themeMode == ThemeMode.DARK, onClick = { vm.setTheme(ThemeMode.DARK) }, shape = SegmentedButtonDefaults.itemShape(1, 3)) { Text("تاریک") }
                    SegmentedButton(selected = settings.themeMode == ThemeMode.SYSTEM, onClick = { vm.setTheme(ThemeMode.SYSTEM) }, shape = SegmentedButtonDefaults.itemShape(2, 3)) { Text("سیستم") }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("ارقام فارسی", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("نمایش اعداد با ارقام فارسی", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.usePersianDigits, onCheckedChange = vm::setPersianDigits)
                }
            }

            SectionCard(title = "واحد پول", subtitle = "واحد نمایش مبالغ") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = settings.currencyUnit == "تومان", onClick = { vm.setCurrency("تومان") }, label = { Text("تومان") })
                    FilterChip(selected = settings.currencyUnit == "ریال", onClick = { vm.setCurrency("ریال") }, label = { Text("ریال") })
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = settings.currencyUnit,
                    onValueChange = { if (it.isNotBlank()) vm.setCurrency(it.trim()) },
                    label = { Text("واحد دلخواه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionCard(title = "موجودی اولیه", subtitle = "مبنای محاسبه موجودی") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(formatter.format(settings.initialBalance), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("موجودی = اولیه + درآمدها − هزینه‌ها", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { showBalanceDialog = true }) { Text("ویرایش") }
                }
            }

            SectionCard(title = "دسته‌بندی‌ها") {
                Row(Modifier.fillMaxWidth().clickable(onClick = onManageCategories).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text("مدیریت دسته‌بندی‌ها", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SectionCard(title = "کارت‌های بانکی") {
                Row(Modifier.fillMaxWidth().clickable(onClick = onManageCards).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text("مدیریت کارت‌ها", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SectionCard(title = "پشتیبان و خروجی", subtitle = "ذخیره و بازیابی اطلاعات") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { jsonLauncher.launch(vm.suggestedJsonName()) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("خروجی پشتیبان کامل (JSON)")
                    }
                    OutlinedButton(onClick = { csvLauncher.launch(vm.suggestedCsvName()) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("خروجی تراکنش‌ها (CSV)")
                    }
                    OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("بازیابی از پشتیبان")
                    }
                }
            }

            SectionCard(title = "درباره") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(R.drawable.logo),
                        contentDescription = "لوگوی پولم‌کو؟!",
                        modifier = Modifier.height(150.dp).clip(MaterialTheme.shapes.medium),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("پولم‌کو؟!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("نسخه ۱٫۰٫۰", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text("تمام اطلاعات به‌صورت محلی روی دستگاه شما ذخیره می‌شود و هیچ داده‌ای به اینترنت ارسال نمی‌گردد.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showBalanceDialog) {
        var text by remember { mutableStateOf(settings.initialBalance.toString()) }
        AlertDialog(
            onDismissRequest = { showBalanceDialog = false },
            title = { Text("موجودی اولیه") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("مبلغ (${settings.currencyUnit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = PersianDigits.parseAmount(text)
                    if (value != null) vm.setInitialBalance(value)
                    showBalanceDialog = false
                }) { Text("ذخیره") }
            },
            dismissButton = { TextButton(onClick = { showBalanceDialog = false }) { Text("انصراف") } },
        )
    }

    pendingRestore?.let { uri ->
        ConfirmDialog(
            title = "بازیابی پشتیبان",
            message = "تمام تراکنش‌ها، دسته‌بندی‌ها و تنظیمات فعلی با محتوای فایل پشتیبان جایگزین می‌شوند. ادامه می‌دهید؟",
            confirmLabel = "بازیابی",
            destructive = true,
            onConfirm = { vm.restore(uri); pendingRestore = null },
            onDismiss = { pendingRestore = null },
        )
    }
}