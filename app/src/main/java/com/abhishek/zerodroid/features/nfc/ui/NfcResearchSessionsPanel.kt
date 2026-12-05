package com.abhishek.zerodroid.features.nfc.ui

import android.util.AtomicFile
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.NfcResearchSessions
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import java.io.File

private data class ResearchLoad(val sessions: List<NfcResearchSessions.Session>, val error: Boolean = false)

private fun loadResearch(file: AtomicFile): ResearchLoad = try {
    ResearchLoad(NfcResearchSessions.decode(file.readFully().toString(Charsets.UTF_8)))
} catch (_: java.io.FileNotFoundException) {
    ResearchLoad(emptyList())
} catch (_: Exception) {
    ResearchLoad(emptyList(), true)
}

private fun saveResearch(file: AtomicFile, sessions: List<NfcResearchSessions.Session>): Boolean {
    val stream = try { file.startWrite() } catch (_: Exception) { return false }
    return try {
        stream.write(NfcResearchSessions.encode(sessions).toByteArray(Charsets.UTF_8))
        file.finishWrite(stream)
        true
    } catch (_: Exception) {
        file.failWrite(stream)
        false
    }
}

@Composable
internal fun NfcResearchSessionsPanel(technologies: List<String>?) {
    val context = LocalContext.current
    val file = remember(context) { AtomicFile(File(context.noBackupFilesDir, "nfc-research-v1.json")) }
    val initial = remember(file) { loadResearch(file) }
    var sessions by remember(file) { mutableStateOf(initial.sessions) }
    var selected by remember(file) { mutableStateOf((initial.sessions.size - 1).coerceAtLeast(0)) }
    var blocked by remember(file) { mutableStateOf(initial.error) }
    var message by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    val session = sessions.getOrNull(selected)
    fun commit(next: List<NfcResearchSessions.Session>, index: Int) {
        if (saveResearch(file, next)) {
            sessions = next
            selected = index
            blocked = false
            message = "Saved locally."
        } else {
            message = "Could not save. Previous data retained."
        }
    }
    ZdCard {
        Text("NFC RESEARCH SESSIONS", style = ZdType.Label, color = ZdColors.Accent)
        Text("Save selected Android discovery summaries from authorized test tags. No UID, card contents, locations or fare information is retained. Stored locally outside automatic backup.", style = ZdType.Caption, color = ZdColors.Text2)
        if (blocked) {
            Text("Saved sessions could not be read. Clear storage below to reset.", style = ZdType.Caption, color = ZdColors.Critical)
        }
        Text(if (sessions.isEmpty()) "Create a notebook to save your first discovery." else "Select a notebook to add a reading or review existing observations.", style = ZdType.BodySmall)
        ZdStat("Saved sessions", "${sessions.size} / ${NfcResearchSessions.MAX_SESSIONS}")
        OutlinedButton(onClick = {
            val next = sessions + NfcResearchSessions.Session()
            commit(next, next.lastIndex)
        }, enabled = !blocked && sessions.size < NfcResearchSessions.MAX_SESSIONS, modifier = Modifier.fillMaxWidth()) {
            Text("Create notebook")
        }
        sessions.forEachIndexed { i, entry ->
            OutlinedButton(onClick = { selected = i; confirmDelete = false }, modifier = Modifier.fillMaxWidth()) {
                Text((if (i == selected) "Selected: " else "") + "Notebook ${i + 1} · ${entry.observations.size} readings")
            }
        }
        if (session != null) {
            OutlinedButton(onClick = {
                if (technologies != null) {
                    val next = sessions.toMutableList()
                    next[selected] = session.copy(observations = session.observations + NfcResearchSessions.capture(technologies))
                    commit(next, selected)
                }
            }, enabled = !blocked && technologies != null && session.observations.size < NfcResearchSessions.MAX_OBSERVATIONS,
                modifier = Modifier.fillMaxWidth()) { Text("Add latest scan summary to notebook") }
            Text(if (technologies == null) "No physical discovery in this workspace yet. Go to Scan & identify and present a test tag."
                else "Ready to save the latest physical discovery. This does not perform a new scan.", style = ZdType.Caption)
            session.observations.forEachIndexed { i, obs ->
                ZdStat("Reading ${i + 1}", obs.families.joinToString(" · ").ifEmpty { "Not reported" })
                Text(obs.ndef + " · " + if (obs.isoDep) "ISO-DEP reported" else "ISO-DEP not reported", style = ZdType.Caption)
            }
            if (session.observations.size >= 2) {
                val diff = NfcResearchSessions.compare(session.observations[session.observations.lastIndex - 1], session.observations.last())
                Text("LATEST TWO READINGS", style = ZdType.Label, color = ZdColors.Accent)
                ZdStat("New signaling labels", diff.added.joinToString(" · ").ifEmpty { "None" })
                ZdStat("Missing signaling labels", diff.removed.joinToString(" · ").ifEmpty { "None" })
                ZdStat("NDEF / transport changed", "${if (diff.ndefChanged) "Yes" else "No"} / ${if (diff.transportChanged) "Yes" else "No"}")
                Text("Differences in reported capability do not establish card identity, authenticity or changes to protected data.", style = ZdType.Caption)
            }
        }
        OutlinedButton(onClick = {
            if (!confirmDelete) confirmDelete = true
            else { commit(emptyList(), 0); confirmDelete = false }
        }, enabled = sessions.isNotEmpty() || blocked, modifier = Modifier.fillMaxWidth()) {
            Text(if (confirmDelete) "Confirm clear all sessions" else "Clear all saved sessions")
        }
        if (confirmDelete) OutlinedButton(onClick = { confirmDelete = false }) { Text("Cancel") }
        if (message.isNotBlank()) Text(message, style = ZdType.Caption, color = ZdColors.Text2)
    }
    if (session != null && !blocked) NfcResearchReviewPanel(session)
}
