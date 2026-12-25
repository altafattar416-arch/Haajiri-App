package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.repository.CsvStudentImportRow
import com.example.ui.i18n.tr
import com.example.ui.theme.HaajiriTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bulk CSV / Excel Student Import Sheet.
 * Supports picking any `.csv` / `.txt` file OR pasting lines directly (`Name, Roll, Class, Parent Phone`),
 * shows a live parsed preview, and imports all students into Firestore in one batch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CsvImportSheet(
    defaultClassName: String,
    onImportStudents: (List<CsvStudentImportRow>) -> Unit,
    onEmitMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ext = HaajiriTheme.extendedColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var rawCsvText by remember { mutableStateOf("") }
    var fallbackClass by remember(defaultClassName) { mutableStateOf(defaultClassName.ifBlank { "General" }) }

    val parsedRows = remember(rawCsvText, fallbackClass) {
        parseStudentCsvRows(rawCsvText, fallbackClass.ifBlank { "General" })
    }

    val openCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                }
            }
            loaded.onSuccess { text ->
                rawCsvText = text.replace("\uFEFF", "").trim()
            }.onFailure { err ->
                onEmitMessage("Could not read file: ${err.message ?: "Error"}")
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                    Column {
                        Text(
                            text = tr("Bulk CSV Student Import", "CSV سے طلبہ درآمد کریں"),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = tr(
                                "Add 50–100 students from Excel / CSV in seconds",
                                "ایکسل یا CSV فائل سے درجنوں طلبہ فوراً شامل کریں"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = tr("Close", "بند کریں"))
                }
            }

            OutlinedButton(
                onClick = { openCsvLauncher.launch(arrayOf("text/*", "application/csv", "application/vnd.ms-excel", "*/*")) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pick_csv_file_button")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(tr("Choose CSV / Text File", "CSV / ٹیکسٹ فائل منتخب کریں"))
            }

            OutlinedTextField(
                value = fallbackClass,
                onValueChange = { if (it.length <= 80) fallbackClass = it },
                label = { Text(tr("Default Class (if not in CSV)", "ڈیفالٹ کلاس (اگر CSV میں نہ ہو)")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = rawCsvText,
                onValueChange = { rawCsvText = it },
                label = { Text(tr("Or Paste List (Name, Roll, Class, Phone)", "یا لسٹ پیسٹ کریں (نام، رول، کلاس، فون)")) },
                placeholder = { Text("Ayaan Khan, 1, Class 5-A, 9876543210\nZoya Ali, 2, Class 5-A, 9876501234") },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("csv_paste_input")
            )

            if (parsedRows.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, ext.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = tr(
                                "Ready to import ${parsedRows.size} students (Preview):",
                                "${parsedRows.size} طلبہ درآمد کے لیے تیار ہیں (جھلک):"
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        parsedRows.take(6).forEach { row ->
                            Text(
                                text = "• #${row.rollNumber} ${row.name} — ${row.className}${if (row.parentContact.isNotBlank()) " (${row.parentContact})" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (parsedRows.size > 6) {
                            Text(
                                text = tr(
                                    "+ ${parsedRows.size - 6} more students",
                                    "+ ${parsedRows.size - 6} مزید طلبہ"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (parsedRows.isNotEmpty()) {
                        onImportStudents(parsedRows)
                        onDismiss()
                    }
                },
                enabled = parsedRows.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_csv_import_button")
            ) {
                Text(
                    text = if (parsedRows.isEmpty()) {
                        tr("Import Students", "طلبہ درآمد کریں")
                    } else {
                        tr("Import ${parsedRows.size} Students", "${parsedRows.size} طلبہ درآمد کریں")
                    }
                )
            }
        }
    }
}

private fun parseStudentCsvRows(rawText: String, fallbackClass: String): List<CsvStudentImportRow> {
    if (rawText.isBlank()) return emptyList()
    val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    if (lines.isEmpty()) return emptyList()

    val out = mutableListOf<CsvStudentImportRow>()
    lines.forEachIndexed { idx, line ->
        val cols = splitCsvLine(line)
        if (cols.isEmpty()) return@forEachIndexed
        // Skip header row automatically
        val firstLower = cols[0].lowercase()
        if (idx == 0 && (firstLower == "name" || firstLower == "student name" || firstLower == "roll" || firstLower == "roll no" || firstLower == "roll number")) {
            return@forEachIndexed
        }
        // Detect if first column is Roll Number (pure digits) and second column is Name
        val firstIsRoll = cols.size >= 2 && cols[0].matches(Regex("^\\d{1,5}$")) && cols[1].any { it.isLetter() }
        val name: String
        val roll: String
        val cls: String
        val phone: String
        if (firstIsRoll) {
            roll = cols[0]
            name = cols[1]
            cls = cols.getOrNull(2)?.ifBlank { fallbackClass } ?: fallbackClass
            phone = cols.getOrNull(3).orEmpty()
        } else {
            name = cols[0]
            roll = cols.getOrNull(1)?.ifBlank { (out.size + 1).toString() } ?: (out.size + 1).toString()
            cls = cols.getOrNull(2)?.ifBlank { fallbackClass } ?: fallbackClass
            phone = cols.getOrNull(3).orEmpty()
        }
        if (name.isNotBlank()) {
            out.add(
                CsvStudentImportRow(
                    name = name.take(100),
                    rollNumber = roll.take(30),
                    className = cls.take(80),
                    parentContact = phone.take(40)
                )
            )
        }
    }
    return out
}

private fun splitCsvLine(line: String): List<String> {
    val result = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    for (ch in line) {
        when {
            ch == '"' -> inQuotes = !inQuotes
            (ch == ',' || ch == '\t' || ch == ';') && !inQuotes -> {
                result.add(current.toString().trim())
                current.clear()
            }
            else -> current.append(ch)
        }
    }
    result.add(current.toString().trim())
    return result
}
