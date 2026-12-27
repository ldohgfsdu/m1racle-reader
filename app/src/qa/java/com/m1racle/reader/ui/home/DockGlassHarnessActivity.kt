package com.m1racle.reader.ui.home

import android.os.Bundle
import android.content.Intent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.m1racle.reader.data.local.DocumentEntity
import com.m1racle.reader.ui.hub.GlassDock
import com.m1racle.reader.ui.hub.HubDestination
import com.m1racle.reader.ui.hub.HubDockMotionProvider
import com.m1racle.reader.ui.material.GlassBackdropHost
import com.m1racle.reader.ui.material.GlassBackdropSource
import com.m1racle.reader.ui.material.LocalGlassBackdropHost
import com.m1racle.reader.ui.material.QaGlass
import com.m1racle.reader.ui.material.QaGlassSelection
import com.m1racle.reader.ui.theme.M1racleReaderTheme

/** QA-only hardware optical and full-home viewport fixture; never writes a database. */
class DockGlassHarnessActivity : ComponentActivity() {
    private var previousSelection: QaGlassSelection? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dark = intent.getBooleanExtra("dark", false)
        val pattern = intent.getBooleanExtra("pattern", false)
        val covers = intent.getBooleanExtra("covers", false)
        val compareBlur = intent.getBooleanExtra("compareBlur", false)
        if (compareBlur) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            previousSelection = QaGlass.selection
            QaGlass.selection = QaGlassSelection(fourDpDockComparison = intent.getBooleanExtra("fourDp", false))
        }
        setContent {
            M1racleReaderTheme(darkTheme = dark) {
                val background = MaterialTheme.colorScheme.background
                val page = rememberLayerBackdrop(onDraw = {
                    drawRect(background)
                    drawContent()
                })
                var selected by remember { mutableStateOf(HubDestination.HOME) }
                val documents = remember {
                    (1..40).map { index ->
                        DocumentEntity(
                            id = "qa-dock-$index", displayName = "Glass document $index.pdf",
                            uri = "qa://dock/$index", mimeType = "application/pdf",
                            fileSize = 1L, lastOpenedAt = 1L, createdAt = 1L,
                            lastScrollIndex = 0, lastScrollOffset = 0, readingProgress = 0f,
                            title = null, headingCount = 0, documentType = "PDF",
                        )
                    }
                }
                CompositionLocalProvider(LocalGlassBackdropHost provides GlassBackdropHost(page, page)) {
                    Box(Modifier.fillMaxSize()) {
                        GlassBackdropSource(page, Modifier.fillMaxSize()) {
                            if (covers) {
                                // Fixed typography and color boundaries make both captures comparable.
                                Box(Modifier.fillMaxSize().background(background)) {
                                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(176.dp)) {
                                        for ((title, color) in listOf("山野图志" to Color(0xFF375F4B),
                                            "潮汐手记" to Color(0xFF365778), "建筑与光" to Color(0xFFA7482A))) {
                                            Column(Modifier.weight(1f).fillMaxSize().background(color)
                                                .padding(start = 10.dp, end = 10.dp, bottom = 48.dp),
                                                verticalArrangement = Arrangement.Bottom) {
                                                Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge)
                                            }
                                        }
                                    }
                                }
                            } else if (pattern) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val colors = listOf(Color(0xFF168BFF), Color(0xFFFF795C), Color(0xFF37C39A))
                                    val cell = 24f * density
                                    for (row in 0..(size.height / cell).toInt()) {
                                        for (column in 0..(size.width / cell).toInt()) {
                                            drawRect(colors[(row + column) % colors.size],
                                                Offset(column * cell, row * cell), Size(cell, cell))
                                        }
                                    }
                                }
                            } else {
                                HomeContent(HomeUiState(documents = documents, ready = true), false,
                                    onImport = {}, onOpenSearch = {}, onOpen = {}, onDelete = {})
                            }
                        }
                        HubDockMotionProvider(selected) {
                            GlassDock(onSelect = { selected = it }, onImportDocument = {})
                        }
                        if (compareBlur) {
                            Button(
                                onClick = {
                                    val current = QaGlass.selection
                                    QaGlass.selection = current.copy(fourDpDockComparison = !current.fourDpDockComparison)
                                },
                                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
                            ) { Text(if (QaGlass.selection.fourDpDockComparison) "4 dp · 切换" else "8 dp · 切换") }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (previousSelection != null && intent.hasExtra("fourDp")) {
            QaGlass.selection = QaGlass.selection.copy(fourDpDockComparison = intent.getBooleanExtra("fourDp", false))
        }
    }

    override fun onDestroy() {
        previousSelection?.let { QaGlass.selection = it }
        super.onDestroy()
    }
}
