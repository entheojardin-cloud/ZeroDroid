package com.abhishek.zerodroid.features.coding

import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.features.ai.ui.AiWorkspaceScreen
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

/** Chat is the default workspace; the existing model tools and coding route remain available. */
@Composable
fun LocalAiHub(onOpenCoding: () -> Unit) {
    var modelTools by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text("AI workspace", style = ZdType.Heading, color = ZdColors.Text)
            Text("Chat • coding • model management", style = ZdType.Caption, color = ZdColors.Text2)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = !modelTools, onClick = { modelTools = false }, label = { Text("Chat") })
                FilterChip(selected = false, onClick = onOpenCoding, label = { Text("Coding") })
                FilterChip(selected = modelTools, onClick = { modelTools = true }, label = { Text("Model tools") })
            }
        }
        Box(Modifier.weight(1f)) {
            if (modelTools) AiWorkspaceScreen() else LocalChatScreen()
        }
    }
}
