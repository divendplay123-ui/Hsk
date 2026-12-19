package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CustomLibrary
import com.example.data.model.CustomLibraryItem
import com.example.data.model.HskWordEntry
import com.example.domain.CustomLibraryCodec
import com.example.domain.CustomLibraryImportResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomLibrariesActionHeader(
    hasLibraries: Boolean,
    statusMessage: String?,
    onDismissStatus: () -> Unit,
    onCreateClick: () -> Unit,
    onImportClick: () -> Unit,
    onExportAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCreateClick,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("custom_create_library_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Создать")
            }

            OutlinedButton(
                onClick = onImportClick,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("custom_import_library_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.UploadFile,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Импорт")
            }
        }

        if (hasLibraries) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onExportAllClick,
                    modifier = Modifier.testTag("custom_export_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Экспортировать все списки")
                }
            }
        }

        if (!statusMessage.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissStatus) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Закрыть",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CustomLibrariesEmptyCard(
    onCreateClick: () -> Unit,
    onImportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.LibraryBooks,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Своих списков пока нет",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Нажмите «Создать», чтобы добавить свои иероглифы, слова, пиньинь и переводы, или импортируйте готовую библиотеку.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                FilledTonalButton(onClick = onCreateClick) {
                    Text("Создать список")
                }
                OutlinedButton(onClick = onImportClick) {
                    Text("Импорт")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomLibraryCard(
    library: CustomLibrary,
    onStudyClick: () -> Unit,
    onEditClick: () -> Unit,
    onExportClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onSelectWord: (HskWordEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(library.id) { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("custom_library_card_${library.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = library.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${library.items.size} записей",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("custom_library_edit_${library.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Редактировать",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onExportClick,
                        modifier = Modifier.testTag("custom_library_export_${library.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Экспортировать",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("custom_library_delete_${library.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Удалить",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (library.items.isNotEmpty()) {
                val visibleItems = if (expanded) library.items else library.items.take(6)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    visibleItems.forEach { item ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectWord(item.toHskWordEntry()) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.hanzi,
                                    fontSize = 18.sp,
                                    fontFamily = FontFamily.Serif,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (item.pinyin.isNotBlank()) {
                                    Text(
                                        text = item.pinyin,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (library.items.size > 6) {
                    TextButton(
                        onClick = { expanded = !expanded },
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                    ) {
                        Text(
                            if (expanded) "Свернуть список" else "Показать все (${library.items.size})"
                        )
                    }
                }
            } else {
                Text(
                    text = "Список пока пуст — нажмите редактировать, чтобы добавить записи.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onStudyClick,
                    enabled = library.items.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("custom_library_study_${library.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Учить список")
                }

                OutlinedButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Изменить")
                }
            }
        }
    }
}

@Composable
fun CustomLibraryEditorDialog(
    initialLibrary: CustomLibrary?,
    onLookupSuggestion: (String) -> Pair<String, String>?,
    onDismiss: () -> Unit,
    onSave: (existingId: String?, name: String, items: List<CustomLibraryItem>) -> Unit
) {
    var libraryName by remember(initialLibrary?.id) {
        mutableStateOf(initialLibrary?.name ?: "")
    }
    val items = remember(initialLibrary?.id) {
        mutableStateListOf<CustomLibraryItem>().apply {
            if (initialLibrary != null) addAll(initialLibrary.items)
        }
    }
    var hanziInput by remember { mutableStateOf("") }
    var pinyinInput by remember { mutableStateOf("") }
    var meaningInput by remember { mutableStateOf("") }
    var editingIndex by remember { mutableIntStateOf(-1) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val catalogSuggestion = remember(hanziInput) {
        onLookupSuggestion(hanziInput)
    }

    fun commitCurrentRow(): Boolean {
        val cleanHanzi = hanziInput.trim()
        val cleanPinyin = pinyinInput.trim()
        val cleanMeaning = meaningInput.trim()
        if (cleanHanzi.isEmpty()) {
            validationError = "Введите иероглиф или слово в первую ячейку"
            return false
        }
        validationError = null
        if (editingIndex in items.indices) {
            val prev = items[editingIndex]
            items[editingIndex] = prev.copy(
                hanzi = cleanHanzi,
                pinyin = cleanPinyin,
                meaningRu = cleanMeaning
            )
            editingIndex = -1
        } else {
            items.add(
                CustomLibraryItem(
                    id = 0,
                    hanzi = cleanHanzi,
                    pinyin = cleanPinyin,
                    meaningRu = cleanMeaning
                )
            )
        }
        hanziInput = ""
        pinyinInput = ""
        meaningInput = ""
        return true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 580.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (initialLibrary == null) "Новый список" else "Редактировать список",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Закрыть")
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = libraryName,
                        onValueChange = { libraryName = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_lib_name_input"),
                        label = { Text("Название списка") },
                        placeholder = { Text("Например: Урок 16 или Слова к зачёту") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    // 3 input cells: Hanzi, Pinyin, Translation
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (editingIndex >= 0) {
                                    "Редактирование записи #${editingIndex + 1}"
                                } else {
                                    "Добавить запись (3 ячейки)"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            OutlinedTextField(
                                value = hanziInput,
                                onValueChange = {
                                    hanziInput = it
                                    if (validationError != null) validationError = null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_item_hanzi_input"),
                                label = { Text("Иероглиф / слово") },
                                placeholder = { Text("Например: 银行 или 冰") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            if (catalogSuggestion != null && (pinyinInput.isBlank() || meaningInput.isBlank())) {
                                AssistChip(
                                    onClick = {
                                        if (pinyinInput.isBlank()) pinyinInput = catalogSuggestion.first
                                        if (meaningInput.isBlank()) meaningInput = catalogSuggestion.second
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "Подставить: ${catalogSuggestion.first} — ${catalogSuggestion.second}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }

                            OutlinedTextField(
                                value = pinyinInput,
                                onValueChange = { pinyinInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_item_pinyin_input"),
                                label = { Text("Пиньинь") },
                                placeholder = { Text("Например: yínháng") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = meaningInput,
                                onValueChange = { meaningInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_item_meaning_input"),
                                label = { Text("Перевод") },
                                placeholder = { Text("Например: банк") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )

                            if (validationError != null) {
                                Text(
                                    text = validationError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (editingIndex >= 0) {
                                    OutlinedButton(
                                        onClick = {
                                            editingIndex = -1
                                            hanziInput = ""
                                            pinyinInput = ""
                                            meaningInput = ""
                                            validationError = null
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Отмена")
                                    }
                                }
                                FilledTonalButton(
                                    onClick = { commitCurrentRow() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("custom_item_add_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (editingIndex >= 0) Icons.Filled.Check else Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (editingIndex >= 0) "Сохранить правку" else "Добавить в список")
                                }
                            }
                        }
                    }

                    Text(
                        text = "Записи в списке (${items.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (items.isEmpty()) {
                        Text(
                            text = "Добавьте хотя бы один иероглиф или слово выше.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items.forEachIndexed { idx, item ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (editingIndex == idx) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = item.hanzi,
                                            fontSize = 24.sp,
                                            fontFamily = FontFamily.Serif,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            if (item.pinyin.isNotBlank()) {
                                                Text(
                                                    text = item.pinyin,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (item.meaningRu.isNotBlank()) {
                                                Text(
                                                    text = item.meaningRu,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                editingIndex = idx
                                                hanziInput = item.hanzi
                                                pinyinInput = item.pinyin
                                                meaningInput = item.meaningRu
                                                validationError = null
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = "Редактировать запись",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                items.removeAt(idx)
                                                if (editingIndex == idx) {
                                                    editingIndex = -1
                                                    hanziInput = ""
                                                    pinyinInput = ""
                                                    meaningInput = ""
                                                } else if (editingIndex > idx) {
                                                    editingIndex -= 1
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Удалить запись",
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Отмена")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (hanziInput.isNotBlank()) {
                                commitCurrentRow()
                            }
                            if (items.isEmpty()) {
                                validationError = "Добавьте хотя бы одну запись перед сохранением"
                                return@Button
                            }
                            onSave(initialLibrary?.id, libraryName, items.toList())
                        },
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .testTag("custom_lib_save_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Сохранить список")
                    }
                }
            }
        }
    }
}

@Composable
fun ImportCustomLibraryDialog(
    onDismiss: () -> Unit,
    onImportRaw: (rawText: String, fallbackName: String) -> CustomLibraryImportResult,
    onImportSuccess: (importedCount: Int, totalItems: Int) -> Unit
) {
    val context = LocalContext.current
    var fallbackName by remember { mutableStateOf("") }
    var pastedText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val openFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val fileText = readTextFromUri(context, uri)
        if (fileText == null) {
            errorMessage = "Не удалось прочитать выбранный файл"
            return@rememberLauncherForActivityResult
        }
        val fileDisplayName = resolveFileDisplayName(context, uri)
            ?.substringBeforeLast('.')
            ?.trim()
            .orEmpty()
        val effectiveName = fallbackName.trim().ifEmpty { fileDisplayName }.ifEmpty { "Импортированный список" }
        when (val result = onImportRaw(fileText, effectiveName)) {
            is CustomLibraryImportResult.Success -> {
                val totalItems = result.libraries.sumOf { it.items.size }
                onImportSuccess(result.libraries.size, totalItems)
            }
            is CustomLibraryImportResult.Error -> {
                errorMessage = result.messageRu
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Импорт библиотеки",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Filled.Close, contentDescription = "Закрыть")
                    }
                }

                Text(
                    text = "Выберите файл экспорта (.json, .tsv, .csv, .txt) или вставьте текст списка ниже.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = {
                        errorMessage = null
                        openFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("custom_import_file_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Выбрать файл с устройства")
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OutlinedTextField(
                    value = fallbackName,
                    onValueChange = { fallbackName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Название (необязательно для JSON)") },
                    placeholder = { Text("Например: Список от одногруппника") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = pastedText,
                    onValueChange = {
                        pastedText = it
                        if (errorMessage != null) errorMessage = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp)
                        .testTag("custom_import_text_input"),
                    label = { Text("JSON или строки списка") },
                    placeholder = {
                        Text("银行 | yínháng | банк\n冰 | bīng | лёд\nили вставьте JSON из экспорта")
                    },
                    maxLines = 8,
                    shape = RoundedCornerShape(12.dp)
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Отмена")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val effectiveName = fallbackName.trim().ifEmpty { "Импортированный список" }
                            when (val result = onImportRaw(pastedText, effectiveName)) {
                                is CustomLibraryImportResult.Success -> {
                                    val totalItems = result.libraries.sumOf { it.items.size }
                                    onImportSuccess(result.libraries.size, totalItems)
                                }
                                is CustomLibraryImportResult.Error -> {
                                    errorMessage = result.messageRu
                                }
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 46.dp)
                            .testTag("custom_import_confirm_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Импортировать")
                    }
                }
            }
        }
    }
}

@Composable
fun ExportCustomLibraryDialog(
    title: String,
    suggestedFileName: String,
    libraries: List<CustomLibrary>,
    onDismiss: () -> Unit,
    onExportFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val jsonPayload = remember(libraries) {
        CustomLibraryCodec.exportLibrariesToJson(libraries)
    }

    val createFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = writeTextToUri(context, uri, jsonPayload)
        if (ok) {
            onExportFeedback("Файл библиотеки сохранён — его можно импортировать на любом устройстве")
            onDismiss()
        } else {
            onExportFeedback("Не удалось сохранить файл")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Экспорт: $title",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val totalItems = libraries.sumOf { it.items.size }
                Text(
                    text = "Списков: ${libraries.size} · записей: $totalItems. Вы можете сохранить файл .json или отправить его в мессенджер для импорта.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { createFileLauncher.launch(suggestedFileName) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Сохранить файл .json")
                }

                FilledTonalButton(
                    onClick = {
                        runCatching {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, title)
                                putExtra(Intent.EXTRA_TEXT, jsonPayload)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Поделиться библиотекой"))
                        }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Поделиться текстом")
                }

                OutlinedButton(
                    onClick = {
                        runCatching {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText(title, jsonPayload))
                        }
                        onExportFeedback("JSON библиотеки скопирован в буфер обмена")
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Скопировать JSON")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
        }
    )
}

@Composable
fun ConfirmDeleteLibraryDialog(
    libraryName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Удалить список?") },
        text = { Text("Список «$libraryName» и все его записи будут удалены с устройства.") },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Удалить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

private fun readTextFromUri(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
}.getOrNull()

private fun writeTextToUri(context: Context, uri: Uri, content: String): Boolean = runCatching {
    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(content) }
    true
}.getOrDefault(false)

private fun resolveFileDisplayName(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) cursor.getString(idx) else null
        } else {
            null
        }
    }
}.getOrNull()
