package com.abhishek.zerodroid.features.coding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.ui.theme.ZdColors

@Composable
internal fun ShareDiagnosticButton(onShare: () -> Unit) {
    var message by remember { mutableStateOf("") }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        ZdButton("Share summary with AI", onClick = {
            message = if (runCatching(onShare).isSuccess)
                "Snapshot ready in Coding Workspace (expires in 15 minutes)."
            else "No valid diagnostic readings available."
        })
        if (message.isNotEmpty()) Text(message, color = ZdColors.Text2)
    }
}
