package com.m1racle.reader.ui.documents

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.NoteAdd
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.FolderOpen
import com.m1racle.reader.ui.home.HomeDesignTokens
import com.m1racle.reader.ui.hub.HubDetailHeader
import com.m1racle.reader.ui.hub.HubActionRow
import com.m1racle.reader.ui.hub.HubSectionTitle
import com.m1racle.reader.ui.hub.HubSection
import com.m1racle.reader.ui.hub.hubListItem
import com.m1racle.reader.ui.hub.hubPageWidth
import com.m1racle.reader.ui.components.ReaderOutlinedTextField
import com.m1racle.reader.ui.theme.M1racleReaderTheme
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.m1racle.reader.data.local.DocumentEntity
import com.m1racle.reader.data.repository.DocumentRepository
import com.m1racle.reader.data.repository.ImportResult
import com.m1racle.reader.documents.DocumentTools
import com.m1racle.reader.documents.DocumentOutputSave
import com.m1racle.reader.documents.DocumentDiscovery
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DocumentToolsViewModel(application: Application, private val repository: DocumentRepository) : AndroidViewModel(application) {
    var busy by mutableStateOf(false); private set
    var output by mutableStateOf<File?>(null); private set
    var message by mutableStateOf<String?>(null); private set
    var discovered by mutableStateOf<List<File>>(emptyList()); private set
    private var job: Job? = null
    private var activeSave: DocumentOutputSave? = null
    var cancelling by mutableStateOf(false); private set
    private val opened = Channel<DocumentEntity>(Channel.BUFFERED)
    val documents = opened.receiveAsFlow()
    private val tools = DocumentTools(application)
    private fun task(block: suspend () -> Unit) {
        if (busy) return
        busy = true; cancelling = false; message = null
        job = viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) {
                val saving = activeSave
                if (saving != null && !saving.committed)
                    withContext(NonCancellable + Dispatchers.IO) { saving.discardUncommitted() }
                if (activeSave?.committed == true) savedOutput()
                else message = if (activeSave?.partialOutputRemains == true)
                    "已停止保存，部分文件未能删除，请在保存位置删除" else "已取消"
                throw e
            }
            catch (e: Exception) {
                message = if (activeSave?.partialOutputRemains == true)
                    "保存失败，部分文件未能删除，请在保存位置删除；可重新保存" else e.message ?: "操作失败"
            }
            finally { activeSave = null; cancelling = false; busy = false }
        }
    }
    fun cancel() {
        if (!busy || cancelling || activeSave?.committed == true) return
        cancelling = true; message = "正在取消…"; job?.cancel()
    }
    fun create(text: String, pages: Int) = task { replace(tools.createPdf(text, pages)); message = "PDF已生成，请保存" }
    fun merge(uris: List<Uri>) = task { replace(tools.merge(uris)); message = "合并完成，请保存" }
    fun encrypt(uri: Uri, password: String) = task { replace(tools.encrypt(uri, password)); message = "加密完成，请保存" }
    fun convert(uri: Uri) = task { replace(tools.toMarkdown(uri)); message = "已提取文字，请保存；复杂版式不保留" }
    private fun replace(file: File) { output?.delete(); output = file }
    private fun savedOutput() { output?.delete(); output = null; message = "已保存并核验" }
    fun save(uri: Uri) = task {
        val file = output ?: error("尚未生成文件")
        check(uri != Uri.fromFile(file)) { "请选择新的保存位置" }
        val resolver = getApplication<Application>().contentResolver
        val save = DocumentOutputSave(openSource = { file.inputStream() },
            openOutput = { resolver.openOutputStream(uri, "wt") },
            openVerification = { resolver.openInputStream(uri) },
            deleteDestination = {
                if (uri.scheme == "file") uri.path?.let { File(it).delete() } == true
                else DocumentsContract.deleteDocument(resolver, uri)
            })
        activeSave = save
        withContext(Dispatchers.IO) {
            save.write()
        }
        savedOutput()
    }
    fun scan() = task {
        check(Environment.isExternalStorageManager()) { "请先授予所有文件访问权限" }
        discovered = DocumentDiscovery.scan(Environment.getExternalStorageDirectory())
        message = "发现 ${discovered.size} 份文档，点击导入阅读"
    }
    fun open(file: File) = task {
        when (val imported = repository.importDocument(Uri.fromFile(file))) {
            is ImportResult.Success -> opened.send(imported.document)
            else -> error("无法导入此文档")
        }
    }
    override fun onCleared() {
        val retained = output
        super.onCleared()
        val running = job
        if (running != null && !running.isCompleted) running.invokeOnCompletion { retained?.delete() }
        else retained?.delete()
    }
    class Factory(private val app: Application, private val repository: DocumentRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = DocumentToolsViewModel(app, repository) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentToolsScreen(repository: DocumentRepository, onBack: () -> Unit, onOpen: (DocumentEntity) -> Unit) {
    val context = LocalContext.current
    val model: DocumentToolsViewModel = viewModel(factory = DocumentToolsViewModel.Factory(context.applicationContext as Application, repository))
    var text by rememberSaveable { mutableStateOf("") }
    var pages by rememberSaveable { mutableStateOf("1") }
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var password by remember { mutableStateOf("") }
    val choose = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { selected = it.map(Uri::toString) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(if (model.output?.extension == "md") "text/markdown" else "application/pdf")) { it?.let(model::save) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (Environment.isExternalStorageManager()) model.scan()
    }
    LaunchedEffect(model) { model.documents.collect(onOpen) }
    LaunchedEffect(model) {
        if (Environment.isExternalStorageManager() && model.discovered.isEmpty()) model.scan()
    }
    var creating by rememberSaveable { mutableStateOf(false) }
    var encrypting by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    if (creating) {
        val count = pages.toIntOrNull() ?: 0
        PdfToolForm("创建 PDF", "生成 PDF", !model.busy && count in 1..1000,
            onClose = { creating = false },
            onSubmit = { creating = false; model.create(text, count) }) {
            ReaderOutlinedTextField(text, { text = it }, label = { Text("正文（留空创建空白页）") },
                modifier = Modifier.fillMaxWidth().heightIn(min = 176.dp), maxLines = 10)
            ReaderOutlinedTextField(pages, { pages = it.filter(Char::isDigit) },
                label = { Text("空白页数") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = count !in 1..1000,
                supportingText = { if (count !in 1..1000) Text("请输入 1 到 1000 的页数") })
        }
        return
    }
    if (encrypting && selected.size == 1) {
        val close = { encrypting = false; password = "" }
        PdfToolForm("生成加密副本", "生成副本", !model.busy && password.isNotBlank(),
            onClose = close,
            onSubmit = { model.encrypt(Uri.parse(selected.single()), password); close() }) {
            ReaderOutlinedTextField(password, { password = it }, label = { Text("打开密码") },
                modifier = Modifier.fillMaxWidth(), visualTransformation = PasswordVisualTransformation(),
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        }
        return
    }
    val canScan = Environment.isExternalStorageManager()
    Scaffold(
        containerColor = M1racleReaderTheme.surface.hubCanvas,
        topBar = { HubDetailHeader("文件与 PDF 工具", onBack) },
        bottomBar = {
            if (model.busy || model.message != null || model.output != null) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().hubPageWidth()
                        .padding(horizontal = HomeDesignTokens.PageHorizontal, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (model.busy) {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            TextButton(onClick = model::cancel, enabled = !model.cancelling,
                                modifier = Modifier.align(Alignment.End)) {
                                Text(if (model.cancelling) "正在取消…" else "取消")
                            }
                        } else {
                            model.message?.let { Text(it, style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.heightIn(max = 88.dp).verticalScroll(rememberScrollState())) }
                            model.output?.let { file ->
                                Button(onClick = {
                                    save.launch(if (file.extension == "md") "提取文字.md" else "新文档.pdf")
                                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                    Text("选择保存位置")
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).hubPageWidth(),
            state = listState,
            contentPadding = PaddingValues(horizontal = HomeDesignTokens.PageHorizontal, vertical = 8.dp),
        ) {
            item {
                DocumentToolGroups(
                    enabled = !model.busy, canScan = canScan, selectedCount = selected.size,
                    onScan = {
                        if (Environment.isExternalStorageManager()) model.scan()
                        else permission.launch(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:${context.packageName}")))
                    },
                    onDefaults = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}"))) },
                    onCreate = { creating = true },
                    onChoose = { choose.launch(arrayOf("application/pdf")) },
                )
            }
            if (selected.isNotEmpty()) {
                item { HubSectionTitle("已选文件", Modifier.padding(top = 20.dp, bottom = 10.dp)) }
                itemsIndexed(selected, key = { _, value -> value }) { index, value ->
                    Column(Modifier.hubListItem(index == 0, index == selected.lastIndex)
                        .fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text("${index + 1}. ${Uri.decode(Uri.parse(value).lastPathSegment ?: value)}",
                            maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.align(Alignment.End)) {
                            if (index > 0) TextButton(onClick = {
                                selected = selected.toMutableList().apply { java.util.Collections.swap(this, index, index - 1) }
                            }, enabled = !model.busy) { Text("上移") }
                            TextButton(onClick = { selected = selected - value }, enabled = !model.busy) {
                                Text("移除", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    PdfSelectionActions(selected.size, !model.busy,
                        onMerge = { model.merge(selected.map(Uri::parse)) },
                        onEncrypt = { encrypting = true },
                        onConvert = { model.convert(Uri.parse(selected.single())) })
                }
            }
            if (model.discovered.isNotEmpty()) {
                item { HubSectionTitle("本机文档", Modifier.padding(top = 20.dp, bottom = 10.dp)) }
                itemsIndexed(model.discovered, key = { _, file -> file.absolutePath }) { index, file ->
                    Column(Modifier.fillMaxWidth().hubListItem(index == 0, index == model.discovered.lastIndex)
                        .clickable(enabled = !model.busy) { model.open(file) }.padding(16.dp)) {
                        Text(file.name, style = MaterialTheme.typography.titleMedium)
                        Text(file.parent.orEmpty(), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfToolForm(
    title: String,
    submit: String,
    enabled: Boolean,
    onClose: () -> Unit,
    onSubmit: () -> Unit,
    fields: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onClose)
    Scaffold(
        containerColor = M1racleReaderTheme.surface.hubCanvas,
        topBar = { HubDetailHeader(title, onClose) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .imePadding().hubPageWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = HomeDesignTokens.PageHorizontal, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(shape = HomeDesignTokens.CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp), content = fields)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = onClose, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("取消")
                }
                Button(onClick = onSubmit, enabled = enabled, modifier = Modifier.weight(2f).heightIn(min = 48.dp)) {
                    Text(submit)
                }
            }
        }
    }
}

@Composable
internal fun DocumentToolGroups(
    enabled: Boolean,
    canScan: Boolean,
    selectedCount: Int,
    onScan: () -> Unit,
    onDefaults: () -> Unit,
    onCreate: () -> Unit,
    onChoose: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column {
            HubSection("本机文件") {
                HubActionRow(Icons.Outlined.FolderOpen, if (canScan) "扫描文档" else "授权并扫描",
                    "PDF、Markdown、TXT 和 EPUB", enabled, onScan)
                HubActionRow(Icons.AutoMirrored.Outlined.OpenInNew, "默认查看器", "在文件管理器选择 Reader 并设为默认", onClick = onDefaults)
            }
        }
        Column {
            HubSection("PDF 工具") {
                HubActionRow(Icons.AutoMirrored.Outlined.NoteAdd, "创建 PDF", "输入正文或创建空白页", enabled, onCreate)
                HubActionRow(Icons.Outlined.PictureAsPdf, if (selectedCount == 0) "选择 PDF" else "重新选择 PDF",
                    "单份可加密或提取文字，多份可合并", enabled, onChoose)
            }
        }
    }
}

@Composable
internal fun PdfSelectionActions(
    count: Int,
    enabled: Boolean,
    onMerge: () -> Unit,
    onEncrypt: () -> Unit,
    onConvert: () -> Unit,
) {
    if (count == 0) return
    Surface(shape = HomeDesignTokens.CardShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            if (count == 1) {
                HubActionRow(Icons.Outlined.Lock, "生成加密副本", enabled = enabled, onClick = onEncrypt)
                HubActionRow(Icons.Outlined.Description, "提取为 Markdown", enabled = enabled, onClick = onConvert)
            } else {
                HubActionRow(Icons.Outlined.Layers, "按顺序合并", enabled = enabled, onClick = onMerge)
            }
        }
    }
}
