package com.propromote.app

import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val englishDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ENGLISH)
private val dateFormatter = DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm",Locale.SIMPLIFIED_CHINESE)

@Composable
internal fun HistoryScreen(vm: WorkshopViewModel, ui: Ui, state: LazyListState, stars: Boolean) {
    val lang = LocalLanguage.current
    val data by remember(stars) { vm.historyRows(stars) }
        .collectAsStateWithLifecycle(initialValue = null)
    val rows = data ?: return
    LazyColumn(Modifier.fillMaxSize(), state = state,
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            if (stars) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { vm.navigate(Screen.HISTORY) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, lang["返回历史"])
                    }
                    Text(lang["段落收藏"], style = MaterialTheme.typography.headlineSmall)
                }
            } else {
                PageHeading(lang["历史"])
                Spacer(Modifier.height(14.dp))
                Surface(onClick = { vm.navigate(Screen.FAVORITES) }, enabled = !ui.busy, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(16.dp))
                        Column { Text(lang["你的段落收藏"], style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer); Text(lang["已保存 %d 条整理结果"].format(Locale.ROOT, rows.count { it.favorite }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer) }
                    }
                }
            }
            if (ui.error != null) Feedback(vm,ui)
        }
        if (rows.isEmpty()) item {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 40.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(if (stars) Icons.Default.FavoriteBorder else Icons.Default.History, null,
                        modifier = Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(12.dp))
                    Text(if (stars) lang["还没有收藏"] else lang["这里还没有记录"], style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(if (stars) lang["在记录详情右上角点亮爱心即可收藏"] else lang["完成一次整理，结果就会出现在这里"],
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(rows,key = { it.id }) { item ->
            Surface(onClick = { vm.openDetail(item.id) },enabled = !ui.busy,shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.Top) {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.secondaryContainer) { Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { Icon(Icons.Default.Description, null, tint = MaterialTheme.colorScheme.onSecondaryContainer) } }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        val date = remember(item.createdAt, lang) {
                            if (item.createdAt <= 0) lang["时间未记录"] else
                                Instant.ofEpochMilli(item.createdAt).atZone(ZoneId.systemDefault()).format(if (lang == UiLanguage.ENGLISH) englishDateFormatter else dateFormatter)
                        }
                        Text(date,style = MaterialTheme.typography.labelLarge,color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(item.preview,maxLines = 3,overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,lineHeight = 22.sp)
                    }
                    Icon(Icons.Default.ChevronRight,null,tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun DetailScreen(vm: WorkshopViewModel,ui: Ui,detail: Detail,state: LazyListState,copied: () -> Unit) {
    val lang = LocalLanguage.current
    val clipboard = LocalClipboardManager.current
    val entry = detail.entry
    val spacing = 16.dp
    var confirmContinue by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(),state = state,contentPadding = PaddingValues(start = 22.dp,end = 22.dp,top = 22.dp,bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(spacing)) {
        item {
            Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = vm::closeDetail) { Icon(Icons.AutoMirrored.Filled.ArrowBack,lang["返回"]) }
                Text(lang["记录详情"],Modifier.weight(1f),style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = vm::toggleFavorite, enabled = !ui.busy) {
                    Icon(if (entry.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        if (entry.favorite) lang["取消收藏"] else lang["收藏"],
                        tint = if (entry.favorite) MaterialTheme.colorScheme.primary else LocalContentColor.current)
                }
                IconButton(onClick = { confirmDelete = true },enabled = !ui.busy) { Icon(Icons.Default.DeleteOutline,lang["删除记录"]) }
            }
            Feedback(vm,ui)
        }
        if (!entry.legacy) item { HistoryTextCard(lang["原始文字"],entry.original) }
        if (detail.versions.isEmpty() || entry.legacy) item {
            HistoryTextCard(if (entry.legacy) lang["保存的结果"] else lang["整理结果"],remember(entry) { detail.parts(0).fullText() })
        }
        items(detail.versions,key = { it.number }) { v ->
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                HistoryTextCard(lang["第 %d 次选文"].format(Locale.ROOT, v.number),v.instruction)
                HistoryTextCard(lang["第 %d 次整理结果"].format(Locale.ROOT, v.number),remember(v) { decode(v.parts).fullText() })
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Top) {
                RoundAction(lang["复制"], Icons.Default.ContentCopy, !ui.busy) {
                    clipboard.setText(AnnotatedString(detail.parts(entry.latest).fullText()))
                    copied()
                }
                RoundAction(lang["继续"], Icons.Default.Refresh, !ui.busy) {
                    val draft = vm.draft.value
                    if (draft.input.isNotBlank() || draft.parts.isNotEmpty()) confirmContinue = true
                    else vm.continueLatest(detail)
                }
            }
        }
    }
    if (confirmContinue) Confirm(lang["继续编辑？"], lang["将用这条记录的最新结果替换当前草稿。"],lang["继续"],
        { confirmContinue = false }) { confirmContinue = false; vm.continueLatest(detail) }
    if (confirmDelete) Confirm(lang["删除记录？"],lang["将同时删除所有版本。若正在编辑此记录，当前草稿也会清除。"],lang["删除"],
        { confirmDelete = false }) { confirmDelete = false; vm.delete(entry.id) }
}

@Composable
internal fun Confirm(title: String,message: String,action: String,dismiss: () -> Unit,accept: () -> Unit) {
    val lang = LocalLanguage.current
    AlertDialog(onDismissRequest = dismiss,title = { Text(title) },text = { Text(message) },
        confirmButton = { TextButton(onClick = accept) { Text(action) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(lang["取消"]) } })
}
