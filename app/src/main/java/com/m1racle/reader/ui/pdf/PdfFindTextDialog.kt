package com.m1racle.reader.ui.pdf

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.m1racle.reader.R
import com.m1racle.reader.pdf.PdfSearchResult
import com.m1racle.reader.ui.components.ReaderOutlinedTextField
import com.m1racle.reader.ui.material.GlassAlertDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
internal fun PdfFindTextDialog(
    find: suspend (String) -> PdfSearchResult,
    onPageSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val term = query.trim()
    var result by remember(term) { mutableStateOf<PdfSearchResult?>(null) }
    var failed by remember(term) { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(term) {
        if (term.isEmpty()) return@LaunchedEffect
        delay(300)
        try {
            result = find(term)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pdf_find_text)) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.pdf_find_close)) }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ReaderOutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    placeholder = { Text(stringResource(R.string.pdf_find_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                )
                when (val found = result) {
                    PdfSearchResult.NoText -> Text(stringResource(R.string.pdf_find_no_text))
                    PdfSearchResult.ExtractionDenied -> Text(stringResource(R.string.pdf_find_denied))
                    is PdfSearchResult.Matches -> {
                        if (found.pages.isEmpty()) {
                            Text(stringResource(R.string.pdf_find_empty))
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                                items(found.pages, key = { it.pageIndex }) { hit ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onPageSelected(hit.pageIndex) }
                                            .heightIn(min = 48.dp)
                                            .padding(vertical = 8.dp),
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            stringResource(R.string.pdf_find_page, hit.pageIndex + 1),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                        Text(
                                            text = buildAnnotatedString {
                                                append(hit.excerpt.substring(0, hit.matchStart))
                                                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                                                    append(hit.excerpt.substring(hit.matchStart, hit.matchEnd))
                                                }
                                                append(hit.excerpt.substring(hit.matchEnd))
                                            },
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    null -> if (failed) {
                        Text(stringResource(R.string.pdf_find_failed))
                    } else if (term.isNotEmpty()) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else Unit
                }
            }
        },
    )
}
