package com.m1racle.reader.ui.documents

import com.m1racle.reader.data.local.DocumentEntity
import com.m1racle.reader.ui.home.resolveDocumentCardTitles
import androidx.compose.ui.res.stringResource
import com.m1racle.reader.R
import androidx.compose.runtime.saveable.rememberSaveable
import com.m1racle.reader.ui.theme.M1racleReaderTheme
import com.m1racle.reader.ui.material.GlassAlertDialog
import com.m1racle.reader.ui.components.ReaderOutlinedTextField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.m1racle.reader.ui.home.LocalDocumentOperations
import com.m1racle.reader.ui.home.documentLocation

@Composable
fun ReaderDocumentDialog(id: String, onDismiss: () -> Unit) {
    val operations = LocalDocumentOperations.current ?: return
    val document by remember(operations, id) { operations.document(id) }.collectAsState(initial = null)
    val doc = document ?: return
    var renaming by remember { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(doc.mimeType ?: "application/octet-stream")) { uri ->
        if (uri != null) operations.export(id, uri)
    }
    if (renaming) {
        RenameDocumentDialog(doc.displayName, onDismiss = { renaming = false }) { name ->
            operations.rename(id, name) { renaming = false }
        }
    } else {
        DocumentInformationDialog(doc, onDismiss) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { renaming = true }) { Text("重命名") }
                TextButton(onClick = { export.launch(doc.displayName) }) { Text("导出完整文件") }
            }
        }
    }
}

@Composable
internal fun DocumentInformationDialog(
    document: DocumentEntity,
    onDismiss: () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    val titles = resolveDocumentCardTitles(document)
    val context = LocalContext.current
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_document_information)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SelectionContainer {
                        Text(document.displayName.ifBlank { titles.displayTitle },
                            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(listOfNotNull(titles.typeLabel, document.fileSize?.let {
                        android.text.format.Formatter.formatShortFileSize(context, it)
                    }).joinToString("  "), style = MaterialTheme.typography.bodySmall)
                }
                FileLocation("本地副本", document.uri)
                document.sourceUri?.takeIf { it != document.uri }?.let { FileLocation("原文件位置", it) }
                actions()
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_close_information)) }
        },
    )
}

@Composable
private fun FileLocation(label: String, uri: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = M1racleReaderTheme.extra.link)
        SelectionContainer { Text(documentLocation(uri)) }
    }
}

@Composable
internal fun RenameDocumentDialog(initialName: String, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("重命名") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReaderOutlinedTextField(name, { name = it }, singleLine = true, label = { Text("文档名称") })
                Text("保留阅读位置和批注，原文件名称不变。", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = { onRename(name) }, enabled = name.isNotBlank()) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
