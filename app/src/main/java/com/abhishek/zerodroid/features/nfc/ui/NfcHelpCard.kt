package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun NfcHelpCard(title: String, detail: String) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    ZdCard {
        TextButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) "− $title" else "+ $title", color = ZdColors.Accent)
        }
        if (expanded) Text(detail, style = ZdType.BodySmall, color = ZdColors.Text2)
    }
}
