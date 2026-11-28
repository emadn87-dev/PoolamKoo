package com.poolamko.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.poolamko.app.util.IconCatalog

@Composable
fun CategoryEditorDialog(
    title: String,
    initialName: String,
    initialIconKey: String,
    initialColorArgb: Long,
    onSave: (name: String, iconKey: String, colorArgb: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var iconKey by remember { mutableStateOf(initialIconKey) }
    var colorArgb by remember { mutableLongStateOf(initialColorArgb) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام دسته‌بندی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(52.dp).clip(CircleShape)
                            .background(Color(colorArgb.toInt()).copy(alpha = 0.18f))
                            .clickable { showIconPicker = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(IconCatalog.icon(iconKey), contentDescription = "انتخاب آیکون", tint = Color(colorArgb.toInt()))
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier.size(52.dp).clip(CircleShape).background(Color(colorArgb.toInt()))
                            .clickable { showColorPicker = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.ArrowDropDown, contentDescription = "انتخاب رنگ", tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("آیکون و رنگ را انتخاب کنید", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim(), iconKey, colorArgb) }) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
    )

    if (showIconPicker) {
        IconPickerDialog(iconKey, onSelect = { iconKey = it; showIconPicker = false }, onDismiss = { showIconPicker = false })
    }
    if (showColorPicker) {
        ColorPickerDialog(colorArgb, onSelect = { colorArgb = it; showColorPicker = false }, onDismiss = { showColorPicker = false })
    }
}