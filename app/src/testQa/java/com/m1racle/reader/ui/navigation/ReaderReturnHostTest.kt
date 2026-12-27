package com.m1racle.reader.ui.navigation

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.m1racle.reader.ui.epub.EpubQaHostActivity
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.test.core.app.ApplicationProvider
import com.m1racle.reader.ui.theme.M1racleReaderTheme
import androidx.compose.runtime.CompositionLocalProvider
import com.m1racle.reader.ui.material.LocalGlassCapability
import com.m1racle.reader.ui.material.GlassCapability
import android.app.Application
import android.app.AppOpsManager
import android.os.Environment
import android.os.Process
import android.os.storage.StorageManager
import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import androidx.compose.ui.platform.LocalView
import com.m1racle.reader.data.local.DocumentEntity
import kotlinx.coroutines.runBlocking
import java.io.File
import androidx.room.Room
import com.m1racle.reader.data.local.AppDatabase
import com.m1racle.reader.data.repository.DocumentRepository
import com.m1racle.reader.data.repository.SearchRepository
import com.m1racle.reader.data.settings.ReaderSettingsRepository
import com.m1racle.reader.data.settings.EpubReadingMode
import com.m1racle.reader.ui.viewer.components.ReaderTypography
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.StorageVolumeBuilder
import org.robolectric.shadows.ShadowEnvironment
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp", application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@ConscryptMode(ConscryptMode.Mode.OFF)
class ReaderReturnHostTest {
    @get:Rule val rule = createAndroidComposeRule<EpubQaHostActivity>()
    private lateinit var nav: NavHostController
    private lateinit var db: AppDatabase
    private lateinit var view: View
    private val store = ViewModelStore()
    @After fun close() {
        rule.runOnIdle { store.clear() }
        rule.waitForIdle()
        // DataStore outlives this navigation graph in a shared Robolectric process.
        runBlocking {
            ReaderSettingsRepository(rule.activity).updateEpubReadingMode(EpubReadingMode.Slide)
        }
        db.close()
    }
    private fun start(withEpub: Boolean = false) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        // Model a mounted shared volume with all-files access denied, as on a
        // fresh install. Robolectric does not create this framework volume.
        val sharedDirectory = ShadowEnvironment.addExternalDir(File(app.cacheDir, "shared-storage").absolutePath)
        shadowOf(app.getSystemService(StorageManager::class.java)).addStorageVolume(
            StorageVolumeBuilder("primary", sharedDirectory, "Shared storage",
                Process.myUserHandle(), Environment.MEDIA_MOUNTED)
                .setIsPrimary(true).setIsEmulated(true).build(),
        )
        shadowOf(app.getSystemService(AppOpsManager::class.java)).setMode(
            "android:manage_external_storage", Process.myUid(), app.packageName,
            AppOpsManager.MODE_IGNORED,
        )
        assertFalse("fresh install must not have all-files access", Environment.isExternalStorageManager())
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        val search = SearchRepository(db.searchIndexDao())
        val repository = DocumentRepository(app, db, db.documentDao(), db.pdfPrintPageAnchorDao(),
            db.textbookOutlineNodeDao(), search)
        if (withEpub) {
            val fixture = File("src/test/resources/fixtures/epub/sample-epub2.epub")
                .takeIf { it.isFile } ?: File("app/src/test/resources/fixtures/epub/sample-epub2.epub")
            assertTrue(fixture.isFile)
            runBlocking {
                db.documentDao().insertDocument(DocumentEntity("return-epub", "Return EPUB", fixture.toURI().toString(),
                    "application/epub+zip", fixture.length(), 1, 1, 0, 0, 0f, null, 0, "EPUB"))
            }
        }
        rule.setContent {
            view = LocalView.current
            nav = rememberNavController()
            M1racleReaderTheme {
                // Robolectric's native Skia lacks child-shader eval; device QA covers optics.
                CompositionLocalProvider(LocalGlassCapability provides GlassCapability.BLUR_ONLY,
                    LocalViewModelStoreOwner provides object : ViewModelStoreOwner { override val viewModelStore = store }) {
                M1racleReaderNavGraph(nav, repository, ReaderSettingsRepository(app), searchRepository = search)
                }
            }
        }
        rule.waitForIdle()
    }

    @Test fun loadedEpubReturnsToAStationaryHomeWhileNativeStatusBarReappears() {
        start(withEpub = true)
        val height = (32 * rule.density.density).toInt()
        fun statusInset(visibleHeight: Int) {
            view.dispatchApplyWindowInsets(WindowInsets.Builder()
                .setInsets(WindowInsets.Type.statusBars(), Insets.of(0, visibleHeight, 0, 0))
                .setInsetsIgnoringVisibility(WindowInsets.Type.statusBars(), Insets.of(0, height, 0, 0))
                .setVisible(WindowInsets.Type.statusBars(), visibleHeight > 0).build())
        }
        rule.runOnIdle { statusInset(height); nav.navigate(Routes.epubViewer("return-epub")) }
        rule.waitUntil(15_000) { rule.onAllNodesWithTag("epub-pager").fetchSemanticsNodes().isNotEmpty() }
        rule.waitForIdle()
        rule.onNodeWithTag("epub-reading-area").assertIsDisplayed()
        rule.runOnIdle { statusInset(0) }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.runOnIdle { assertTrue(nav.popBackStack()) }
        var homeFrames = 0
        repeat(20) { frame ->
            rule.runOnIdle { statusInset(if (frame < 4) 0 else if (frame < 8) height / 2 else height) }
            rule.mainClock.advanceTimeByFrame()
            val header = rule.onAllNodesWithTag("home-header").fetchSemanticsNodes().singleOrNull()
            if (header != null) {
                homeFrames++
                assertEquals("home jumped during EPUB exit at frame $frame", height.toFloat(), header.boundsInRoot.top, 0f)
            }
            // AnimatedContent may still compose the outgoing destination in its
            // first bookkeeping frame. The dock's visibility is the handoff:
            // it must never coexist with the loaded outgoing reader.
            if (rule.onAllNodesWithTag("dock-import").fetchSemanticsNodes().isNotEmpty()) {
                rule.onNodeWithTag("epub-pager").assertDoesNotExist()
            }
        }
        assertTrue("must observe the actual home return", homeFrames > 0)
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithTag("dock-import").assertIsDisplayed()
    }

    @Test fun markdownAndPackageScrollWithoutPagingAndKeepEditingScopedToStandaloneFiles() {
        start()
        for ((name, kind) in listOf("notes.md" to "MARKDOWN", "book.txt" to "MARKDOWN", "chapter.md" to "MARKDOWN_PACKAGE")) {
            // Packages pass their extracted Markdown entry to this same viewer.
            val file = File(rule.activity.cacheDir, name)
            file.writeText("# Opening\n\n" + (1..120).joinToString("\n\n") { "Paragraph $it" })
            runBlocking {
                db.documentDao().insertDocument(DocumentEntity(name, name, file.toURI().toString(),
                    if (name.endsWith(".txt")) "text/plain" else "text/markdown",
                    file.length(), 1, 1, 0, 0, 0f, null, 0, kind))
            }
            rule.runOnIdle { nav.navigate(Routes.viewer(name)) }
            val txt = name.endsWith(".txt")
            val tag = if (txt) "text-pager" else "text-continuous"
            rule.waitUntil(15_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
            val body = rule.onNodeWithTag(tag)
            if (txt) body.performTouchInput { click(center) }
            rule.onNodeWithTag("epub-menu-tab-toc").assertIsDisplayed()
            rule.onNodeWithTag("epub-menu-tab-settings").assertIsDisplayed()
            val edit = rule.onNodeWithContentDescription("编辑正文")
            if (kind == "MARKDOWN") edit.assertIsDisplayed() else edit.assertDoesNotExist()
            if (txt) {
                body.performTouchInput { swipeLeft() }
                rule.waitForIdle()
                rule.onNodeWithTag("epub-menu-tab-settings").assertDoesNotExist()
                body.performTouchInput { swipeRight() }
                rule.waitForIdle()
                rule.onNodeWithText("Paragraph 1").assertIsDisplayed()
            } else {
                rule.onNodeWithTag("text-pager").assertDoesNotExist()
                rule.onNodeWithTag("epub-menu-tab-settings").performClick()
                rule.onNodeWithTag("epub-font-family").assertIsDisplayed()
                rule.onNodeWithTag("epub-reading-mode").assertDoesNotExist()
                rule.onNodeWithText("左右翻页").assertDoesNotExist()
                rule.onNodeWithTag("epub-menu-dismiss-area").performTouchInput { click(percentOffset(.02f, .9f)) }
                rule.waitForIdle()
                body.performTouchInput { swipeLeft() }
                rule.onNodeWithText("Paragraph 1").assertIsDisplayed()
                body.performTouchInput { swipeUp() }
                rule.waitForIdle()
                rule.onNodeWithText("Paragraph 1").assertIsNotDisplayed()
                body.performScrollToIndex(120)
                rule.onNodeWithText("Paragraph 120").assertIsDisplayed()
            }
            rule.runOnIdle { assertTrue(nav.popBackStack()) }
            rule.waitForIdle()
        }
    }

    @Test fun textSettingsChangeDirectionSaveItAndReturnToTheSameParagraph() {
        start()
        val name = "directions.txt"
        val file = File(rule.activity.cacheDir, name)
        file.writeText((1..240).joinToString("\n\n") { "Paragraph $it" })
        runBlocking {
            db.documentDao().insertDocument(DocumentEntity(name, name, file.toURI().toString(),
                "text/plain", file.length(), 1, 1, 0, 0, 0f, null, 0, "MARKDOWN"))
        }
        fun awaitMode(tag: String) = rule.waitUntil(15_000) {
            rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
        // The scrolling list also paints preceding lines *behind* the controls.
        // Compare the actual paragraph and its exact y at the paper reading line.
        val bodyTop = with(rule.density) {
            (ReaderTypography.topBarHeight + ReaderTypography.contentTopGap).roundToPx()
        }
        fun readingLine(): Pair<Int, Float> {
            val node = rule.onAllNodes(hasText("Paragraph ", substring = true))
                .fetchSemanticsNodes().filter { it.boundsInRoot.bottom > bodyTop }
                .minBy { it.boundsInRoot.top }
            val number = node.config[androidx.compose.ui.semantics.SemanticsProperties.Text]
                .first().text.substringAfter("Paragraph ").trim().toInt()
            return number to node.positionInRoot.y
        }
        rule.runOnIdle { nav.navigate(Routes.viewer(name)) }
        awaitMode("text-pager")
        val pager = rule.onNodeWithTag("text-pager")
        pager.performTouchInput { swipeLeft() }
        rule.waitForIdle()
        val secondPage = readingLine()
        assertTrue(secondPage.first > 1)
        pager.performTouchInput { click(center) }
        rule.onNodeWithTag("epub-menu-tab-settings").performClick()
        rule.onNodeWithText("卷页效果").assertDoesNotExist()
        rule.onNodeWithText("左右翻页").assertIsDisplayed().assertIsSelected()
        rule.onNodeWithText("上下滚动").assertIsDisplayed().performTouchInput { click(center) }
        awaitMode("text-continuous")
        rule.onNodeWithText("上下滚动").assertIsSelected()
        pager.assertDoesNotExist()
        assertEquals(secondPage, readingLine())
        rule.onNodeWithTag("epub-menu-dismiss-area").performTouchInput { click(percentOffset(.02f, .9f)) }
        val scroll = rule.onNodeWithTag("text-continuous")
        scroll.performTouchInput { swipeUp() }
        rule.waitForIdle()
        val reached = readingLine()
        assertTrue(reached.first > secondPage.first)
        scroll.performTouchInput { swipeLeft() }
        rule.waitForIdle()
        assertEquals(reached, readingLine())
        rule.runOnIdle { assertTrue(nav.popBackStack()) }
        rule.waitForIdle()
        rule.runOnIdle { nav.navigate(Routes.viewer(name)) }
        awaitMode("text-continuous")
        rule.waitForIdle()
        assertEquals(reached, readingLine())
        scroll.performTouchInput { click(center) }
        rule.onNodeWithTag("epub-menu-tab-settings").performClick()
        rule.onNodeWithText("左右翻页").performTouchInput { click(center) }
        awaitMode("text-pager")
        rule.onNodeWithText("左右翻页").assertIsSelected()
        scroll.assertDoesNotExist()
        assertEquals(reached, readingLine())
    }

    @Test fun closingAnyReaderNeverLeavesOutgoingReaderBehindNewDock() {
        start()
        for (route in listOf(Routes.viewer("absent"), Routes.pdfViewer("absent"), Routes.epubViewer("absent"))) {
            rule.runOnIdle { nav.navigate(route) }
            rule.waitForIdle()
            rule.onNodeWithTag("dock-import").assertDoesNotExist()
            rule.mainClock.autoAdvance = false
            rule.runOnIdle { assertTrue(nav.popBackStack()) }
            repeat(20) {
                rule.mainClock.advanceTimeByFrame()
                if (rule.onAllNodesWithTag("dock-import").fetchSemanticsNodes().isNotEmpty()) rule.runOnIdle {
                    assertTrue("outgoing reader must be disposed when hub dock appears",
                        nav.visibleEntries.value.none { it.destination.route in listOf(Routes.VIEWER, Routes.PDF_VIEWER, Routes.EPUB_VIEWER) })
                }
            }
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            rule.onNodeWithTag("dock-import").assertIsDisplayed()
        }
    }

    @Test fun settingsOpensDocumentToolsAndRejectsCancelledWorkbenchRoute() {
        start()
        rule.runOnIdle { nav.navigate(Routes.SETTINGS) }
        rule.waitForIdle()
        rule.onNodeWithText("液态玻璃工作台").assertDoesNotExist()
        rule.runOnIdle {
            assertThrows(IllegalArgumentException::class.java) { nav.navigate("settings/glass-workbench") }
        }
        rule.onNodeWithText("文件与 PDF 工具").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(Routes.DOCUMENT_TOOLS, nav.currentDestination?.route)
        rule.onNodeWithText("生成 PDF").assertDoesNotExist()
        rule.onNodeWithText("创建 PDF").performScrollTo().performClick()
        rule.onNodeWithText("生成 PDF").assertIsDisplayed().assertIsEnabled()
        rule.onNodeWithText("取消").performClick()
        rule.onNodeWithText("生成 PDF").assertDoesNotExist()
        rule.onNodeWithText("选择 PDF").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("dock-import").assertDoesNotExist()
        rule.runOnIdle { nav.popBackStack() }
        rule.waitForIdle()
        assertEquals(Routes.SETTINGS, nav.currentDestination?.route)
        rule.onNodeWithTag("dock-import").assertIsDisplayed()
    }
}
