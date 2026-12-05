package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.features.nfc.domain.HexExplorer
import com.abhishek.zerodroid.features.nfc.domain.NfcLearningLab
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun NfcLearningPanel(onLoadSample: (ByteArray) -> Unit, enabled: Boolean) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var index by rememberSaveable { mutableStateOf(0) }
    var answer by rememberSaveable { mutableStateOf(-1) }
    var completed by rememberSaveable { mutableStateOf(0) }
    val lessons = NfcLearningLab.lessons
    val lesson = lessons[index]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ZdCard {
            Text("NFC PROTOCOL ACADEMY", style = ZdType.Label, color = ZdColors.Accent)
            Text("Offline lessons and a synthetic NDEF record. No tag, reader or internet required.", style = ZdType.Caption, color = ZdColors.Text2)
            OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                Text(if (expanded) "Hide academy" else "Open academy")
            }
        }
        if (expanded) {
            ZdCard {
                Text("Lesson ${index + 1} / ${lessons.size} · ${Integer.bitCount(completed)} completed", style = ZdType.Caption)
                Text(lesson.title, style = ZdType.Label, color = ZdColors.Accent)
                Text(lesson.explanation, style = ZdType.BodySmall)
                Text(lesson.question, style = ZdType.Label)
                lesson.options.forEachIndexed { i, option ->
                    OutlinedButton(onClick = {
                        answer = i
                        if (NfcLearningLab.isCorrect(index, i)) completed = completed or (1 shl index)
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (answer == i) "Selected: $option" else option) }
                }
                if (answer >= 0) {
                    val correct = NfcLearningLab.isCorrect(index, answer)
                    Text(if (correct) "Correct. ${lesson.feedback}" else "Try again. Review the lesson above.",
                        style = ZdType.Caption, color = if (correct) ZdColors.Accent else ZdColors.Critical)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { index--; answer = -1 }, enabled = index > 0) { Text("Previous") }
                    OutlinedButton(onClick = { index++; answer = -1 }, enabled = index < lessons.lastIndex) { Text("Next") }
                }
                OutlinedButton(onClick = { index = 0; answer = -1; completed = 0 }) { Text("Reset progress") }
            }
            ZdCard {
                Text("SYNTHETIC NDEF WALKTHROUGH", style = ZdType.Label, color = ZdColors.Accent)
                Text(NfcLearningLab.textSample().joinToString(" ") { HexExplorer.hex(it.toInt()) },
                    fontFamily = FontFamily.Monospace, style = ZdType.BodySmall)
                NfcLearningLab.fields.forEach { field ->
                    Text("0x${HexExplorer.offset(field.offset)} · ${field.label}", style = ZdType.Label)
                    Text(field.explanation, style = ZdType.Caption, color = ZdColors.Text2)
                }
                OutlinedButton(onClick = { onLoadSample(NfcLearningLab.textSample()) }, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
                    Text("Inspect sample in Hex Explorer")
                }
            }
        }
    }
}
