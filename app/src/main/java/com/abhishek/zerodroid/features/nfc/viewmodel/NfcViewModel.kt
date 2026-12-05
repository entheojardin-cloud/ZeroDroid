package com.abhishek.zerodroid.features.nfc.viewmodel

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.abhishek.zerodroid.features.nfc.data.NfcLocalRecordStore
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRecords
import com.abhishek.zerodroid.features.nfc.domain.NfcWorkspace
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.MifareClassic
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.abhishek.zerodroid.core.di.NfcTagBus
import com.abhishek.zerodroid.features.nfc.data.NfcRepository
import com.abhishek.zerodroid.features.nfc.domain.MifareClassicReader
import com.abhishek.zerodroid.features.nfc.domain.NfcState
import com.abhishek.zerodroid.features.nfc.domain.NfcLabExperiments
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRun
import com.abhishek.zerodroid.features.nfc.domain.NdefEditor
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.abhishek.zerodroid.features.nfc.domain.NfcTab
import com.abhishek.zerodroid.features.nfc.service.ZeroDroidHceService
import com.abhishek.zerodroid.features.nfc.domain.NfcTagManager
import com.abhishek.zerodroid.features.nfc.domain.WriteResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import com.abhishek.zerodroid.core.debug.DemoDataBus
import com.abhishek.zerodroid.core.debug.DemoData
import com.abhishek.zerodroid.core.debug.observeDemoRequests

@HiltViewModel
class NfcViewModel @Inject constructor(
    private val nfcTagManager: NfcTagManager,
    private val repository: NfcRepository,
    private val nfcTagBus: NfcTagBus,
    private val nfcAdapter: NfcAdapter?,
    private val demoBus: DemoDataBus,
    @ApplicationContext context: Context
) : ViewModel() {

    private val mifareReader = MifareClassicReader()

    companion object {
        /** The HCE capability container advertises a 255-byte NDEF file, minus its 2-byte length. */
        const val MAX_EMULATED_NDEF_BYTES = 253
    }

    private val labStore = NfcLocalRecordStore(context, "nfc-physical-lab-v1.txt")
    private val loadedLab = runCatching { labStore.read()?.let(NfcLabRecords::decode) ?: NfcLabRun() }
    private val _state = MutableStateFlow(
        NfcState(isNfcAvailable = nfcAdapter != null, isNfcEnabled = nfcAdapter?.isEnabled == true,
            labRun = loadedLab.getOrDefault(NfcLabRun()),
            labStorageStatus = if (loadedLab.isSuccess) "Local storage ready" else "Unreadable record; reset required",
            labStorageBlocked = loadedLab.isFailure)
    )

    private fun persistLab(state: NfcState, next: NfcLabRun, reset: Boolean = false): NfcState {
        if (state.labStorageBlocked && !reset) return state
        if (!reset && next.trials == state.labRun.trials) return state.copy(labRun = next)
        val saved = labStore.save(NfcLabRecords.encode(next))
        return if (saved) state.copy(labRun = next, labStorageStatus = "Saved locally", labStorageBlocked = false)
        else state.copy(labRun = next, labStorageStatus = "Save failed; export before exit")
    }

    fun retryLabSave() {
        val current = _state.value
        if (!current.labStorageBlocked)
            _state.value = persistLab(current, current.labRun, reset = true)
    }
    val state: StateFlow<NfcState> = _state.asStateFlow()

    private var lastTag: Tag? = null
    private var labTrialGeneration = 0L
    private val editorMutex = Mutex()
    private var editorBackup: NdefMessage? = null
    private var backupUid: ByteArray? = null

    init {
        viewModelScope.launch {
            repository.getTagHistory().collect { history ->
                _state.value = _state.value.copy(tagHistory = history)
            }
        }
        viewModelScope.launch {
            nfcTagBus.tagFlow.collect { tag ->
                // Bind an in-flight discovery to the trial that was armed when processing began.
                val trialGeneration = labTrialGeneration
                val trialWasArmed = _state.value.labRun.armed && _state.value.tab == NfcTab.READ
                val tagInfo = editorMutex.withLock {
                    lastTag = null
                    _state.value = _state.value.copy(lastTag = null)
                    val info = withContext(Dispatchers.IO) { nfcTagManager.parseTag(tag) }
                    lastTag = tag
                    if (backupUid?.contentEquals(tag.id) != true) { editorBackup = null; backupUid = null }
                    val current = _state.value
                    val nextLab = if (trialWasArmed && trialGeneration == labTrialGeneration && current.tab == NfcTab.READ)
                        NfcLabExperiments.discovery(current.labRun, info) else current.labRun
                    _state.value = persistLab(current.copy(lastTag = info, editorBackupAvailable = editorBackup != null, writeResult = null,
                        researchTechnologies = NfcWorkspace.sanitizedTechnologies(info.techList)), nextLab)
                    info
                }
                repository.saveTag(tagInfo)

                when (_state.value.tab) {
                    // Write mode keeps the last read tag on screen; the write functions use [lastTag].
                    NfcTab.WRITE -> Unit
                    NfcTab.MIFARE -> {
                        _state.value = _state.value.copy(lastTag = tagInfo)
                        readMifare(tag)
                    }
                    else -> _state.value = _state.value.copy(lastTag = tagInfo)
                }
            }
        }
    }

    fun setTab(tab: NfcTab) {
        labTrialGeneration++
        _state.value = _state.value.copy(tab = tab, writeResult = null, labRun = _state.value.labRun.copy(armed = false))
    }

    fun armLabTrial() {
        val current = _state.value
        if (current.tab == NfcTab.READ && current.isNfcAvailable && current.isNfcEnabled && !current.labStorageBlocked) {
            val next = NfcLabExperiments.arm(current.labRun)
            if (next != current.labRun) {
                labTrialGeneration++
                _state.value = current.copy(labRun = next)
            }
        }
    }

    fun recordLabNoObservation() {
        labTrialGeneration++
        val current = _state.value
        _state.value = persistLab(current, NfcLabExperiments.noObservation(current.labRun))
    }

    fun cancelLabTrial() {
        labTrialGeneration++
        val current = _state.value
        _state.value = current.copy(labRun = current.labRun.copy(armed = false))
    }

    fun resetLab() {
        labTrialGeneration++
        _state.value = persistLab(_state.value, NfcLabRun(), reset = true)
    }

    /** Reads every sector of a MIFARE Classic tag with default plus custom keys. */
    private fun readMifare(tag: Tag) {
        if (MifareClassic.get(tag) == null) {
            _state.value = _state.value.copy(mifareMessage = "This tag isn’t MIFARE Classic, or this phone’s NFC chip can’t read it.")
            return
        }
        _state.value = _state.value.copy(isReadingMifare = true, mifareMessage = null)
        viewModelScope.launch {
            val sectors = runCatching {
                withContext(Dispatchers.IO) { mifareReader.readAllSectors(tag, _state.value.customKeys) }
            }.getOrElse { e ->
                _state.value = _state.value.copy(isReadingMifare = false, mifareMessage = "Read failed: ${e.message}")
                return@launch
            }
            val opened = sectors.count { it.isAuthenticated }
            _state.value = _state.value.copy(
                isReadingMifare = false,
                mifareSectors = sectors,
                mifareMessage = "$opened of ${sectors.size} sectors opened with known keys"
            )
        }
    }

    fun addCustomKey(key: ByteArray) {
        if (key.size != 6) return
        _state.value = _state.value.copy(customKeys = _state.value.customKeys + key)
    }

    fun removeCustomKey(index: Int) {
        _state.value = _state.value.copy(customKeys = _state.value.customKeys.filterIndexed { i, _ -> i != index })
    }

    fun mifareDump(): String = mifareReader.formatDump(_state.value.mifareSectors)

    /** Writes one 16-byte block using the key that opened its sector. */
    fun writeMifareBlock(blockIndex: Int, data: ByteArray) {
        val tag = lastTag ?: run {
            _state.value = _state.value.copy(mifareMessage = "Hold the tag to the phone again, then retry.")
            return
        }
        val sector = _state.value.mifareSectors.firstOrNull { s -> s.blocks.any { it.blockIndex == blockIndex } }
        val key = sector?.keyUsed?.let { hex -> hex.chunked(2).mapNotNull { it.toIntOrNull(16)?.toByte() }.toByteArray() }
        if (sector == null || key == null || key.size != 6) {
            _state.value = _state.value.copy(mifareMessage = "No key is known for that sector.")
            return
        }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching { mifareReader.writeBlock(tag, blockIndex, data, key, useKeyB = sector.keyType == "B") }.getOrDefault(false)
            }
            _state.value = _state.value.copy(mifareMessage = if (ok) "Block $blockIndex written" else "Write to block $blockIndex failed")
            if (ok) readMifare(tag)
        }
    }

    /**
     * Sets what this phone serves as an NFC Type 4 tag. Returns false if it's too long for the
     * 255-byte NDEF file the emulation service advertises.
     */
    fun setEmulatedPayload(payload: String, isUrl: Boolean): Boolean {
        val record = if (isUrl) NdefRecord.createUri(payload) else NdefRecord.createTextRecord("en", payload)
        val bytes = NdefMessage(record).toByteArray()
        if (bytes.size > MAX_EMULATED_NDEF_BYTES) return false
        ZeroDroidHceService.ndefData = bytes
        _state.value = _state.value.copy(emulatedPayload = payload, emulatedIsUrl = isUrl)
        return true
    }

    fun writeText(text: String) = editRecord(text, false)
    fun writeUri(uri: String) = editRecord(uri, true)

    private fun editRecord(value: String, url: Boolean) {
        val message = runCatching { NdefEditor.message(value, url) }.getOrElse {
            _state.value = _state.value.copy(writeResult = WriteResult.Error("Invalid text or HTTP(S) URL."))
            return
        }
        runEditor(message, restoring = false)
    }

    fun restoreNdefBackup() {
        val message = editorBackup ?: return
        if (lastTag?.id?.let { backupUid?.contentEquals(it) } != true) return
        runEditor(message, restoring = true)
    }

    private fun runEditor(message: NdefMessage, restoring: Boolean) {
        val tag = lastTag ?: return
        if (_state.value.editorBusy || _state.value.tab != NfcTab.WRITE) return
        _state.value = _state.value.copy(editorBusy = true, writeResult = null)
        viewModelScope.launch {
            try {
                editorMutex.withLock {
                    if (lastTag !== tag || _state.value.tab != NfcTab.WRITE) {
                        _state.value = _state.value.copy(writeResult = WriteResult.Error("Tag changed. Review again."))
                        return@withLock
                    }
                    val outcome = withContext(Dispatchers.IO) { NdefEditor.replace(tag, message) }
                    if (!restoring && outcome.previous != null) {
                        editorBackup = outcome.previous
                        backupUid = tag.id.copyOf()
                    }
                    if (restoring && outcome.result == WriteResult.Success) {
                        editorBackup = null
                        backupUid = null
                    }
                    val info = withContext(Dispatchers.IO) { nfcTagManager.parseTag(tag) }
                    _state.value = _state.value.copy(writeResult = outcome.result, lastTag = info, editorBackupAvailable = editorBackup != null)
                }
            } finally {
                _state.value = _state.value.copy(editorBusy = false)
            }
        }
    }

    fun clearHistory() {
        _state.value = _state.value.copy(researchTechnologies = null)
        viewModelScope.launch { repository.clearHistory() }
    }

    init {
        observeDemoRequests(demoBus, DemoData.Routes.NFC) { loadDemoData() }
    }

    /** Debug-only: replaces live state with [DemoData] so the populated UI can be verified without hardware. */
    private fun loadDemoData() {
        lastTag = null
        editorBackup = null
        backupUid = null
        _state.value = _state.value.copy(
            editorBackupAvailable = false,
            isNfcAvailable = true,
            isNfcEnabled = true,
            researchTechnologies = null,
            lastTag = DemoData.nfcTag,
            tagHistory = listOf(DemoData.nfcTag) + _state.value.tagHistory
        )
    }
}
