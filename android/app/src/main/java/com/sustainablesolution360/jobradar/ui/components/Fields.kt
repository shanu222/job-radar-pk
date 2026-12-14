package com.sustainablesolution360.jobradar.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.sustainablesolution360.jobradar.ui.theme.JR

@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onDone: (() -> Unit)? = null,
    supporting: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        isError = isError,
        leadingIcon = leading,
        trailingIcon = trailing,
        visualTransformation = visualTransformation,
        supportingText = supporting?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction, capitalization = capitalization),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }, onGo = { onDone?.invoke() }),
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            disabledContainerColor = MaterialTheme.colorScheme.surface,
            disabledTextColor = MaterialTheme.colorScheme.onSurface,
            disabledBorderColor = MaterialTheme.colorScheme.outline,
            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
fun PasswordField(value: String, onValueChange: (String) -> Unit, label: String = "Password", imeAction: ImeAction = ImeAction.Done, onDone: (() -> Unit)? = null, supporting: String? = null) {
    var visible by rememberSaveable { mutableStateOf(false) }
    AppTextField(
        value, onValueChange, label,
        keyboardType = KeyboardType.Password, imeAction = imeAction, onDone = onDone, supporting = supporting,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, if (visible) "Hide password" else "Show password")
            }
        },
    )
}

/** A field that opens a searchable bottom-sheet list. */
@Composable
fun PickerField(label: String, value: String?, options: Map<String, String>, onPick: (String) -> Unit, modifier: Modifier = Modifier, searchable: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        AppTextField(
            value = value?.let { options[it] }.orEmpty(),
            onValueChange = {},
            label = label,
            enabled = false,
            trailing = { Icon(Icons.Outlined.ExpandMore, null) },
        )
        // A transparent layer takes the tap, since a disabled text field doesn't
        Box(Modifier.matchParentSize().clickable { open = true })
    }
    if (open) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var q by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { open = false }, sheetState = sheet) {
            Column(Modifier.navigationBarsPadding()) {
                Text(label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
                if (searchable) {
                    AppTextField(q, { q = it }, "Search", modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp), leading = { Icon(Icons.Outlined.Search, null) })
                }
                LazyColumn(Modifier.heightIn(max = 520.dp)) {
                    items(options.entries.filter { q.isBlank() || it.value.contains(q, ignoreCase = true) }.toList(), key = { it.key }) { (k, v) ->
                        ListItem(
                            headlineContent = { Text(v) },
                            trailingContent = { if (k == value) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary) },
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.clickable { onPick(k); open = false },
                        )
                    }
                }
            }
        }
    }
}

/** Editable list of short text items (skills, job titles, locations). */
@Composable
fun ChipsEditor(label: String, items: List<String>, onChange: (List<String>) -> Unit, placeholder: String, max: Int = 80) {
    var input by remember { mutableStateOf("") }
    fun commit() {
        val parts = input.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isNotEmpty()) onChange((items + parts).distinctBy { it.lowercase() }.take(max))
        input = ""
    }
    Column {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.size(8.dp))
        if (items.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { item ->
                    InputChip(
                        selected = false,
                        onClick = { onChange(items - item) },
                        label = { Text(item) },
                        trailingIcon = { Icon(Icons.Outlined.Close, "Remove", Modifier.size(16.dp)) },
                    )
                }
            }
        }
        AppTextField(
            value = input,
            onValueChange = { if (it.endsWith(",")) { input = it; commit() } else input = it },
            label = placeholder,
            imeAction = ImeAction.Done,
            onDone = { commit() },
            capitalization = KeyboardCapitalization.Words,
            trailing = { if (input.isNotBlank()) IconButton(onClick = { commit() }) { Icon(Icons.Filled.Check, "Add") } },
        )
    }
}

@Composable
fun SettingsGroup(title: String?, content: @Composable () -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (title != null) Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = JR.signals.inkSoft, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, JR.signals.line)) {
            Column { content() }
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    destructive: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(title, color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface) },
        supportingContent = subtitle?.let { { Text(it, color = JR.signals.inkSoft) } },
        leadingContent = icon?.let { { Icon(it, null, tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) } },
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
    )
}

@Composable
fun Banner(text: String, modifier: Modifier = Modifier, tone: BannerTone = BannerTone.Info, action: String? = null, onAction: (() -> Unit)? = null) {
    val s = JR.signals
    val (fg, bg) = when (tone) {
        BannerTone.Info -> MaterialTheme.colorScheme.onPrimaryContainer to MaterialTheme.colorScheme.primaryContainer
        BannerTone.Good -> s.match to s.matchTint
        BannerTone.Warn -> s.alert to s.alertTint
        BannerTone.Bad -> s.danger to s.dangerTint
    }
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small, color = bg) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = fg, modifier = Modifier.weight(1f))
            if (action != null && onAction != null) {
                Spacer(Modifier.width(8.dp))
                Text(action, style = MaterialTheme.typography.labelLarge, color = fg, modifier = Modifier.clickable(onClick = onAction).padding(4.dp))
            }
        }
    }
}

enum class BannerTone { Info, Good, Warn, Bad }
