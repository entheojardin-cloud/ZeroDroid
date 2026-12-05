package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.features.nfc.domain.TransitResearchLab
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun TransitResearchPanel() {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf(0) }
    var exampleIndex by rememberSaveable { mutableStateOf(0) }
    var answer by rememberSaveable { mutableStateOf(-1) }
    var completed by rememberSaveable { mutableStateOf(0) }
    val architectures = TransitResearchLab.Architecture.entries
    val model = architectures[selected]
    val examples = TransitResearchLab.examples
    val example = examples[exampleIndex]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ZdCard {
            Text("TRANSIT RESEARCH LAB", style = ZdType.Label, color = ZdColors.Accent)
            Text("Explore fictional ticketing systems and defensive security concepts. No NFC hardware or network required.", style = ZdType.Caption, color = ZdColors.Text2)
            OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                Text(if (expanded) "Hide Transit Lab" else "Open Transit Lab")
            }
        }
        if (expanded) {
            ZdCard {
                Text("01 · TICKETING ARCHITECTURES", style = ZdType.Label, color = ZdColors.Accent)
                architectures.forEachIndexed { i, item ->
                    OutlinedButton(onClick = { selected = i }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (selected == i) "Selected: ${item.label}" else item.label)
                    }
                }
                Text("Authority: ${model.authority}", style = ZdType.BodySmall)
                model.flow.forEachIndexed { i, step ->
                    Text("${i + 1}. $step", style = ZdType.BodySmall, color = ZdColors.Text)
                }
                Text(model.tradeoff, style = ZdType.Caption, color = ZdColors.Text2)
            }
            ZdCard {
                Text("02 · CONTACTLESS TECHNOLOGIES", style = ZdType.Label, color = ZdColors.Accent)
                TransitResearchLab.technologies.forEach { technology ->
                    Text(technology.name, style = ZdType.Label)
                    Text(technology.detail, style = ZdType.Caption, color = ZdColors.Text2)
                }
            }
            ZdCard {
                Text("03 · CONCEPTUAL CARD MODEL", style = ZdType.Label, color = ZdColors.Accent)
                Text("Logical concepts, not an actual memory map or fare-card format.", style = ZdType.Caption, color = ZdColors.Text2)
                TransitResearchLab.concepts.forEach { concept ->
                    Text(concept.title, style = ZdType.Label)
                    Text(concept.detail, style = ZdType.Caption, color = ZdColors.Text2)
                }
            }
            ZdCard {
                Text("04 · CLASSIFY FICTIONAL SYSTEMS", style = ZdType.Label, color = ZdColors.Accent)
                Text("${Integer.bitCount(completed)} / ${examples.size} completed", style = ZdType.Caption)
                Text(example.label, style = ZdType.Label)
                Text(example.description, style = ZdType.BodySmall)
                architectures.forEachIndexed { i, item ->
                    OutlinedButton(onClick = {
                        answer = i
                        if (TransitResearchLab.isCorrect(exampleIndex, item)) completed = completed or (1 shl exampleIndex)
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (answer == i) "Selected: ${item.label}" else item.label) }
                }
                if (answer >= 0) {
                    val correct = TransitResearchLab.isCorrect(exampleIndex, architectures[answer])
                    Text(if (correct) "Correct. ${example.architecture.authority}" else "Try again. Consider where authoritative travel information lives.",
                        style = ZdType.Caption, color = if (correct) ZdColors.Accent else ZdColors.Critical)
                }
                OutlinedButton(onClick = { exampleIndex = (exampleIndex + 1) % examples.size; answer = -1 }) { Text("Next example") }
                OutlinedButton(onClick = { completed = 0; exampleIndex = 0; answer = -1 }) { Text("Reset practice") }
            }
            ZdCard {
                Text("05 · DEFENSIVE REVIEW", style = ZdType.Label, color = ZdColors.Accent)
                Text("Ask what establishes authenticity, what data is authoritative, how records are reconciled, and whether collection is necessary and authorized.", style = ZdType.BodySmall)
                Text("All models are fictional. No live fare media, readers, card modification or operator-specific data formats are used.", style = ZdType.Caption, color = ZdColors.Text2)
            }
        }
    }
}
