package com.m1racle.reader.ui.home

import com.m1racle.reader.ui.documents.DocumentInformationDialog
import com.m1racle.reader.ui.documents.RenameDocumentDialog
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.draw.drawBehind
import com.m1racle.reader.design.RadixColors
import com.m1racle.reader.image.DocumentCover
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.m1racle.reader.R
import com.m1racle.reader.data.local.DocumentEntity
import com.m1racle.reader.ui.material.GlassAlertDialog
import com.m1racle.reader.ui.theme.M1racleReaderTheme

/**
 * Light reading-entry row: icon, filename, metadata.
 * Not a card. GlassPolicy forbids glass on list / file items.
 * Long-press and the action button open the same solid removal menu.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DocumentListRow(
    document: DocumentEntity,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    var menuExpanded by rememberSaveable(document.id) { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val titles = remember(
        document.id, document.title, document.displayName, document.uri, document.isPdf,
        document.isMarkdownPackage,
    ) { resolveDocumentCardTitles(document) }
    val metadata = remember(
        document.id, document.readingProgress, document.isPdf,
        document.pageCount, document.lastScrollIndex,
    ) { formatListMetadata(document) }
    val spokenText = remember(titles.displayTitle, titles.typeLabel, metadata) {
        listOf(titles.displayTitle, titles.typeLabel, metadata).joinToString(", ")
    }
    val rowModifier = if (onDelete != null) {
        Modifier.combinedClickable(
            onClick = onOpen,
            onLongClick = { menuExpanded = true },
        )
    } else {
        Modifier.clickable(onClick = onOpen)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(rowModifier)
                .semantics { contentDescription = spokenText }
                .padding(start = 16.dp, end = if (onDelete != null) 4.dp else 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookThumbnail(document, large = false)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titles.displayTitle,
                    style = M1racleReaderTheme.typography.title.copy(fontSize = 14.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${titles.typeLabel}  $metadata",
                    style = M1racleReaderTheme.typography.caption,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onDelete != null) {
                Box {
                    DocumentActionsButton(onClick = { menuExpanded = true })
                    DocumentActionsMenu(document, menuExpanded, { menuExpanded = false }, onDelete)
                }
            }
        }
    }
}

/** A single portrait aspect ratio keeps real covers and file placeholders aligned. */
@Composable
internal fun BookThumbnail(document: DocumentEntity, large: Boolean) {
    val accent = when {
        document.isPdf -> RadixColors.Blue11
        document.isEpub -> RadixColors.Green11
        else -> RadixColors.Amber11
    }
    val scheme = MaterialTheme.colorScheme
    val base = lerp(scheme.surface, accent, .14f)
    val ink = lerp(scheme.onSurface, accent, .55f)
    val size = if (large) Modifier.size(81.dp, 108.dp) else Modifier.size(42.dp, 56.dp)
    Box(size.clip(RoundedCornerShape(if (large) 9.dp else 6.dp)).background(base),
        contentAlignment = Alignment.Center) {
        DocumentCover(document, Modifier.matchParentSize()) {
            if (large) {
                Box(Modifier.matchParentSize().drawBehind {
                    val w = this.size.width
                    val h = this.size.height
                    drawCircle(lerp(RadixColors.White, base, .15f), w * .14f, Offset(w * .67f, h * .29f))
                    val ridge = Path().apply {
                        moveTo(0f, h * .65f)
                        cubicTo(w * .32f, h * .64f, w * .56f, h * .39f, w, h * .47f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(ridge, lerp(base, accent, .45f))
                    val hill = Path().apply {
                        moveTo(0f, h * .48f)
                        cubicTo(w * .34f, h * .51f, w * .58f, h * .79f, w, h * .78f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(hill, lerp(ink, accent, .34f))
                })
            } else {
                val icon = when {
                    document.isPdf -> Icons.Outlined.PictureAsPdf
                    document.isEpub -> Icons.AutoMirrored.Outlined.MenuBook
                    else -> Icons.Outlined.Description
                }
                Icon(icon, null, tint = ink, modifier = Modifier.size(21.dp))
            }
        }
    }
}

internal fun formatListMetadata(document: DocumentEntity): String =
    readingPositionLine(document)

/** The platform menu positions itself below/above its actual action-button anchor. */
@Composable
internal fun DocumentActionsMenu(
    document: DocumentEntity,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
) {
    var confirmRemoval by rememberSaveable(document.id) { mutableStateOf(false) }
    var showInformation by rememberSaveable(document.id) { mutableStateOf(false) }
    var renaming by rememberSaveable(document.id) { mutableStateOf(false) }
    val operations = LocalDocumentOperations.current
    val editor = com.m1racle.reader.ui.documents.LocalDocumentEditor.current
    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument(
            if (document.type == com.m1racle.reader.data.local.DocumentType.MARKDOWN_PACKAGE) "application/zip"
            else document.mimeType ?: "application/octet-stream"),
    ) { uri -> if (uri != null) operations?.export(document.id, uri) }
    val fullName = document.displayName.ifBlank { resolveDocumentCardTitles(document).displayTitle }
    if (showInformation) DocumentInformationDialog(document, onDismiss = { showInformation = false })
    if (renaming) {
        RenameDocumentDialog(document.displayName, onDismiss = { renaming = false }) { name ->
            operations?.rename(document.id, name) { renaming = false }
        }
    }
    if (confirmRemoval) {
        GlassAlertDialog(
            onDismissRequest = { confirmRemoval = false },
            title = { Text(stringResource(R.string.home_remove_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SelectionContainer { Text(fullName) }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.home_remove_warning))
                }
            },
            confirmButton = { TextButton(onClick = { confirmRemoval = false; onDelete() }) {
                Text(stringResource(R.string.home_remove_confirm), color = MaterialTheme.colorScheme.error)
            } },
            dismissButton = { TextButton(onClick = { confirmRemoval = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    val scheme = MaterialTheme.colorScheme

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = DpOffset(0.dp, 4.dp),
        modifier = Modifier.widthIn(min = 224.dp, max = 280.dp),
        shape = RoundedCornerShape(16.dp),
        containerColor = scheme.surfaceContainerHigh.copy(alpha = 1f),
        tonalElevation = 0.dp,
        shadowElevation = M1racleReaderTheme.elevation.overlay,
    ) {
        if (editor != null && document.type == com.m1racle.reader.data.local.DocumentType.MARKDOWN) {
            DropdownMenuItem(text = { DocumentMenuLabel("编辑正文") },
                leadingIcon = { Icon(Icons.Outlined.Edit, null, Modifier.size(20.dp)) },
                onClick = { onDismissRequest(); editor(document.id) })
        }
        if (operations != null) {
            DropdownMenuItem(text = { DocumentMenuLabel("重命名") },
                leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null, Modifier.size(20.dp)) },
                onClick = { onDismissRequest(); renaming = true })
            DropdownMenuItem(text = { DocumentMenuLabel("导出文件") },
                leadingIcon = { Icon(Icons.Outlined.FileDownload, null, Modifier.size(20.dp)) }, onClick = {
                onDismissRequest()
                val name = if (document.type == com.m1racle.reader.data.local.DocumentType.MARKDOWN_PACKAGE &&
                    !document.displayName.endsWith(".zip", ignoreCase = true)) "${document.displayName}.zip" else document.displayName
                exportLauncher.launch(name)
            })
        }
        DropdownMenuItem(
            text = { DocumentMenuLabel(stringResource(R.string.home_document_information)) },
            leadingIcon = { Icon(Icons.Outlined.Info, null, Modifier.size(20.dp)) },
            onClick = { onDismissRequest(); showInformation = true },
        )
        HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            thickness = M1racleReaderTheme.hairline,
            color = scheme.outlineVariant.copy(alpha = 0.5f))
        DropdownMenuItem(
            text = { DocumentMenuLabel(stringResource(R.string.home_remove_title)) },
            leadingIcon = { Icon(Icons.Outlined.RemoveCircleOutline, null, Modifier.size(20.dp)) },
            colors = MenuDefaults.itemColors(textColor = scheme.error, leadingIconColor = scheme.error),
            onClick = { onDismissRequest(); confirmRemoval = true },
        )
    }
}

@Composable
internal fun DocumentActionsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Default.MoreVert, stringResource(R.string.home_document_actions),
            tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun DocumentMenuLabel(label: String) {
    Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Normal)
}
