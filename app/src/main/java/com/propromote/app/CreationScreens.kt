package com.propromote.app

import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun InputScreen(vm: WorkshopViewModel,ui: Ui, keyboardVisible: Boolean) {
    val lang = LocalLanguage.current
    if (!ui.ready && ui.busy) return
    if (!ui.ready) {
        Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally) {
            ErrorText(lang.message(ui.error.orEmpty()))
            Button(onClick = vm::reload) { Text(lang["重试"]) }
        }
        return
    }
    val d by vm.draft.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(bottom = if (keyboardVisible) 0.dp else 84.dp)
        .padding(horizontal = 24.dp,vertical = 20.dp),horizontalAlignment = Alignment.CenterHorizontally) {
        PageHeading("拾句")
        Spacer(Modifier.height(20.dp))
        WritingCard(lang["输入要整理的文字"],Modifier.fillMaxWidth().weight(1f),d.input,
            { vm.change(d.copy(input = it)) },lang["写下或粘贴多段文字…"],true,!ui.busy)
        Spacer(Modifier.height(12.dp))
        Feedback(vm,ui)
        Submit(vm, ui, d.input.isNotBlank(), lang["确定"])
        Spacer(Modifier.weight(.12f))
    }
}

@Composable
private fun Submit(vm: WorkshopViewModel, ui: Ui, enabled: Boolean, label: String) {
    val lang = LocalLanguage.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
        CompleteButton(ui.busy, enabled, if (ui.error == null) label else lang["重试"]) {
            focus.clearFocus(force = true)
            vm.generate()
        }
        if (ui.task == Task.GENERATE) StopButton(vm)
    }
}

private data class Tile(val start: Int, val end: Int, val label: String)

private fun tileRows(source: String, columns: Int): List<List<Tile>> {
    val rows = mutableListOf<List<Tile>>()
    var row = mutableListOf<Tile>()
    val iterator = android.icu.text.BreakIterator.getCharacterInstance()
    iterator.setText(source)
    var start = iterator.first()
    while (true) {
        val end = iterator.next()
        if (end == android.icu.text.BreakIterator.DONE) break
        val label = source.substring(start, end)
        if ('\n' in label || '\r' in label) {
            rows.add(row)
            row = mutableListOf()
        } else {
            if (row.size == columns) {
                rows.add(row)
                row = mutableListOf()
            }
            row.add(Tile(start, end, label))
        }
        start = end
    }
    if (row.isNotEmpty()) rows.add(row)
    return rows
}

@Composable
private fun Passage(tileWidth: androidx.compose.ui.unit.Dp, vm: WorkshopViewModel, d: Draft, enabled: Boolean, commit: (Set<Int>) -> Unit) {
    val source = remember(d.parts) { d.parts.fullText() }
    val colors = MaterialTheme.colorScheme
    val applySelection by rememberUpdatedState(commit)
    val tileHeight = with(LocalDensity.current) { maxOf(32.dp, 24.sp.toDp() + 8.dp) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = with(LocalDensity.current) { maxWidth.roundToPx() / tileWidth.roundToPx() }.coerceAtLeast(1)
        val rows = remember(source, columns) { tileRows(source, columns) }
        val scroll = androidx.compose.foundation.lazy.rememberLazyListState()
        var preview by remember(rows, enabled) { mutableStateOf<IntRange?>(null) }
        var adding by remember { mutableStateOf(true) }
        LazyColumn(Modifier.fillMaxSize(), state = scroll) {
            itemsIndexed(rows) { rowIndex, row ->
                Row(Modifier.fillMaxWidth().height(tileHeight).pointerInput(rows, rowIndex, enabled, tileWidth, tileHeight) {
                    if (!enabled || row.isEmpty()) return@pointerInput
                    val cell = tileWidth.roundToPx()
                    val heightPx = tileHeight.roundToPx()
                    val slop = viewConfiguration.touchSlop
                    val threshold = maxOf(2f * slop, 16.dp.toPx())
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        if (scroll.isScrollInProgress) return@awaitEachGesture
                        val first = (down.position.x / cell).toInt()
                        if (first !in row.indices) return@awaitEachGesture
                        val base = vm.draft.value.selected
                        val anchor = row[first]
                        adding = anchor.start !in base
                        var horizontal = false
                        var moved = false
                        try {
                            while (true) {
                                val point = awaitPointerEvent().changes.singleOrNull() ?: break
                                if (point.id != down.id || point.isConsumed) break
                                val delta = point.position - down.position
                                val x = abs(delta.x)
                                val y = abs(delta.y)
                                if (!horizontal) {
                                    if (delta.getDistance() >= slop) moved = true
                                    val column = (point.position.x / cell).toInt().coerceIn(row.indices)
                                    val atEdge = if (delta.x > 0) column == row.lastIndex else column == 0
                                    if (x >= threshold && x > 2.5f * y && (column != first || atEdge)) {
                                        horizontal = true
                                    } else if (y >= slop) break
                                }
                                if (horizontal) {
                                    // Lock the rest of this gesture to selection, including vertical motion.
                                    point.consume()
                                    val visible = scroll.layoutInfo.visibleItemsInfo
                                    val offset = kotlin.math.floor(point.position.y / heightPx).toInt()
                                    val target = (rowIndex + offset).coerceIn(
                                        visible.firstOrNull()?.index ?: rowIndex,
                                        visible.lastOrNull()?.index ?: rowIndex)
                                    val line = rows[target]
                                    if (line.isNotEmpty()) {
                                        val end = line[(point.position.x / cell).toInt().coerceIn(line.indices)]
                                        preview = minOf(anchor.start, end.start) until maxOf(anchor.end, end.end)
                                    }
                                }
                                if (!point.pressed) {
                                    if (!horizontal && (moved || (point.position.x / cell).toInt() != first ||
                                            point.uptimeMillis - down.uptimeMillis > 350L)) break
                                    val range = preview ?: (anchor.start until anchor.end)
                                    val next = base.toMutableSet()
                                    for (i in range) {
                                        // Draft.excerpt already separates non-adjacent spans.
                                        if (source[i] == '\n' || source[i] == '\r') continue
                                        if (adding) next.add(i) else next.remove(i)
                                    }
                                    point.consume()
                                    applySelection(next)
                                    break
                                }
                            }
                        } finally {
                            preview = null
                        }
                    }
                }) {
                    row.forEach { tile ->
                        val on = if (preview?.contains(tile.start) == true) adding else tile.start in d.selected
                        Box(Modifier.size(tileWidth, tileHeight).padding(horizontal = 0.5.dp, vertical = 1.dp)
                            .then(if (on) Modifier.background(colors.primary, RoundedCornerShape(4.dp)) else Modifier),
                            contentAlignment = Alignment.Center) {
                            Text(tile.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1,
                                color = if (on) colors.onPrimary else colors.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditScreen(vm: WorkshopViewModel, ui: Ui, keyboardVisible: Boolean) {
    val lang = LocalLanguage.current
    val live by vm.draft.collectAsStateWithLifecycle()
    val last = remember { mutableStateOf(live) }
    if (ui.page == Screen.EDIT && live.parts.isNotEmpty()) SideEffect { last.value = live }
    val d = if (ui.page == Screen.EDIT && live.parts.isNotEmpty()) live else last.value
    val undo = remember(d.parts) { mutableStateListOf<Set<Int>>() }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Column(Modifier.fillMaxSize().padding(bottom = if (keyboardVisible) 0.dp else 84.dp)
        .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SectionCard(lang["选择要整理的文字"], Modifier.fillMaxWidth().weight(1f), expandBody = true) {
            val fontSize = MaterialTheme.typography.bodyLarge.fontSize
            val glyph = with(LocalDensity.current) { fontSize.toDp() }
            val tileWidth = maxOf(22.dp, glyph + 6.dp)
            Text(if (d.selected.isEmpty()) lang["先横划再跨行，竖滑浏览。不选则整理全文"] else lang["横划后可上下跨行，点按高亮字可取消"],
                Modifier.padding(start = (tileWidth - glyph) / 2f), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Passage(tileWidth, vm, d, !ui.busy && ui.page == Screen.EDIT) { next ->
                val current = vm.draft.value
                if (next != current.selected) {
                    if (undo.size >= 50) undo.removeAt(0)
                    undo.add(current.selected)
                    vm.change(current.copy(selected = next))
                }
            }
        }
        if (ui.error != null || ui.note.isNotEmpty() || ui.cancellable) Feedback(vm,ui)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundAction(lang["清空"], Icons.Default.DeleteOutline, !ui.busy && ui.page == Screen.EDIT) { focus.clearFocus(force = true); vm.reset() }
            RoundAction(lang["撤销"], Icons.Default.Undo, !ui.busy && undo.isNotEmpty()) {
                if (undo.isNotEmpty()) vm.change(vm.draft.value.copy(selected = undo.removeAt(undo.lastIndex)))
            }
            Submit(vm, ui, d.excerpt().isNotBlank(), lang["确定"])
        }
    }
}

@Composable
internal fun ResultScreen(vm: WorkshopViewModel,ui: Ui,keyboardVisible: Boolean,d: Draft,copied: () -> Unit) {
    val lang = LocalLanguage.current
    val result = remember(d.parts) { d.parts.fullText() }
    val clipboard = LocalClipboardManager.current
    Column(Modifier.fillMaxSize().padding(bottom = if (keyboardVisible) 0.dp else 84.dp)
        .padding(horizontal = 24.dp,vertical = 20.dp),horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(.12f))
        SectionCard(lang["完成"], Modifier.fillMaxWidth().weight(1f), expandBody = true, tokens = d.tokens) {
            SelectionContainer {
                Text(result, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp,
                    modifier = Modifier.verticalScroll(rememberScrollState()))
            }
        }
        Spacer(Modifier.height(18.dp))
        Feedback(vm,ui)
        Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceEvenly,verticalAlignment = Alignment.Top) {
            RoundAction(lang["复制"],Icons.Default.ContentCopy,!ui.busy) { clipboard.setText(AnnotatedString(result)); copied() }
            RoundAction(lang["继续"],Icons.Default.Refresh,!ui.busy,vm::edit)
            RoundAction(lang["清空"],Icons.Default.DeleteOutline,!ui.busy && ui.page == Screen.RESULT,vm::reset)
        }
        Spacer(Modifier.weight(.12f))
    }
}
