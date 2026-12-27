package com.m1racle.reader.ui.epub

import com.m1racle.reader.ui.components.ReaderMarginChoices
import com.m1racle.reader.ui.components.ReaderSizeChoices
import com.m1racle.reader.ui.components.SettingSectionLabel
import androidx.compose.foundation.shape.CircleShape
import com.m1racle.reader.ui.theme.M1racleReaderTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.m1racle.reader.data.settings.ContentPaddingLevel
import com.m1racle.reader.R
import com.m1racle.reader.data.settings.EpubReadingMode
import com.m1racle.reader.data.settings.ReaderSettings
import com.m1racle.reader.ui.components.PillSegmentedControl

/** Reader-specific compact card, grounded in the supplied reference's visual hierarchy. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EpubReadingSettings(
    settings: ReaderSettings,
    onFontScale: (Float) -> Unit,
    onLineHeightScale: (Float) -> Unit,
    onPaddingLevel: (ContentPaddingLevel) -> Unit,
    onReset: () -> Unit,
    onFontFamily: (com.m1racle.reader.data.settings.EpubFontFamily) -> Unit = {},
    allowCurl: Boolean = true,
    fontLibrary: @Composable () -> Unit = {},
    onReadingMode: ((EpubReadingMode) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val mode = settings.epubReadingMode
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        if (onReadingMode != null) {
            SettingSectionLabel(stringResource(R.string.pdf_reading_mode_open))
            PillSegmentedControl(
                labels = listOf(stringResource(R.string.pdf_reading_mode_horizontal),
                    stringResource(R.string.pdf_reading_mode_continuous)),
                selectedIndex = if (mode.isPaged) 0 else 1,
                onSelect = { option ->
                    val paged = option == 0
                    if (paged != mode.isPaged) {
                        onReadingMode(if (paged) EpubReadingMode.Slide else EpubReadingMode.Continuous)
                    }
                },
                stretch = true, modifier = Modifier.fillMaxWidth().testTag("epub-reading-mode"),
            )
            Spacer(Modifier.height(12.dp))
        }
        SettingSectionLabel("字体")
        PillSegmentedControl(
            labels = listOf("默认", "宋体", "系统"),
            selectedIndex = if (settings.importedFontId == null) settings.epubFontFamily.ordinal else -1,
            onSelect = { onFontFamily(com.m1racle.reader.data.settings.EpubFontFamily.entries[it]) },
            stretch = true, modifier = Modifier.fillMaxWidth().testTag("epub-font-family"),
        )
        fontLibrary()
        Spacer(Modifier.height(12.dp))
        ReaderSizeChoices(settings.fontScale, onFontScale, "epub-font")
        Spacer(Modifier.height(12.dp))
        var linePreview by remember(settings.lineHeightScale) { mutableFloatStateOf(settings.lineHeightScale) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SettingSectionLabel(stringResource(R.string.reader_settings_line_height))
            Text("%.2f".format(linePreview), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
        }
        Slider(value = linePreview, onValueChange = { linePreview = it },
            onValueChangeFinished = { onLineHeightScale(linePreview) },
            valueRange = ReaderSettings.MIN_LINE_HEIGHT_SCALE..ReaderSettings.MAX_LINE_HEIGHT_SCALE,
            modifier = Modifier.fillMaxWidth().testTag("epub-line-slider"),
            colors = SliderDefaults.colors(activeTrackColor = M1racleReaderTheme.extra.link),
            thumb = { Box(Modifier.size(18.dp).background(M1racleReaderTheme.extra.link, CircleShape)) },
            track = { state ->
                SliderDefaults.Track(sliderState = state, modifier = Modifier.height(4.dp),
                    colors = SliderDefaults.colors(activeTrackColor = M1racleReaderTheme.extra.link,
                        inactiveTrackColor = scheme.outlineVariant), drawStopIndicator = null)
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("紧凑", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            Text("宽松", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        ReaderMarginChoices(settings.contentPaddingLevel, onPaddingLevel, "epub-margin")
        if (onReadingMode != null && allowCurl && mode.isPaged) {
            val curl = mode == EpubReadingMode.Curl
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(curl, role = Role.Switch) {
                    onReadingMode(if (it) EpubReadingMode.Curl else EpubReadingMode.Slide)
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("卷页效果", style = MaterialTheme.typography.labelLarge)
                Switch(checked = curl, onCheckedChange = null)
            }
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = onReset, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.reader_settings_reset), color = M1racleReaderTheme.extra.link)
        }
    }
}
