package com.abhishek.zerodroid.features.coding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** General chat using the same model, encrypted credential store and local endpoint as Coding Workspace. */
@Composable
fun LocalChatScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val listState = rememberLazyListState()
    var key by remember { mutableStateOf(CodingKeyStore.load(context)) }
    var draft by remember { mutableStateOf("") }
    var turns by remember { mutableStateOf(emptyList<CodingTurn>()) }
    var pending by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(key.isBlank()) }
    var serverStatus by remember { mutableStateOf("Checking local server…") }
    var feedback by remember { mutableStateOf("") }
    val snapshots by DiagnosticBridge.snapshots.collectAsState()
    var selected by remember { mutableStateOf(emptySet<DiagnosticSource>()) }
    var now by remember { mutableStateOf(android.os.SystemClock.elapsedRealtime()) }
    val fresh = DiagnosticBridge.fresh(snapshots, now)
    val preview = DiagnosticBridge.preview(fresh.filter { it.source in selected }, now)
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                now = android.os.SystemClock.elapsedRealtime()
                delay(5000)
            }
        }
    }
    val keyValid = key.matches(Regex("[A-Za-z0-9._-]{16,128}"))

    LaunchedEffect(lifecycle, key) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                serverStatus = withContext(Dispatchers.IO) { checkServer(key) }
                delay(5000)
            }
        }
    }
    LaunchedEffect(turns, pending) {
        val count = turns.size * 2 + (if (pending.isNotBlank()) 2 else 0) + 1
        if (count > 1) listState.animateScrollToItem(count - 1)
    }

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Local chat", style = ZdType.Heading, color = ZdColors.Text)
                Text(serverStatus, style = ZdType.Caption, color = ZdColors.Text2)
            }
            TextButton(onClick = { settings = !settings }) { Text(if (settings) "Hide setup" else "Setup") }
            TextButton(enabled = !busy, onClick = {
                turns = emptyList(); draft = ""; pending = ""; feedback = ""; selected = emptySet()
            }) { Text("New chat") }
        }
        if (settings) {
            Column(Modifier.fillMaxWidth().background(ZdColors.Bg, RoundedCornerShape(12.dp)).padding(8.dp)) {
                Text("Qwen2.5-Coder 1.5B • 127.0.0.1:8766", color = ZdColors.Text2)
                OutlinedTextField(value = key, onValueChange = { key = it.trim().take(128) },
                    enabled = !busy, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Local API key") }, visualTransformation = PasswordVisualTransformation())
                Text("A working key is saved automatically after the first successful response.", style = ZdType.Caption, color = ZdColors.Text2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(enabled = keyValid && !busy, onClick = {
                        feedback = if (runCatching { CodingKeyStore.save(context, key) }.isSuccess)
                            "Key saved on device." else "Could not save key."
                    }) { Text("Remember key") }
                    TextButton(enabled = !busy, onClick = {
                        key = ""
                        feedback = if (runCatching { CodingKeyStore.clear(context) }.isSuccess)
                            "Key removed." else "Could not remove key."
                    }) { Text("Forget key") }
                }
            }
        }

        if (settings && fresh.isNotEmpty()) {
            Text("Attach shared diagnostics (optional)", style = ZdType.Caption, color = ZdColors.Text2)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                fresh.take(4).forEach { snapshot ->
                    FilterChip(selected = snapshot.source in selected, enabled = !busy,
                        onClick = { selected = if (snapshot.source in selected) selected - snapshot.source else selected + snapshot.source },
                        label = { Text(snapshot.source.label) })
                }
            }
        }
        if (preview.isNotBlank()) {
            Text("Selected diagnostic context: " + preview, style = ZdType.Caption, color = ZdColors.Text2, maxLines = 5)
        }

        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)) {
            item {
                Text(if (turns.isEmpty() && pending.isBlank())
                    "Ask a question, discuss code, or get help with ZeroDroid. Start the Qwen server in Termux first."
                    else "Local conversation · recent context only",
                    color = ZdColors.Text2, style = ZdType.Caption)
            }
            turns.forEach { turn ->
                item { ChatBubble(turn.request, true, context) }
                item { ChatBubble(turn.response, false, context) }
            }
            if (pending.isNotBlank()) {
                item { ChatBubble(pending, true, context) }
                item { Text("Qwen is thinking…", color = ZdColors.Text2, modifier = Modifier.padding(8.dp)) }
            }
        }

        if (feedback.isNotBlank()) Text(feedback, color = ZdColors.Text2, style = ZdType.Caption)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = draft, onValueChange = { draft = it.take(1800) },
                enabled = !busy, modifier = Modifier.weight(1f), maxLines = 4,
                placeholder = { Text("Message Qwen…") })
            Button(enabled = !busy && keyValid && draft.isNotBlank() && draft.length + preview.length <= 2400, onClick = {
                val originalDraft = draft.trim()
                val livePreview = DiagnosticBridge.preview(DiagnosticBridge.snapshots.value.filter { it.source in selected }, android.os.SystemClock.elapsedRealtime())
                val request = originalDraft + (if (livePreview.isBlank()) "" else "\n\nSelected diagnostics:\n" + livePreview)
                val token = key
                val messages = CodingConversation.messages(turns, request, true)
                pending = request
                draft = ""
                busy = true
                feedback = ""
                scope.launch {
                    try {
                        val answer = withContext(Dispatchers.IO) { generateCode(messages, token, 384, generalChat = true) }
                        turns = CodingConversation.append(turns, CodingTurn(request, answer))
                        val saved = withContext(Dispatchers.IO) { CodingKeyStore.rememberAfterSuccess(context, token) }
                        if (saved) { settings = false; feedback = "Key saved securely on device." }
                        else feedback = "Response received; could not save key."
                        selected = emptySet()
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        draft = originalDraft
                        feedback = "Message failed. Check the server, API key or available memory; your message was restored."
                    } finally {
                        pending = ""
                        busy = false
                    }
                }
            }) { Text("Send") }
        }
        Text("On-device AI · chat stays in memory", style = ZdType.Caption, color = ZdColors.Text2,
            modifier = Modifier.padding(bottom = 8.dp))
    }
}

@Composable
private fun ChatBubble(message: String, fromUser: Boolean, context: Context) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (fromUser) Alignment.End else Alignment.Start) {
        Text(if (fromUser) "You" else "Qwen", style = ZdType.Caption, color = ZdColors.Text2)
        Column(Modifier.fillMaxWidth(if (fromUser) 0.85f else 0.98f)
            .background(if (fromUser) ZdColors.AccentBg else ZdColors.Bg,
                RoundedCornerShape(16.dp)).padding(12.dp)) {
            if (fromUser) {
                SelectionContainer { Text(message, color = ZdColors.Text) }
            } else {
                CodingConversation.blocks(message).forEach { block ->
                    if (block.isCode) {
                        Text(block.language ?: "Code", style = ZdType.Caption, color = ZdColors.Text2)
                        SelectionContainer {
                            Text(block.text, fontFamily = FontFamily.Monospace, color = ZdColors.Text)
                        }
                        TextButton(onClick = { copyChatText(context, block.text) }) { Text("Copy code") }
                    } else {
                        SelectionContainer { Text(block.text, color = ZdColors.Text) }
                    }
                }
                TextButton(onClick = { copyChatText(context, message) }) { Text("Copy response") }
            }
        }
    }
}

private fun copyChatText(context: Context, value: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Local AI", value))
}
