package com.propromote.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextLayoutResult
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
    if (!ui.ready && ui.busy) return
    if (!ui.ready) {
        Column(Modifier.fillMaxSize().padding(24.dp),verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally) {
            ErrorText(ui.error.orEmpty())
            Button(onClick = vm::reload) { Text("重试") }
        }
        return
    }
    val d by vm.draft.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(bottom = if (keyboardVisible) 0.dp else 84.dp)
        .padding(horizontal = 24.dp,vertical = 20.dp),horizontalAlignment = Alignment.CenterHorizontally) {
        PageHeading("Get Your Mean")
        Spacer(Modifier.height(20.dp))
        WritingCard("输入要整理的文字",Modifier.fillMaxWidth().weight(1f),d.input,
            { vm.change(d.copy(input = it)) },"写下或粘贴多段文字…",true,!ui.busy)
        Spacer(Modifier.height(12.dp))
        Feedback(vm,ui)
        Submit(vm, ui, d.input.isNotBlank(), "确定")
        Spacer(Modifier.weight(.12f))
    }
}

@Composable
private fun Submit(vm: WorkshopViewModel, ui: Ui, enabled: Boolean, label: String) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
        CompleteButton(ui.busy, enabled, if (ui.error == null) label else "重试") {
            focus.clearFocus(force = true)
            vm.generate()
        }
        if (ui.task == Task.GENERATE) StopButton(vm)
    }
}

@Composable
private fun Passage(vm: WorkshopViewModel, d: Draft, enabled: Boolean) {
    val source = remember(d.parts) { d.parts.fullText() }
    var layout by remember(source) { mutableStateOf<TextLayoutResult?>(null) }
    val colors = MaterialTheme.colorScheme
    val styled = remember(source, d.selected, colors) {
        buildAnnotatedString {
            append(source)
            val mark = SpanStyle(background = colors.secondaryContainer, color = colors.onSecondaryContainer)
            var start = -1
            for (i in 0..source.length) {
                if (i in d.selected) {
                    if (start < 0) start = i
                } else if (start >= 0) {
                    addStyle(mark, start, i)
                    start = -1
                }
            }
        }
    }
    Text(styled, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp,
        onTextLayout = { layout = it },
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .pointerInput(source, enabled) {
                if (!enabled) return@pointerInput
                val breaks = android.icu.text.BreakIterator.getCharacterInstance()
                breaks.setText(source)
                fun boundary(offset: Int, up: Boolean): Int = when {
                    breaks.isBoundary(offset) -> offset
                    up -> breaks.following(offset)
                    else -> breaks.preceding(offset)
                }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val lines = layout ?: return@awaitEachGesture
                    val anchor = lines.getOffsetForPosition(down.position)
                    val first = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                        change.consume()
                    } ?: return@awaitEachGesture
                    val base = vm.draft.value.selected
                    var previous = anchor
                    fun select(position: Offset) {
                        val end = lines.getOffsetForPosition(position)
                        if (end == previous) return
                        previous = end
                        val lo = boundary(minOf(anchor,end), false)
                        val hi = boundary(maxOf(anchor,end), true)
                        val erase = (if (end < anchor) anchor - 1 else anchor) in base
                        val next = base.toMutableSet()
                        for (i in lo until hi) if (erase) next.remove(i) else next.add(i)
                        vm.change(vm.draft.value.copy(selected = next))
                    }
                    select(first.position)
                    val completed = drag(first.id) { change ->
                        change.consume()
                        select(change.position)
                    }
                    if (!completed) vm.change(vm.draft.value.copy(selected = base))
                }
            })
}

@Composable
internal fun EditScreen(vm: WorkshopViewModel, ui: Ui, keyboardVisible: Boolean) {
    val live by vm.draft.collectAsStateWithLifecycle()
    val last = remember { mutableStateOf(live) }
    if (ui.page == Screen.EDIT && live.parts.isNotEmpty()) SideEffect { last.value = live }
    val d = if (ui.page == Screen.EDIT && live.parts.isNotEmpty()) live else last.value
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Column(Modifier.fillMaxSize().padding(bottom = if (keyboardVisible) 0.dp else 84.dp)
        .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
        SectionCard("选择要整理的文字", Modifier.fillMaxWidth().weight(1f), expandBody = true) {
            Text(if (d.selected.isEmpty()) "横划选字，竖滑浏览。不选则整理全文" else "只整理高亮文字，再划可取消",
                Modifier.padding(start = 14.dp), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Passage(vm, d, !ui.busy && ui.page == Screen.EDIT)
        }
        if (ui.error != null || ui.note.isNotEmpty() || ui.cancellable) Feedback(vm,ui)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundAction("清空", Icons.Default.DeleteOutline, !ui.busy && ui.page == Screen.EDIT) { focus.clearFocus(force = true); vm.reset() }
            Submit(vm, ui, d.excerpt().isNotBlank(), "确定")
        }
    }
}

@Composable
internal fun ResultScreen(vm: WorkshopViewModel,ui: Ui,keyboardVisible: Boolean,d: Draft,copied: () -> Unit) {
    val result = remember(d.parts) { d.parts.fullText() }
    val ranges = remember(d.parts) { changedRanges(ui.before, d.parts) }
    val underline = MaterialTheme.colorScheme.primary
    var layout by remember(result) { mutableStateOf<TextLayoutResult?>(null) }
    val clipboard = LocalClipboardManager.current
    Column(Modifier.fillMaxSize().padding(bottom = if (keyboardVisible) 0.dp else 84.dp)
        .padding(horizontal = 24.dp,vertical = 20.dp),horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(.12f))
        SectionCard("完成", Modifier.fillMaxWidth().weight(1f), expandBody = true, tokens = d.tokens) {
            SelectionContainer {
                Text(result, style = MaterialTheme.typography.bodyLarge, lineHeight = 28.sp,
                    onTextLayout = { layout = it },
                    modifier = Modifier.verticalScroll(rememberScrollState()).drawBehind {
                        val text = layout ?: return@drawBehind
                        // Each sentence begins on its own line. Draw only beneath its visible glyph runs.
                        for (range in ranges) {
                            if (range.last >= text.layoutInput.text.length) continue
                            val first = text.getLineForOffset(range.first)
                            val last = text.getLineForOffset(range.last)
                            for (line in first..last) {
                                val left = text.getLineLeft(line)
                                val right = text.getLineRight(line)
                                if (right <= left) continue
                                val y = minOf(text.getLineBottom(line) - 1.dp.toPx(),
                                    text.getLineBaseline(line) + 3.sp.toPx())
                                drawLine(underline, Offset(left,y), Offset(right,y), strokeWidth = 1.dp.toPx())
                            }
                        }
                    })
            }
        }
        Spacer(Modifier.height(18.dp))
        Feedback(vm,ui)
        Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceEvenly,verticalAlignment = Alignment.Top) {
            RoundAction("复制",Icons.Default.ContentCopy,!ui.busy) { clipboard.setText(AnnotatedString(result)); copied() }
            RoundAction("继续",Icons.Default.Refresh,!ui.busy,vm::edit)
            RoundAction("清空",Icons.Default.DeleteOutline,!ui.busy && ui.page == Screen.RESULT,vm::reset)
        }
        Spacer(Modifier.weight(.12f))
    }
}
