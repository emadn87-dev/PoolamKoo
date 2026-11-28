package com.poolamko.app.ui.categories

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
import androidx.compose.material.icons.rounded.Add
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
import com.poolamko.app.domain.model.Category
import com.poolamko.app.domain.model.TransactionType
import com.poolamko.app.ui.components.CategoryEditorDialog
import com.poolamko.app.ui.components.CategoryIconBubble
import com.poolamko.app.ui.components.ConfirmDialog
import com.poolamko.app.ui.components.SectionCard
import com.poolamko.app.util.PersianDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(container: AppContainer) {
    val vm: CategoriesViewModel = viewModel(factory = container.viewModelFactory)
    val categories by vm.categories.collectAsStateWithLifecycle()
    val counts by vm.counts.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showEditor by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var editorType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var deleteTarget by remember { mutableStateOf<Category?>(null) }

    LaunchedEffect(Unit) { vm.message.collect { snackbarHostState.showSnackbar(it) } }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { editingCategory = null; editorType = TransactionType.EXPENSE; showEditor = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "دسته‌بندی جدید")
            }
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("دسته‌بندی‌ها", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            CategorySection(
                title = "دسته‌های هزینه",
                categories = categories.filter { it.type == TransactionType.EXPENSE },
                counts = counts,
                onAdd = { editingCategory = null; editorType = TransactionType.EXPENSE; showEditor = true },
                onEdit = { editingCategory = it; editorType = it.type; showEditor = true },
                onDelete = { deleteTarget = it },
            )
            CategorySection(
                title = "دسته‌های درآمد",
                categories = categories.filter { it.type == TransactionType.INCOME },
                counts = counts,
                onAdd = { editingCategory = null; editorType = TransactionType.INCOME; showEditor = true },
                onEdit = { editingCategory = it; editorType = it.type; showEditor = true },
                onDelete = { deleteTarget = it },
            )
            Spacer(Modifier.height(80.dp))
        }
    }

    if (showEditor) {
        CategoryEditorDialog(
            title = if (editingCategory == null) "دسته‌بندی جدید" else "ویرایش دسته‌بندی",
            initialName = editingCategory?.name ?: "",
            initialIconKey = editingCategory?.iconKey ?: "more",
            initialColorArgb = editingCategory?.colorArgb ?: 0xFF0B6E4F,
            onSave = { name, iconKey, color ->
                vm.save(name, editorType, iconKey, color, editingCategory?.id)
                showEditor = false
            },
            onDismiss = { showEditor = false },
        )
    }

    deleteTarget?.let { cat ->
        ConfirmDialog(
            title = "حذف دسته‌بندی",
            message = "«${cat.name}» حذف شود؟ تراکنش‌های آن به دسته «سایر» منتقل می‌شوند.",
            confirmLabel = "حذف",
            destructive = true,
            onConfirm = { vm.delete(cat); deleteTarget = null },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun CategorySection(
    title: String,
    categories: List<Category>,
    counts: Map<Long, Int>,
    onAdd: () -> Unit,
    onEdit: (Category) -> Unit,
    onDelete: (Category) -> Unit,
) {
    SectionCard(
        title = title,
        action = { TextButton(onClick = onAdd) { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.height(18.dp)); Spacer(Modifier.width(4.dp)); Text("افزودن") } },
    ) {
        if (categories.isEmpty()) {
            Text("دسته‌بندی‌ای نیست", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column {
                categories.forEach { c ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CategoryIconBubble(c, 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                            val count = counts[c.id] ?: 0
                            Text(
                                if (count > 0) "$count تراکنش" else "بدون تراکنش",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onEdit(c) }) { Icon(Icons.Rounded.Edit, contentDescription = "ویرایش", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                        IconButton(onClick = { onDelete(c) }) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}