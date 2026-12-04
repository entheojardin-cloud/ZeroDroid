package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.features.nfc.domain.NfcInspection
import com.abhishek.zerodroid.features.nfc.domain.NfcVChipProfile
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun NfcBlockLockMap(info: NfcInspection) {
    val reserved = NfcVChipProfile.isLikelySlix2(info)
    Text("Block lock status", style = ZdType.Label, color = ZdColors.Text)
    Text(info.blockLockStatus.orEmpty(), style = ZdType.Caption, color = ZdColors.Text2)
    Text("L = locked, C = lock bit clear, ? = unknown, R = reserved counter", style = ZdType.Caption, color = ZdColors.Text2)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        info.blockLocks.indices.chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { index ->
                    val state = info.blockLocks[index]
                    val (label, color) = when {
                        reserved && index == 79 -> "R" to Color(0xFF71603A)
                        state == true -> "L" to Color(0xFF913C3C)
                        state == false -> "C" to Color(0xFF22543B)
                        else -> "?" to Color(0xFF343A38)
                    }
                    Box(Modifier.weight(1f).background(color, RoundedCornerShape(4.dp)).padding(vertical = 5.dp), contentAlignment = Alignment.Center) {
                        Text("$index $label", style = ZdType.Caption, color = Color.White)
                    }
                }
                repeat(8 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
    Text("A clear lock bit does not prove that a block is writable or free of password protection. No block payloads are read.", style = ZdType.Caption, color = ZdColors.Text2)
}
